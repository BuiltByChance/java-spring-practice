# 05　Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存

[← 上一章](../04-mvc/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-05)

**验收目标**　能识别实体状态、SQL 影响行数与事务提交三类证据，避免把内存对象当作数据库最新状态。

**实测**　Spring Boot 4.0、Hibernate 7、MyBatis 4.0 系列启动器及内存 H2。验证版本冲突、刷新与跨访问方式回滚

<details>
<summary>本章文件 · 6 份</summary>

- [pom.xml](pom.xml)
- [src/main/java/study/Book.java](src/main/java/study/Book.java)
- [src/main/java/study/Library.java](src/main/java/study/Library.java)
- [src/main/java/study/StockMapper.java](src/main/java/study/StockMapper.java)
- [src/main/resources/application.properties](src/main/resources/application.properties)
- [src/test/java/study/DataTest.java](src/test/java/study/DataTest.java)

</details>

<a id="learn-b0701"></a><a id="learn-b0702"></a>

**先读懂这一步**　[对象关系映射](../../learn/orm.md)　·　[Hibernate](../../learn/hibernate.md)

<details>
<summary>先修回顾与原始资料 · 对象关系映射 / Hibernate</summary>

**对象关系映射（ORM，Object-Relational Mapping）**　ORM 建立对象属性与表字段之间的对应关系，把关联和常见读写转换为 SQL。具体工具可能自动跟踪实体变化，也可能要求显式保存。

[docs.sqlalchemy.org](https://docs.sqlalchemy.org/en/20/orm/quickstart.html)　·　[docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/)　·　[独立练习](#try-b0701)

**Hibernate（Java）**　Hibernate ORM 在持久化上下文中跟踪受管实体。脏检查识别对象的字段变化，在刷新阶段将待处理的修改同步到数据库。

[docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/)　·　[独立练习](#try-b0702)

</details>

运行 `mvn test`。本章入口是 [两个集成测试](src/test/java/study/DataTest.java)，无需启动服务器。Spring Boot 读取 [启动配置](src/main/java/study/Library.java) 和 [依赖](pom.xml)，为同一 H2 数据源配置 JPA 与 MyBatis。H2 只用于当前实验，不能据此判断生产数据库的并发、方言或锁行为。

**[src/main/resources/application.properties](src/main/resources/application.properties)**

```properties
spring.datasource.url=jdbc:h2:mem:library;DB_CLOSE_DELAY=-1
spring.jpa.hibernate.ddl-auto=create-drop
spring.jpa.show-sql=true
spring.jpa.open-in-view=false
```

配置的 create-drop 会建表并在环境结束时清理，**仅在独立内存库使用**。实际项目用受控迁移，不要替换成生产连接。打开 show-sql 看 Hibernate 发出的语句。MyBatis 的 SQL 在接口上，不能只数 Hibernate 的日志推测总查询数。

## 对象到数据库

**[src/main/java/study/Book.java](src/main/java/study/Book.java)**

```java
package study;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "catalog_book")
public class Book {
    @Id private Integer id;
    private int stock;
    @Version private Long revision;

    protected Book() {}
    public Book(int id, int stock) {
        this.id = id;
        this.stock = stock;
    }
    public int left() { return stock; }
    public Long revision() { return revision; }
    public void restock() { stock++; }
}
```

JPA 是持久化 API，Hibernate 在这里负责具体实现。映射把 Java 类、主键和字段关联到表与列。new 得到普通对象，persist 使实体受当前持久化上下文管理，flush 把待同步的 SQL 发给数据库，事务仍可回滚。受管对象上的 restock 改变字段，Hibernate 会在同步时检查变化并写入。@Version 让更新携带并发控制依据。

## 直接写 SQL 的责任

<a id="learn-b0703"></a>

**先读懂这一步**　[MyBatis](../../learn/mybatis.md)

<details>
<summary>先修回顾与原始资料 · MyBatis</summary>

**MyBatis（Java）**　以 SQL 映射为中心，开发者编写语句，由框架绑定参数并将结果映射到对象。可用 `resultMap` 处理列名、属性名和关联结构的差异。

[mybatis.org](https://mybatis.org/mybatis-3/sqlmap-xml.html)　·　[独立练习](#try-b0703)

</details>

**[src/main/java/study/StockMapper.java](src/main/java/study/StockMapper.java)**

```java
package study;

import org.apache.ibatis.annotations.*;

@Mapper
public interface StockMapper {
    @Select("SELECT stock FROM catalog_book WHERE id = #{id}")
    Integer left(@Param("id") int id);

    @Update("""
        UPDATE catalog_book SET stock = stock - 1, revision = revision + 1
        WHERE id = #{id} AND stock > 0 AND revision = #{version}
        """)
    int borrow(@Param("id") int id, @Param("version") long version);
}
```

@Mapper 让框架为接口建立代理。#{id} 等参数通过预编译绑定，@Param 让方法参数与占位符对应。left 返回可空 Integer，用 null 表示未命中，0 表示记录存在但没有库存。borrow 返回受影响的行数，把主键、库存大于零、版本匹配放在同一条 UPDATE 中，并显式增加版本。直接 SQL 写入不会自动套用 Hibernate 实体上的版本逻辑。

## 先预测每一步再跑测试

**[src/test/java/study/DataTest.java](src/test/java/study/DataTest.java)**

```java
package study;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class DataTest {
    @Autowired EntityManager em;
    @Autowired StockMapper mapper;
    @Autowired TransactionTemplate tx;

    @Test void readAndChange() {
        tx.executeWithoutResult(status -> {
            Book book = new Book(1, 2);
            em.persist(book);
            em.flush();
            assertEquals(2, mapper.left(1));
            long version = book.revision();
            assertEquals(1, mapper.borrow(1, version));
            assertEquals(0, mapper.borrow(1, version));
            assertSame(book, em.find(Book.class, 1));
            assertEquals(2, book.left());
            em.refresh(book);
            assertEquals(1, book.left());
            assertEquals(version + 1, book.revision());
            book.restock();
            em.flush();
        });
        assertEquals(2, mapper.left(1));
    }

    @Test void rollbackIsShared() {
        tx.executeWithoutResult(status -> {
            Book book = new Book(2, 1);
            em.persist(book);
            em.flush();
            assertEquals(1, mapper.borrow(2, book.revision()));
            assertEquals(0, mapper.left(2));
            status.setRollbackOnly();
        });
        assertNull(mapper.left(2));
    }
}
```

| 顺序 | 观察到的事实 | 为什么 |
| --- | --- | --- |
| 新对象持久化并 flush | mapper 读到 2 | 同一事务内 SQL 已可见 |
| 用当前版本借一本 | 更新 1 行，库中剩 1 | 库存和版本条件通过 |
| 用旧版本再借 | 更新 0 行 | 版本已变化 |
| em.find 后读原对象 | 仍为 2 | 上下文复用同一实体，外部 SQL 没改它 |
| refresh 后再读 | 变为 1，版本也更新 | 从数据库刷新状态 |
| restock 并提交 | 新查询得到 2 | 脏检查同步受管变更 |

TransactionTemplate 界定事务边界。第二个测试在事务里先插入再扣至 0，随后标记回滚。退出后查询应为 null，连最初的插入也撤销了。若连接或事务管理器并不共享，观察结果可能不同。混用两个访问层时还要注意 MyBatis 自身的会话缓存和 flush 顺序。refresh 会覆盖实体内未保存的变更，不能无条件调用。

## 自己改写

将借阅数改成参数 count，要求单次 1 至 3 本。写一个库存不够与一个版本过期的例子。若两个都影响 0 行，能否直接告诉用户“一定是库存不足”？

<details>
<summary>参考修改</summary>

在应用层先限制 count。SQL 改成 `stock = stock - #{count}` 并增加 `stock >= #{count}`，保留版本谓词与版本递增。测试初始 2 借 3 失败、初始 2 借 1 成功、旧版本再借 1 失败。0 行也可能来自记录不存在或版本不匹配。可重新读取并按业务决定提示与重试，避免重复写出已生效的借阅。

</details>

[Hibernate 用户指南](https://docs.hibernate.org/orm/7.2/userguide/html_single/Hibernate_User_Guide.html) · [MyBatis Java API](https://mybatis.org/mybatis-3/java-api.html) · [MyBatis 与 Spring Boot](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/) · [Spring 编程式事务](https://docs.spring.io/spring-framework/reference/data-access/transaction/programmatic.html)

## 分项练习

先合上示例，完成下列改写或推演，再展开核对。每次保留一份能证明结果的记录，例如测试输出、前后对照或时序图。

<a id="try-b0701"></a>

### 对象关系映射（ORM，Object-Relational Mapping）

把同一行库存同时表示成持久化实体和直接查询结果。更新后两者为何会暂时不同？

<details>
<summary>核对做法与结果</summary>

明确主键、字段映射、对象状态与数据库事务边界。直接 SQL 更新可能绕过持久化上下文。分别记录内存 getter、真实查询、刷新后 getter 三个结果。

[回看讲解](#learn-b0701)

</details>

<a id="try-b0702"></a>

### Hibernate（Java）

持久化库存 2 后 flush，经另一条 SQL 改成 1，再在同一 EntityManager 内 find，最后 refresh。

<details>
<summary>核对做法与结果</summary>

本例 find 命中已有受管对象，刷新前仍读到 2。refresh 后才是 1 和新版本。restock 后冲刷修改，事务提交后再从外部读。flush 不等同最终提交。

[回看讲解](#learn-b0702)

</details>

<a id="try-b0703"></a>

### MyBatis（Java）

让 MyBatis 用同一旧版本连续执行两次扣库存，再在另一个样本里标记事务回滚。

<details>
<summary>核对做法与结果</summary>

SQL 条件同时检查主键、库存和版本，成功时推进版本。两次影响行数依次为 1 和 0。回滚用例中，MyBatis 读到的中间值与最终不留记录可同时成立。

[回看讲解](#learn-b0703)

</details>

---

[← 上一章](../04-mvc/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-05)
