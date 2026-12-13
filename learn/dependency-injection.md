# 依赖注入怎样让查书程序不用改一行就能换库存来源

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/03-spring/README.md)　·　[独立练习](../practice/03-spring/README.md#try-b0303)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)

**需要时回看**　[Java](java.md)

准备给咨询台写个功能，读者输入书号，它就返回剩余本数。今天库存从内存里读，明天要换成数据库。测试时又希望不连接任何数据库，固定返回 8。先用普通 Java 实现，不需要 Spring。

## 第一次写，两个工作绑在了一起

假如咨询台在每次查询时都自己执行 `new Warehouse()` 再去读库存，它同时负责决定「找谁查」和「拿到数字后做什么」。要改来源，只能动咨询台的代码。这里的库存来源是咨询台完成任务必须借助的对象，称为它的**依赖**。

把这个决定移到建咨询台的地方。新建 `DeskDemo.java`，输入下面完整程序，在该目录执行 `javac -encoding UTF-8 DeskDemo.java` 和 `java -cp . DeskDemo`。

```java
public class DeskDemo {
    interface Stock {
        int left(int id);
    }

    static class Desk {
        private final Stock source;

        Desk(Stock source) {
            this.source = source;
        }

        String answer(int id) {
            return "余 " + source.left(id) + " 本";
        }
    }

    public static void main(String[] args) {
        Stock normal = id -> id == 1 ? 2 : 0;
        Desk publicDesk = new Desk(normal);
        Desk testDesk = new Desk(id -> 8);
        System.out.println(publicDesk.answer(1));
        System.out.println(publicDesk.answer(2));
        System.out.println(testDesk.answer(1));
    }
}
```

输出应是「余 2 本」「余 0 本」「余 8 本」。两个咨询台的 answer 完全相同，结果却由传入的来源决定。

## 拆开那一行 this.source = source

1. `interface Stock` 定义接口。只要能按整数书号返回整数余量，就提供了这里需要的能力。调用方不用知道背后是字典、数据库还是测试规则。
2. `static class Desk` 在外层类内声明了一个不需要先创建外层实例的嵌套类。`private final Stock source` 是每个咨询台自己的字段。final 在这里要求构造时赋值后不能再换成另一个来源。
3. `Desk(Stock source)` 是构造方法。当写 `new Desk(normal)` 时，normal 传给右边叫 source 的参数。`this.source` 指当前正在创建的咨询台内部字段，两者同名却位置不同。只写 `source = source;` 会变成参数给自己赋值，字段仍未初始化。
4. `source.left(id)` 才真正调用来源。第一次 id=1，normal 的箭头右侧条件成立得到 2。testDesk 的箭头忽略 id，永远返回 8。它们分别在调用时计算，并非创建咨询台时就得到 2 或 8。

这样，由外部提供对象工作所需的协作者，叫**依赖注入**，简称 DI。这个例子选择通过构造方法注入，创建出来的对象就有需要的来源。传入来源和传入书号的角色不同，前者决定一直用哪个办法，后者是某次操作的输入。谁负责组装可以是 main，也可以是后面的 Spring 容器。

## 什么时候值得多写这个接口

若来源真的存在多个实现，或者开发时需要隔离昂贵和不稳定的外部调用，这个接口让替换点清晰。只有一个简单运算时，不必为了出现 DI 三个字就给每个数字、每个类都额外包一层。配套 Wiring.java 中的 Shelf 与这里的 Desk 地位相似，去找它的构造参数和实际创建位置。

<details>
<summary>练习　给夜间咨询台设定统一答案 0。不得改动 Desk，也不允许让白天的结果变化。</summary>

在 main 中加入 `Desk night = new Desk(id -> 0);` 和 `System.out.println(night.answer(1));`。再次打印 publicDesk.answer(1)，仍应为 2。若想按照一天中的时间挑选来源，让调用方在构造时挑选，或单独提供一个按时间查询的 Stock 实现，并明确它发生在创建时还是每一次查询时。

</details>

[Spring 官方的构造器注入示例](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)　·　[Java 接口](https://dev.java/learn/interfaces/)

## 换个情况，自己判断

测试希望咨询台固定回答余 9 本，生产时查真实库存。哪种写法让两边都能复用同一份咨询台代码？

- **A**　在咨询台构造方法里写死创建生产数据库连接
- **B**　每做一次测试就把咨询台里的查询语句改为 return 9
- **C**　创建咨询台时传入一个符合库存查询接口的对象

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 咨询台只按接口取数。生产入口传真实实现，测试入口能传固定返回 9 的实现。

**如果你选了 A**　这样一创建对象就依赖真实连接，外部很难把库存来源换掉。

**如果你选了 B**　这会修改被测程序，测完还得改回去，无法用同一套代码比较。

</details>

---

**继续动手**　[不启动 Web 服务，先弄清 Spring 容器究竟做了什么](../practice/03-spring/README.md)　·　[独立完成一道变式](../practice/03-spring/README.md#try-b0303)

**原始资料**　[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-qualifiers.html)

[← JSP](jsp.md)　·　[专题目录](README.md)　·　[控制反转 →](inversion-of-control.md)
