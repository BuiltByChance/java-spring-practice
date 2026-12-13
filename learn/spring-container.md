# Spring 容器怎样挑选对象，同一个类为什么能有两份 Bean

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/03-spring/README.md)　·　[独立练习](../practice/03-spring/README.md#try-b0304)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

**需要时回看**　[Spring Framework](spring-framework.md)　·　[依赖注入](dependency-injection.md)

当你执行 `context.getBean(Desk.class)` 时，Spring 是每次都新建一个对象，还是返回之前的那一份？如果有人又写了一个返回 Desk 的方法，容器怎么知道应该挑谁？从三个可以独立证明的事实开始看。名字能否找到、类型是否唯一、拿到的是不是同一个对象。

## 写一个只比较身份的测试

在 `practice/03-spring` 的副本中，进入 src/test/java/study，新建 `IdentityTest.java`。回到 pom.xml 所在目录，运行 `mvn "-Dtest=IdentityTest" test`。

```java
package study;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.*;
import static org.junit.jupiter.api.Assertions.*;

class IdentityTest {
    static class Desk {}

    @Configuration(proxyBeanMethods = false)
    static class Setup {
        @Bean Desk front() { return new Desk(); }
    }

    @Test
    void identity() {
        try (var first = new AnnotationConfigApplicationContext(Setup.class);
             var second = new AnnotationConfigApplicationContext(Setup.class)) {
            Desk a = first.getBean(Desk.class);
            Desk b = first.getBean("front", Desk.class);
            Desk c = second.getBean(Desk.class);
            assertSame(a, b);
            assertNotSame(a, c);
        }
    }
}
```

这里的 Desk 故意没有任何字段。比较两份库存数字是否相等，无法判断是不是同一个对象。`assertSame` 检查两个变量是否指向同一对象，`assertNotSame` 要求它们不同。try 的括号里声明了两个资源，分号将它们分开。每个应用上下文是一个独立的容器，分别读取了同一个配置类。

- first 里只有一份名叫 front 的 Desk 定义，所以按类型查和按名称加类型查，都指向同一对象。
- second 也有自己的 front 定义。这个工厂会 new 一个新的 Desk。两个容器相互独立，因此 a 与 c 不同。
- 这说明默认的 singleton 单例作用域针对**当前容器中的一个 Bean 定义**。不是把某个 Java 类限制为全程序只能创建一次。你仍能手动 new，也能为它注册其他定义。

## 一次改动只验证一个猜想

先给 front 再增加一行 `@Scope("prototype")`，放在 @Bean 上面。保持它仍返回 new Desk。再次测试，第一条 assertSame 失败。prototype 称为原型作用域，在这里直接向容器每次索取都会分别执行创建过程。将它改成 assertNotSame，重新验证，然后恢复原文件。若原型 Bean 只在一个单例构造时注入一次，后面普通方法调用不会自动再次注入。

接下来给 Setup 增加 `@Bean Desk back() { return new Desk(); }`。默认名字分别是 front 和 back。`first.getBean(Desk.class)` 这次没有足够信息挑选，会报告 NoUniqueBeanDefinitionException。改成以下三行并调整后面的断言，仍然用原来的两个上下文。

```java
Desk a = first.getBean("front", Desk.class);
Desk b = first.getBean("back", Desk.class);
Desk c = second.getBean("front", Desk.class);
assertNotSame(a, b);
assertNotSame(a, c);
```

若想让某一份成为按类型选择时的优先候选，可在那一份方法上增加 @Primary。如果是构造器依赖希望明确选某一份，常用 `@Qualifier("front")` 标示需要哪一个。先确认类型匹配、别名等实际配置，再决定采取哪种办法。

## 为什么还需要关闭上下文

受管对象可能持有数据库连接池或工作线程。容器在特定阶段执行初始化和销毁回调。上面用 try 管理上下文，离开时触发关闭，适合一次性小程序和测试。prototype 返回给调用方之后的清理责任与默认单例不同，不能推断 close 会替所有已经取走的对象逐一做清理。

<details>
<summary>回到 WiringTest　按名称取出 shelf 和直接 new Wiring.Shelf 都能返回 2，可以用它们替换彼此吗？</summary>

还要检查引用身份和附加行为。容器取出的 shelf 可能是代理，经过它的调用会更新 Trace。手工创建的对象即使使用同一个 Stock，仍不会自动拥有相同的拦截行为。下一篇通过调用计数验证。

</details>

[Bean 作用域](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html)　·　[候选限定](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-qualifiers.html)　·　[生命周期回调](https://docs.spring.io/spring-framework/reference/core/beans/factory-nature.html)

## 换个情况，自己判断

同一容器中两个默认单例 Bean 都是 Desk 类型，名字分别是 east、west，未指定首选项。getBean(Desk.class) 怎样选？

- **A**　因为都是单例，容器会自动把二者合并成同一对象
- **B**　自动返回名称按字母排首位的 east
- **C**　仅按类型不能唯一确定，可显式用名字再配类型取得

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 单例针对每个 Bean 定义。两个定义可以各有一个单例，按类型查找时会产生歧义。

**如果你选了 A**　单例作用域不要求同一 Java 类在整个容器只能有一份定义。

**如果你选了 B**　名称排序没有为按类型查询指定首选对象。

</details>

---

**继续动手**　[不启动 Web 服务，先弄清 Spring 容器究竟做了什么](../practice/03-spring/README.md)　·　[独立完成一道变式](../practice/03-spring/README.md#try-b0304)

**原始资料**　[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/basics.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html)

[← Spring Framework](spring-framework.md)　·　[专题目录](README.md)　·　[面向切面编程 →](spring-aop.md)
