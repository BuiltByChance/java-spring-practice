# Spring Framework 从第一次 getBean 开始，看懂配置和对象怎样连起来

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/03-spring/README.md)　·　[独立练习](../practice/03-spring/README.md#try-b0301)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

**需要时回看**　[依赖注入](dependency-injection.md)　·　[控制反转](inversion-of-control.md)　·　[JUnit](junit.md)

你已经能写 `new Desk(source)`。一个项目慢慢有了十个协作对象，其中有的要共用同一个数据源，有的需要替换成测试实现，有的还需要统一记录调用次数。如果每个入口都自己重写一遍创建顺序，就很难保证组装一致。Spring Framework 提供了管理这些对象的容器，还包括 Web、事务、测试等可配合使用的模块。先只用容器验证最小的一步。

## 跑一个不会开启网站的 Spring 程序

准备 JDK 17 和 Maven。在 `practice/03-spring` 副本中执行 `mvn test`。这里的 pom.xml 已安排 Spring Context、测试库以及后面切面所需的依赖。先确认原项目测试成功，再在 `src/test/java/study` 新建 `FirstSpringTest.java`。

```java
package study;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FirstSpringTest {
    interface Stock {
        int left(int id);
    }

    static class Desk {
        private final Stock source;
        Desk(Stock source) { this.source = source; }
        int answer(int id) { return source.left(id); }
    }

    @Configuration(proxyBeanMethods = false)
    static class Setup {
        @Bean
        Stock local() {
            return id -> id == 1 ? 2 : 0;
        }

        @Bean
        Desk front(Stock source) {
            return new Desk(source);
        }
    }

    @Test
    void ask() {
        try (var context = new AnnotationConfigApplicationContext(Setup.class)) {
            Desk desk = context.getBean(Desk.class);
            assertEquals(2, desk.answer(1));
            assertEquals(0, desk.answer(2));
        }
    }
}
```

回到 pom.xml 所在目录运行 `mvn "-Dtest=FirstSpringTest" test`。目标是 1 个测试通过。这里既没有监听端口，也没建立数据库连接。

## 读长名字时先辨认角色

前两个类型是普通 Java。Stock 约定有一个接收书号、返回余量的方法。Desk 保留被传入的 source 并调用它。这两个类型本身都能独立于 Spring 使用。现在看剩下的部分。

1. `@Configuration` 将 Setup 标记为可提供配置的类。`proxyBeanMethods = false` 表示这里不需要代理配置方法之间的直接调用。本例把相互依赖写在参数里。
2. `@Bean` 表示容器要通过下面这个方法获得并管理一个对象。这样的受管对象叫 Bean。方法名一般也是默认登记名。local 提供 Stock，front 提供 Desk。
3. `Desk front(Stock source)` 先声明需要 Stock。容器发现 local 的返回类型符合要求，将得到的对象作为参数传给 front。参数名是 source，提供者名是 local。本例类型唯一，仍能匹配。
4. `new AnnotationConfigApplicationContext(Setup.class)` 建立一个能读注解配置的应用上下文。`Setup.class` 是告诉它使用哪个配置类型。try 后面的括号声明了可关闭的资源，离开大括号时会自动关闭。
5. `context.getBean(Desk.class)` 根据类型取出管理好的咨询台。断言真正调用它。传入 1，Stock 箭头表达式得到 2。传入 2，得到 0。

可以在 local 与 front 的 return 上面分别加一条 println，在 getBean 之前也加一条。对这两个默认非懒加载的单例，创建上下文时就要准备它们。输出会先说明 local 被执行，再是 front，随后才到你放在 getBean 之前的打印。这意味着 getBean 这一行常常只是取出已经建立的对象。

## 改动一处，观察三个不同层面的失败

- 把 local 中的 2 改成 8。上下文仍能建立，断言失败，说明组装通了，返回值不对。
- 只去掉 local 上面的 @Bean。普通 Java 方法还在，但容器没有这一份 Stock 定义。建立上下文时会因 front 缺少依赖失败，连 assertEquals 都没到。
- 把 `getBean(Desk.class)` 改为 `getBean("front", Desk.class)`，保持配置正确。按名称和类型取回同一组件，断言仍通过。

每次只做一项修改，再恢复后继续。遇到一长串异常时，从最里面的原因和出现的业务类型 Stock 开始找。若是编译阶段提示找不到 Spring 的包，先确认在正确的 Maven 模块里，别把编译问题当成 Bean 问题。

## 对上现有工程

打开 src/main/java/study/Wiring.java。用 Stock 对 Stock、Desk 对 Shelf、Setup 对 Wiring。工厂方法仍是两组，另多一个 Trace 和启用代理的注解，用于观察调用边界。src/test/java/study/WiringTest.java 中的 pureConstructor 直接创建对象，throughContainer 通过容器获取对象。运行两种方式，下一篇会检查它们的身份和生命周期。

<details>
<summary>自己加一种协作　如何登记两个咨询台却共用一个库存来源？</summary>

在 Setup 中增加 `@Bean Desk back(Stock source) { return new Desk(source); }`。此时 Desk 类型有两个候选，把获取方式明确为 `context.getBean("front", Desk.class)` 和 `context.getBean("back", Desk.class)`。可以在同一个外层测试类中检查 `frontDesk != backDesk` 和 `frontDesk.source == backDesk.source`，预计都为真。两份咨询台用同一份默认单例来源。

</details>

[基于 Java 的容器配置](https://docs.spring.io/spring-framework/reference/core/beans/java/basic-concepts.html)　·　[容器概览](https://docs.spring.io/spring-framework/reference/core/beans/basics.html)　·　[Spring Framework 各部分](https://docs.spring.io/spring-framework/reference/overview.html)

## 换个情况，自己判断

配置中由 @Bean 方法 desk 创建 Desk，参数是一个 Stock。容器已有唯一的 Stock 对象。传给 desk 的实参通常从哪里来？

- **A**　Java 编译器会在所有构造方法里插入 new Stock()
- **B**　第一次请求的查询字符串会被当作 Stock 直接传入
- **C**　Spring 从已登记的候选对象中解析出所需的 Stock

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 配置方法声明依赖类型，容器在调用时为它准备满足条件的对象。

**如果你选了 A**　这段装配发生在容器创建对象的过程中，编译器不会通用地代写依赖创建逻辑。

**如果你选了 B**　创建应用对象和从一次 HTTP 请求提取参数是两件事。这个配置也能用于无网页的程序。

</details>

---

**继续动手**　[不启动 Web 服务，先弄清 Spring 容器究竟做了什么](../practice/03-spring/README.md)　·　[独立完成一道变式](../practice/03-spring/README.md#try-b0301)

**原始资料**　[Spring 文档](https://docs.spring.io/spring-framework/reference/overview.html)

[← 控制反转](inversion-of-control.md)　·　[专题目录](README.md)　·　[Spring 容器 →](spring-container.md)
