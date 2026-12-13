# MyBatis 用一个没有方法体的接口执行 SQL，返回的 1 到底是什么

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/05-data/README.md)　·　[独立练习](../practice/05-data/README.md#try-b0703)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[表、行、键、查询和聚合](basics/sql.md)

**需要时回看**　[对象关系映射](orm.md)　·　[Hibernate](hibernate.md)

要一次借走一本，关键语句是「找对书、库存足够、版本仍是刚才看到的那一版，三项同时满足才减一」。希望能直接读到这条 SQL，又不想每次亲自打开连接、绑定参数、读取结果。MyBatis 可以把一个 Java 方法与明确写下的 SQL 对应起来。先只看查询，再做更新。

## 第一条查询，Java 参数怎样进入 SQL

打开 `practice/05-data/src/main/java/study/StockMapper.java`。

```java
@Mapper
public interface StockMapper {
    @Select("SELECT stock FROM catalog_book WHERE id = #{id}")
    Integer left(@Param("id") int id);
}
```

这里节选查询部分。`interface` 只声明方法和参数，分号就结束，没有花括号实现。项目中 MyBatis 与 Spring 的整合会识别这个 Mapper 接口并建立可调用的代理。测试拿到 mapper，调用 left，代理据此选择并执行 SQL。@Select 说明本方法查询的语句。

拆开 `mapper.left(1)`。1 作为参数 id。`@Param("id")` 指出这个值在映射里用哪个名字。`#{id}` 是 MyBatis 取这个值并交由预编译语句绑定的位置。可以想成先有 `WHERE id = ?`，再把整数 1 交给问号位置。这里用参数绑定，不把输入拼成 SQL 文本。

查询只选 stock 一列，所以返回一个整数就够了。返回类型 Integer 可以表示 null。此处库存列有值时，返回 0 表示这条记录存在、库存恰好用完。没有找到行时得到 null。

## 第二条更新，先把影响行数和余量分开

```java
@Update("""
    UPDATE catalog_book SET stock = stock - 1, revision = revision + 1
    WHERE id = #{id} AND stock > 0 AND revision = #{version}
    """)
int borrow(@Param("id") int id, @Param("version") long version);
```

Java 的三对双引号界定多行文本块。SET 后面是两项修改，库存减一，版本加一。WHERE 后面用 AND 连接三个条件，缺一不可。long 是能表示较大整数的类型。这里返回的 int 表示更新影响了多少行。

若库存 2 借 1，返回 1，余量也是 1，这两个数恰巧相同，容易学错。换成库存 5，成功时影响的仍是 1 行，库存剩 4。再拿旧版本申请一次，返回 0 行，库存却还是 4。下面用这个样本验证。

## 写一条不会留下练习数据的测试

在副本中保持 H2 内存库配置原样，将以下方法插入 src/test/java/study/DataTest.java 的类内、最后一个大括号前。沿用已有 em、mapper、tx 与断言导入。运行 `mvn "-Dtest=DataTest#countRows" test`。

```java
@Test
void countRows() {
    tx.executeWithoutResult(status -> {
        Book book = new Book(41, 5);
        em.persist(book);
        em.flush();
        long before = book.revision();

        assertEquals(1, mapper.borrow(41, before));
        assertEquals(4, mapper.left(41));
        assertEquals(0, mapper.borrow(41, before));
        assertEquals(4, mapper.left(41));

        em.refresh(book);
        assertEquals(1, mapper.borrow(41, book.revision()));
        assertEquals(3, mapper.left(41));
        status.setRollbackOnly();
    });
    assertNull(mapper.left(41));
}
```

第一次更新后库中版本已是 before + 1。第二次借仍传 before，所以没有匹配的行。refresh 读回新版本，第三次借又能成功。`status.setRollbackOnly()` 表示这整组操作在结束时必须撤销。因为两个访问方式在本项目里使用同一数据源和事务，最后连插入的 41 号书都找不到。这种观察不能自动推广到各自连接不同数据库的情况。

## 需要哪些证据才能解释失败

0 行至少有三种可能。指定书号不存在、库存不足、记录版本已变化。更新结果只告诉你综合条件没有成立。如果业务要求解释失败，可以重新读取数据判断当下状态。并发下再次读取的结果也可能是稍后的新状态。重试前还要判断原操作是否可能已生效，以及重复执行是否会再扣书。

<details>
<summary>改写题　让 borrow 接受 count，一次可以借两本，哪些地方需要成对修改？</summary>

增加参数 `@Param("count") int count`，调用方先验证数量为 1 至 3。SQL 把减一改为 `stock = stock - #{count}`，把 `stock > 0` 改为 `stock >= #{count}`。版本仍每次成功加一。同步修改所有调用点。初始 5 借 2，影响行数 1，余量 3。传旧版本再借 2，影响 0。拿新版本借 2 后剩 1，再拿最新版本借 2 应为 0 行。最后一次能单独验证库存条件。

</details>

[MyBatis Java API 与注解](https://mybatis.org/mybatis-3/java-api.html)　·　[参数与查询映射](https://mybatis.org/mybatis-3/sqlmap-xml.html)　·　[Spring Boot 下登记 Mapper](https://mybatis.org/spring-boot-starter/mybatis-spring-boot-autoconfigure/)

## 换个情况，自己判断

库存 8，版本 5。连续调用两次带版本条件的 borrow，两次都传 5，成功时扣 1 并把版本加 1。两次更新的返回值依次是什么？

- **A**　7、6
- **B**　1、1
- **C**　1、0

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 第一次影响一行并把版本改成 6。第二次的版本条件已经不成立，影响零行。

**如果你选了 A**　这里返回的是影响行数。即便查询余量，第二次也因版本过期而没有扣减。

**如果你选了 B**　库存充足只满足了一部分条件。第二次还必须匹配最新版本。

</details>

---

**继续动手**　[Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](../practice/05-data/README.md)　·　[独立完成一道变式](../practice/05-data/README.md#try-b0703)

**原始资料**　[mybatis.org](https://mybatis.org/mybatis-3/sqlmap-xml.html)

[← Hibernate](hibernate.md)　·　[专题目录](README.md)
