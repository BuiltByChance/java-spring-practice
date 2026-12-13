# 03　不启动 Web 服务，先弄清 Spring 容器究竟做了什么

[← 上一章](../02-servlet/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-03)　·　[下一章 →](../04-mvc/README.md)

**验收目标**　会注册 Bean，沿构造器解释依赖来源，用精确计数检查哪些方法经过切面。

**实测**　Spring Framework 7、AspectJ 注解和 JUnit。对照手工构造、容器代理和内部调用

<details>
<summary>本章文件 · 3 份</summary>

- [pom.xml](pom.xml)
- [src/main/java/study/Wiring.java](src/main/java/study/Wiring.java)
- [src/test/java/study/WiringTest.java](src/test/java/study/WiringTest.java)

</details>

<a id="learn-b0301"></a><a id="learn-b0302"></a><a id="learn-b0303"></a><a id="learn-b0304"></a>

**先读懂这一步**　[Spring Framework](../../learn/spring-framework.md)　·　[控制反转](../../learn/inversion-of-control.md)　·　[依赖注入](../../learn/dependency-injection.md)　·　[Spring 容器](../../learn/spring-container.md)

<details>
<summary>先修回顾与原始资料 · Spring Framework / 控制反转 / 依赖注入 / Spring 容器</summary>

**Spring Framework**　Java 应用框架，围绕对象装配提供事务、数据访问、Web 开发等模块。应用可以选择所需模块，将核心业务写在普通 Java 对象中。

[Spring 文档](https://docs.spring.io/spring-framework/reference/overview.html)　·　[独立练习](#try-b0301)

**控制反转（IoC，Inversion of Control）**　把对象创建、依赖选择或调用时机等控制权交给外部机制。以 Spring 为例，容器根据配置创建对象并装配它们之间的关系。

[Spring 文档](https://docs.spring.io/spring-framework/reference/core/beans/introduction.html)　·　[独立练习](#try-b0302)

**依赖注入（DI，Dependency Injection）**　对象通过构造器、工厂方法参数或属性接收协作者。构造器注入可直接表达必需依赖，便于在不同环境里单独创建和测试对象。

[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-qualifiers.html)　·　[独立练习](#try-b0303)

**Spring 容器（IoC Container）**　`ApplicationContext` 读取配置，创建并管理称为 Bean 的对象。对象作用域决定实例如何复用，默认单例按容器内的 Bean 定义计算。

[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/basics.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html)　·　[独立练习](#try-b0304)

</details>

在本目录执行 `mvn test`。第二个测试会调用 left，再调用内部两次用 left 的 twice，最后自己 new 一个 Shelf。先在纸上猜测 trace 的最终值。示例只引入 [Spring Context 和切面依赖](pom.xml)，没有 Web 服务器和数据库。

**[src/main/java/study/Wiring.java](src/main/java/study/Wiring.java)**

```java
package study;

import java.util.concurrent.atomic.AtomicInteger;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.context.annotation.*;

@Configuration(proxyBeanMethods = false)
@EnableAspectJAutoProxy
public class Wiring {
    public interface Stock {
        int left(int id);
    }

    public static class Shelf {
        private final Stock stock;
        public Shelf(Stock stock) { this.stock = stock; }

        public int left(int id) { return stock.left(id); }

        public int twice(int id) { return left(id) + left(id); }
    }

    @Aspect
    public static class Trace {
        private final AtomicInteger total = new AtomicInteger();

        @Around("bean(shelf) && execution(public int *(..))")
        public Object count(ProceedingJoinPoint point) throws Throwable {
            total.incrementAndGet();
            return point.proceed();
        }

        public int calls() { return total.get(); }
    }

    @Bean Stock stock() { return id -> id == 1 ? 2 : 0; }
    @Bean Shelf shelf(Stock source) { return new Shelf(source); }
    @Bean Trace trace() { return new Trace(); }
}
```

## 分三步装配

1. Stock 描述“如何取得库存”。Shelf 构造器要求提供一个 Stock，因此可以直接传 `id -> 8` 测试。即使调用者手工装配，也已经在使用构造器依赖注入。
2. @Configuration 提供 Bean 定义。容器先知道 stock 的类型与创建方法，创建 shelf 时会为工厂方法的 Stock 参数找候选对象。这里由配置统一决定具体实现，业务对象只依赖接口。这是控制反转在对象创建上的一种体现。
3. AnnotationConfigApplicationContext 读取定义、创建对象并管理生命周期。默认单例范围是一个容器中该 Bean 定义对应的单例。用 assertSame 比较按名称与类型取得的引用。离开 try 块时关闭容器。

若第二个实现也声明成 Stock，注入可能出现候选歧义。可在工厂方法参数上使用 `@Qualifier("stock")` 或将一种实现标为 @Primary，并写测试表明实际拿到了哪一个。注意本例关闭配置类方法代理，工厂之间应通过参数注入，直接调用另一个工厂方法可能创建额外对象。

## 数清 AOP 边界

<a id="learn-b0305"></a>

**先读懂这一步**　[面向切面编程](../../learn/spring-aop.md)

<details>
<summary>先修回顾与原始资料 · 面向切面编程</summary>

**面向切面编程（AOP，Aspect-Oriented Programming）**　把计时、日志和事务等跨多个方法的共同行为提取为切面。Spring AOP 常用代理拦截符合条件的方法调用，在目标方法前后执行附加逻辑。

[Spring 文档](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html)　·　[独立练习](#try-b0305)

</details>

**[src/test/java/study/WiringTest.java](src/test/java/study/WiringTest.java)**

```java
package study;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import static org.junit.jupiter.api.Assertions.*;

class WiringTest {
    @Test void pureConstructor() {
        var shelf = new Wiring.Shelf(id -> 8);
        assertEquals(8, shelf.left(1));
    }

    @Test void throughContainer() {
        try (var ctx = new AnnotationConfigApplicationContext(Wiring.class)) {
            var shelf = ctx.getBean(Wiring.Shelf.class);
            var trace = ctx.getBean(Wiring.Trace.class);
            assertSame(shelf, ctx.getBean("shelf"));
            assertEquals(2, shelf.left(1));
            assertEquals(1, trace.calls());
            assertEquals(4, shelf.twice(1));
            assertEquals(2, trace.calls());
            var direct = new Wiring.Shelf(ctx.getBean(Wiring.Stock.class));
            assertEquals(2, direct.left(1));
            assertEquals(2, trace.calls());
        }
    }
}
```

@EnableAspectJAutoProxy 使匹配到的 Spring Bean 可以由代理包装。切点限定名为 shelf 且返回 int 的公开方法。环绕通知在调用前累加一次，再用 proceed 继续执行并返回真实结果。这里度量的是尝试次数，失败时也已计入。用 AtomicInteger 保证计数更新的原子性，它不会替业务数据提供事务。

| 操作 | 方法结果 | 累计通知 |
| --- | --- | --- |
| 代理的 left(1) | 2 | 1 |
| 代理的 twice(1) | 4 | 2 |
| 手工创建对象再调 left(1) | 2 | 2 |

twice 里的两次 left 是目标对象自身内部调用，没有再从外面经过代理。直接 new 的对象也没有代理。遇到声明式事务或计时切面“看起来不工作”，先核对引用来源、切点范围、方法是否可代理和调用方向。若要独立增强内部工作，通常可抽成另一个受容器管理的协作对象。

## 动手改

把计数从「尝试」改成「成功返回」。让数据源在书号无效时抛异常，验证调用方仍然能捕获原异常。

<details>
<summary>参考验收</summary>

改为先 `Object answer = point.proceed()`，再增加成功次数并返回 answer。给 stock 的实现补无效书号分支，按成功、失败、成功顺序直接经代理调用。计数应为 2，失败方法不能悄悄返回 0。若还要收集耗时，把结束时间放在 finally 中，这样失败请求也能留下耗时。

</details>

[Spring IoC](https://docs.spring.io/spring-framework/reference/core/beans/introduction.html) · [依赖](https://docs.spring.io/spring-framework/reference/core/beans/dependencies.html) · [代理与内部调用](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html)

## 分项练习

先合上示例，完成下列改写或推演，再展开核对。每次保留一份能证明结果的记录，例如测试输出、前后对照或时序图。

<a id="try-b0301"></a>

### Spring Framework

把库存实现换成固定返回 8 的测试版本，分别用普通 Java 与 Spring 上下文组装。

<details>
<summary>核对做法与结果</summary>

普通版本直接把实现传入构造器，容器版注册该依赖并取出 Shelf。相同输入应得到相同业务值。另查代理调用、生命周期等由容器提供的行为是否出现。

[回看讲解](#learn-b0301)

</details>

<a id="try-b0302"></a>

### 控制反转（IoC，Inversion of Control）

移除配置里的一个必要依赖，预测在哪一阶段暴露问题。

<details>
<summary>核对做法与结果</summary>

Shelf 不再自行选择或创建 Stock。普通单例配置在刷新上下文、构造 Bean 时发现所需对象缺失。沿异常链定位缺失类型并补注册，核对实际注入的是预期实现。

[回看讲解](#learn-b0302)

</details>

<a id="try-b0303"></a>

### 依赖注入（DI，Dependency Injection）

给同一接口注册两个 Stock 实现，让 Shelf 明确使用其中一个。

<details>
<summary>核对做法与结果</summary>

先观察未限定时的候选歧义，再在构造或配置参数加匹配的 @Qualifier，或给默认实现明确优先级。用两个能返回不同数值的实现验证选择结果，避免仅判断启动成功。

[回看讲解](#learn-b0303)

</details>

<a id="try-b0304"></a>

### Spring 容器（IoC Container）

连续两次以名称和类型取出 shelf，再创建第二个上下文。对象身份是否相同？

<details>
<summary>核对做法与结果</summary>

在当前默认单例作用域内两种查找取到同一个对象。另一独立上下文有自己的实例与依赖。关闭两个上下文，避免把容器单例理解为整个 JVM 只能有一份。

[回看讲解](#learn-b0304)

</details>

<a id="try-b0305"></a>

### 面向切面编程（AOP，Aspect-Oriented Programming）

按先后调用代理的 left、twice，再调用直接 new 的对象。先写下每步累计追踪次数。

<details>
<summary>核对做法与结果</summary>

本例应是 1、2、2。twice 内部直接调用本对象方法没有再次越过代理边界，直接构造的对象也未走该代理。用测试数出调用次数，不能用返回金额反推切面次数。

[回看讲解](#learn-b0305)

</details>

---

[← 上一章](../02-servlet/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-03)　·　[下一章 →](../04-mvc/README.md)
