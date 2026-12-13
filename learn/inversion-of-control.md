# 控制反转到底把哪一步交给了谁

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/03-spring/README.md)　·　[独立练习](../practice/03-spring/README.md#try-b0302)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)

**需要时回看**　[依赖注入](dependency-injection.md)　·　[Servlet 与 Web 容器](servlet.md)

「谁调用谁」和「谁负责创建对象」常常容易混在一起。我们用两个能画出调用顺序的例子，看看什么时候程序自己决定流程，什么时候把某段决定交出去。控制反转的英文缩写是 IoC，读到这几个字，先问**反转的是哪一个具体决定**。

## 先看执行流程

新建 `Flow.java`，运行 `javac -encoding UTF-8 Flow.java` 和 `java -cp . Flow`。

```java
public class Flow {
    interface OnBook {
        void accept(int id);
    }

    static void visit(OnBook action) {
        System.out.println("开始");
        for (int id : new int[]{1, 2}) {
            action.accept(id);
        }
        System.out.println("结束");
    }

    public static void main(String[] args) {
        System.out.println("自己决定");
        System.out.println("看书 " + 2);
        System.out.println("看书 " + 1);
        visit(id -> System.out.println("看书 " + id));
    }
}
```

开头是 main 自己安排先 2 后 1。后面 main 把一段可调用的行为交给 visit。`OnBook` 接口要求 accept 方法接收书号，没有返回值。箭头表达式提供了这个方法的具体行为。visit 中的 `new int[]{1, 2}` 创建整数数组，for 依次取出数字，调用 `action.accept(id)`。

后半段输出是开始、看书 1、看书 2、结束。打印「看书」这项具体工作仍由调用者提供，什么时候打印、打印几次、按什么顺序由 visit 负责。把一段以后再被调用的行为交出去，常称为提供**回调**。这是体验流程控制变化的一个小例子。

回到 Servlet。你的代码实现 doGet，没有写一个循环不断判断下一个网络请求。容器接收请求、匹配目标并调用它。容器在适当的时机调你提供的方法，应用负责一次具体请求的处理。

## 再看 Spring 中常说的对象创建

上一节的咨询台需要库存来源。考虑两种创建顺序。

| 方案 | 从谁开始看 | 谁决定库存来源 |
| --- | --- | --- |
| 咨询台自己创建 | new Desk 后，Desk 内部写死 new Warehouse | Desk |
| 交由外部组装 | 先准备 Stock 实现，再把它交给 Desk | main 或配置与容器 |

在配套 Wiring.java 中，Shelf 只列出所需的 Stock。Spring 读取配置，找到能创建 Stock 的方法、能创建 Shelf 的方法以及它们之间的关系，安排组装。这就是 Spring 语境下对实例化和搭配工作的控制反转。**依赖注入**是实现这种安排的具体办法之一。咨询台在运行时仍然主动调用 source.left。这件事没有反转。

## 用一次小改动检验自己有没有读懂

把 visit 中的数组改成 `new int[]{3, 2, 1}`，保持 main 不变。前两次手写输出仍为 2、1，后面的回调顺序变成 3、2、1。若需求是把「看书」改为「登记」，应该改传入的行为。若需求是反向遍历所有书，则改控制流程的地方。

<details>
<summary>辨析　方法使用了 new，能否断定项目没有控制反转？</summary>

不能。配置工厂里仍可能写 `new Shelf(source)`，决定何时调用工厂、为它准备哪一个 source 的却是容器。对每一次 new 都要问，谁作出选择，谁拿到结果，谁管理后续使用。业务方法为本次结果创建普通数据对象也不妨碍外部管理长期协作的组件。

</details>

[Spring 容器与 Bean 的关系](https://docs.spring.io/spring-framework/reference/core/beans/introduction.html)　·　[依赖注入与协作对象](https://docs.spring.io/spring-framework/reference/core/beans/dependencies.html)

## 换个情况，自己判断

框架启动后一直等待请求，只有网址匹配时才调用我写的处理函数。哪件事最能体现这里的控制反转？

- **A**　函数把计算结果返回给调用者
- **B**　我把函数从一个文件搬到另一个文件
- **C**　框架决定何时调用我提供的处理函数

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 你提供被调用的行为，等待、匹配和调度的主流程由框架掌握。

**如果你选了 A**　普通函数也能 return。返回值的方向没有说明谁组织整个流程。

**如果你选了 B**　文件位置影响组织方式。看控制权还需要跟踪实际由谁发起调用。

</details>

---

**继续动手**　[不启动 Web 服务，先弄清 Spring 容器究竟做了什么](../practice/03-spring/README.md)　·　[独立完成一道变式](../practice/03-spring/README.md#try-b0302)

**原始资料**　[Spring 文档](https://docs.spring.io/spring-framework/reference/core/beans/introduction.html)

[← 依赖注入](dependency-injection.md)　·　[专题目录](README.md)　·　[Spring Framework →](spring-framework.md)
