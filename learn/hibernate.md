# Hibernate 为什么 find 第二次仍读到旧库存，refresh 后才变成 1

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/05-data/README.md)　·　[独立练习](../practice/05-data/README.md#try-b0702)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[表、行、键、查询和聚合](basics/sql.md)

**需要时回看**　[对象关系映射](orm.md)　·　[JUnit](junit.md)　·　[Spring Boot](spring-boot.md)

打开 `practice/05-data` 的练习副本。这章让 Hibernate 和 MyBatis 看同一张表。两个工具读出的值有时不相等。先只用 Hibernate 写一段小测试，看清它管理哪些对象，之后再把另一条直接 SQL 放回去。

Hibernate 是能实现 Jakarta Persistence 接口的 ORM 框架。**持久化**在这里表示把对象的状态保存为数据库中的数据，方便其他操作再读取。示例为了隔离，使用随测试环境结束而清理的 H2 内存库。保留 application.properties 原样，不能把本练习自动建表和清理的配置指向现有数据库。

## 用一条新测试观察对象身份

准备 JDK 17、Maven 3.9。先在 pom.xml 所在目录运行 `mvn test`。初始应通过两个集成测试。在 src/test/java/study 新建 `EntityTest.java`，运行 `mvn "-Dtest=EntityTest" test`。

```java
package study;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.support.TransactionTemplate;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class EntityTest {
    @Autowired EntityManager em;
    @Autowired TransactionTemplate tx;

    @Test
    void identityAndChange() {
        tx.executeWithoutResult(status -> {
            Book a = new Book(31, 2);
            em.persist(a);
            em.flush();
            Book b = em.find(Book.class, 31);
            assertSame(a, b);
            a.restock();
            assertEquals(3, b.left());
            em.flush();
            em.clear();
            Book c = em.find(Book.class, 31);
            assertNotSame(a, c);
            assertEquals(3, c.left());
            a.restock();
            assertEquals(4, a.left());
            assertEquals(3, c.left());
            status.setRollbackOnly();
        });
    }
}
```

`@SpringBootTest` 请测试框架启动应用上下文。`@Autowired` 让 Spring 把已配置好的协作者提供给字段。EntityManager 是负责管理实体的入口，名字简写 em。TransactionTemplate 则帮助划定一组需要一起提交或放弃的操作。`status -> { … }` 是一段收到事务状态后执行的代码，传给 executeWithoutResult，整个调用不需要返回业务值。

## 逐行画出内存和数据库

| 执行到哪里 | 当前对象 | 事务里数据库可见的库存 |
| --- | --- | --- |
| new Book(31, 2) | a 是普通新对象，值 2 | 还没插入 |
| persist 后执行 flush | a 在当前上下文中受管 | 2 |
| find 同一主键取得 b | a 和 b 指向同一对象 | 2 |
| a.restock() | 通过 b 也会读到 3 | 尚未要求本次修改立即同步 |
| 再次 flush | a 仍受管 | 3 |
| clear 后 find 取得 c | a 和 b 已脱离管理，c 是新的受管对象 | 3 |
| 再对旧 a 执行 restock | a 变成 4，c 仍为 3 | 3 |
| 事务标记回滚并结束 | 不再依赖这些局部对象 | 刚插入的 31 号也撤销 |

同一个持久化上下文会跟踪受管实体的身份，已经管理了这个类型和主键的实例时，find 可以直接返回它。检查受管对象哪些字段发生变化并在同步时更新数据库，常称为**脏检查**。clear 会解除这个上下文对全部实体的管理。没有同步就清掉可能丢失未发送的修改，所以本例先 flush。这里的回滚是为了重复测试，flush 不等于最终提交。

## 回到配套 DataTest 中的谜题

运行 `mvn "-Dtest=DataTest#readAndChange" test`。先找 `em.persist(book)` 与 `em.flush()`，它们把 1 号书库存 2 写入当前事务。接着 mapper.borrow 通过另一条 SQL 成功扣掉一本并增加版本。由于这次更新没通过修改这个 Book 实例，手里的 book 仍然保存 2。再执行 `em.find(Book.class, 1)` 还是拿到同一个实例。

`em.refresh(book)` 要求用数据库当前可见的数据更新这份受管对象，此时 book.left() 才是 1，版本也加过 1。再执行 restock，最后写回 2。refresh 会覆盖实体里尚未保存的变化，所以先明确哪份值是要保留的，不能遇到任何不一致就无条件刷新。

## 版本字段的作用

Book.java 中的 `@Version` 为更新提供一个判断依据。设加载时版本为 v。常见更新在定位主键之外还要核对版本是否仍是 v。若另一段程序已经把版本改成 v+1，旧条件匹配不到记录，框架可将其视为并发冲突。这里的 MyBatis 更新自行写了版本判断，直接 SQL 不会因为实体上有 @Version 就自动补上条件。

<details>
<summary>自己改　把新测试最后的 a.restock() 改为 c.restock()，分别会读到什么？</summary>

clear 之后 a 已脱离管理，当时值为 3。最后改为操作 c，则 a 仍为 3，c 为 4。调整两条断言，调用 `em.flush()`，然后 `em.refresh(c)` 再确认仍为 4。结尾保持 setRollbackOnly，测试结束仍会撤销本次写入。

</details>

[EntityManager 的 find、clear 和 refresh](https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/EntityManager.html)　·　[Hibernate 用户指南](https://docs.hibernate.org/orm/7.2/userguide/html_single/Hibernate_User_Guide.html)　·　[Spring 编程式事务](https://docs.spring.io/spring-framework/reference/data-access/transaction/programmatic.html)

## 换个情况，自己判断

在同一持久化上下文中已取得 book。另一条直接 SQL 在同事务里改了该行，哪一步能让这个受管对象重新取到库里的值？

- **A**　只调用 flush 就能把数据库的值拉回对象
- **B**　在没有待保留的本地改动时执行 refresh(book)
- **C**　连续按同一主键 find 两次，必定发起两次新的查询

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 B。** refresh 从数据库重新装载状态，会覆盖对象的当前字段。题中同事务已经能看见那条更新。

**如果你选了 A**　flush 的主要方向是把待写的对象改动同步到数据库，方向和重新装载不同。

**如果你选了 C**　持久化上下文会复用已管理的实例，重复 find 未必再次读取该行。

</details>

---

**继续动手**　[Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](../practice/05-data/README.md)　·　[独立完成一道变式](../practice/05-data/README.md#try-b0702)

**原始资料**　[docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/)

[← 对象关系映射](orm.md)　·　[专题目录](README.md)　·　[MyBatis →](mybatis.md)
