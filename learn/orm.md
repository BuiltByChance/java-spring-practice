# ORM 到底把一行数据库记录变成了什么

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/05-data/README.md)　·　[独立练习](../practice/05-data/README.md#try-b0701)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[表、行、键、查询和聚合](basics/sql.md)

**需要时回看**　[Java](java.md)

数据库里有一张 catalog_book 表。程序要显示「1 号书可借 2 本」。数据库里操作的是行和列，Java 代码里调用的是 `book.left()`。中间需要一个明确的对应关系，说明哪个类表示哪张表，哪个字段来自哪一列，哪个值能唯一确定一行。这就是对象关系映射，英文缩写 ORM。

## 先不用库，手动翻译一行

假设查询 `SELECT id, stock FROM catalog_book WHERE id = 1` 返回两列。为看清翻译动作，在新目录新建 `Manual.java`，用一张小映射代替数据库读到的一行。这里不访问真实数据库。运行 `javac -encoding UTF-8 Manual.java` 和 `java -cp . Manual`。

```java
import java.util.HashMap;
import java.util.Map;

public class Manual {
    static class Book {
        final int id;
        int stock;
        Book(int id, int stock) {
            this.id = id;
            this.stock = stock;
        }
        void restock() { stock++; }
    }

    static Book read(Map<String, Integer> row) {
        return new Book(row.get("id"), row.get("stock"));
    }

    public static void main(String[] args) {
        var row = new HashMap<>(Map.of("id", 1, "stock", 2));
        Book book = read(row);
        book.restock();
        System.out.println(book.stock);
        System.out.println(row.get("stock"));
        row.put("stock", book.stock);
        System.out.println(row.get("stock"));
    }
}
```

`Map<String, Integer>` 表示用文字列名找整数值。Map.of 中每两项是一对名字和值。外面 new HashMap 让我们得到可修改的副本。read 按列名取两个值，再依构造器要求的顺序传进去。字段 stock 存下 2。`stock++` 在这个对象上加 1，所以第一行输出 3。

第二行输出仍是 2。对象里的整数和模拟行中的数值各有自己的保存位置。第三行输出 3，因为中间明确用 `put` 将新数字写回。若同一行先后 read 两次，还会得到两个不同对象。一个改变，另一个不跟着变。这些都是实现数据访问时要考虑的问题。

## 到真实项目里确认映射信息

打开 `practice/05-data/src/main/java/study/Book.java`。这一次由 Hibernate 通过 Jakarta Persistence 的标注读取关系。JPA 是这种持久化 API 常用的简称。

| 代码 | 它解决的具体问题 |
| --- | --- |
| `@Entity` | 告诉持久化框架这个类表示有身份的数据对象，称作实体 |
| `@Table(name = "catalog_book")` | Book 对应表名 catalog_book |
| `@Id private Integer id;` | 哪个字段唯一定位数据库中的一行 |
| `private int stock;` | 在本项目的字段映射中，对应库存列 |
| `@Version private Long revision;` | 用版本值判断我们正在更新的行是否已经被别人修改 |

现在运行 `mvn test`。练习使用项目内配置的独立 H2 内存数据库，可以在输出里找 Hibernate 发出的 SQL。em.persist 让新对象交给持久化环境管理，em.flush 使等待中的变化同步到数据库。稍后对受管实体调用 restock，框架可以在同步时检查变化并生成更新。这种自动行为有范围，普通 new 出来却未受管的对象不会凭空保存。

## 学会对照四个不同问题

1. **映射是否正确**。把两列传反，程序也许能编译，却会把书号误当库存。
2. **哪一行**。主键相同常代表同一条记录，Java 对象却未必总是同一个实例。
3. **何时同步**。改了对象、执行了 SQL、完成事务，是可以分开的时刻。
4. **何时重新读**。如果另一段 SQL 直接改了表，手里的旧对象可能仍保留旧数。

<details>
<summary>练习　把 read 改成 new Book(row.get("stock"), row.get("id"))，为什么编译器没提示错误？</summary>

两项都能转换为 int，编译器不知道它们各自在业务上代表什么。当前样本创建了 id=2、stock=1 的错误对象。写两个分别检查主键和库存的断言，选取不相等的样本值才能暴露这个问题。ORM 能减少手写映射，但字段配置和查询结果仍要验证。

</details>

[Jakarta Persistence 的实体](https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/Entity.html)　·　[EntityManager 与持久化上下文](https://jakarta.ee/specifications/persistence/3.2/apidocs/jakarta.persistence/jakarta/persistence/EntityManager.html)

## 换个情况，自己判断

书表有 id、stock 两列，每行是一种书。第 7 行的 stock 是 12。对象里只有一份这行对应的 Book，会少算 11 本吗？

- **A**　会，因为每一列都需要独立的 Book 对象
- **B**　会，因为一份对象只能代表数值 1
- **C**　不会，这个对象可以用一个属性保存 12

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 映射规则以书目记录为单位。记录表示哪一种书，stock 才表示该书当前有几本。

**如果你选了 A**　通常把相关的多列映射到一个对象的多个属性，列数也无须等于对象数。

**如果你选了 B**　对象的个数和属性保存的数值是独立的。换成一行代表一册，模型才会改变。

</details>

---

**继续动手**　[Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](../practice/05-data/README.md)　·　[独立完成一道变式](../practice/05-data/README.md#try-b0701)

**原始资料**　[docs.sqlalchemy.org](https://docs.sqlalchemy.org/en/20/orm/quickstart.html)　·　[docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/)

[← Spring MVC](spring-mvc.md)　·　[专题目录](README.md)　·　[Hibernate →](hibernate.md)
