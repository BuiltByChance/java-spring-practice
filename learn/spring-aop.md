# Spring AOP 为什么执行了三次 left，计数器却只增加两次

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/03-spring/README.md)　·　[独立练习](../practice/03-spring/README.md#try-b0305)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

**需要时回看**　[Spring 容器](spring-container.md)　·　[Spring Framework](spring-framework.md)

图书查询需要记录每次对外的调用。一个做法是在每个目标方法开头都写计数代码，后来还要统一计算耗时和失败次数，修改会散落到各个类里。面向切面编程（AOP）让你单独说明「哪些调用要附加什么行为」。先体验一个手写的外层对象，再看 Spring 怎样把它装进去。

## 先写一个只有两层的普通 Java 程序

在新目录保存 `CounterDemo.java`，运行 `javac -encoding UTF-8 CounterDemo.java` 和 `java -cp . CounterDemo`。

```java
public class CounterDemo {
    static class Real {
        int left() { return 2; }
        int twice() { return left() + left(); }
    }

    static class Wrapper {
        private final Real target = new Real();
        private int calls = 0;
        int left() {
            calls++;
            return target.left();
        }
        int twice() {
            calls++;
            return target.twice();
        }
    }

    public static void main(String[] args) {
        Wrapper desk = new Wrapper();
        System.out.println(desk.left());
        System.out.println(desk.twice());
        System.out.println(desk.calls);
    }
}
```

输出是 2、4、2。Wrapper 先执行 `calls++`，让自己的计数增加 1，再转交给 target。第一次从外面调用 left 经过一次 Wrapper。第二次从外面调用 twice 也只经过一次 Wrapper。Real 里面的两个 left 直接在 Real 自身上调用，没有再走外层。于是实际计算库存三次，外面只数到两次入口。这份手写代码用于说明调用路径，没有实现 Spring 的动态代理机制。

## 在配套程序里认出这两层

进入 `practice/03-spring`，运行 `mvn "-Dtest=WiringTest#throughContainer" test`。打开 Wiring.java，找到 Trace 和 Shelf。这里 Spring 为满足条件的受管 Shelf 建立了一个**代理**。调用方拿到的是能代它接收方法调用的对象。代理在必要时执行附加逻辑，再把执行交给目标。Shelf 方法本身没有计数代码。

```java
@Around("bean(shelf) && execution(public int *(..))")
public Object count(ProceedingJoinPoint point) throws Throwable {
    total.incrementAndGet();
    return point.proceed();
}
```

这部分是从 Trace 里抽出来的，直接读原文件即可。按使用次序拆开术语。

| 名字 | 在这里看什么 |
| --- | --- |
| 切面 Aspect | Trace 这个集中声明附加规则与行为的类 |
| 切点 Pointcut | 选择要匹配哪些方法的表达式 |
| 通知 Advice | 匹配后要执行的逻辑，这里是 count |
| 连接点 Join point | 当前被拦截的方法执行，可以从参数 point 获取相关信息 |
| 环绕 Around | 有机会在继续执行前后分别做事，甚至决定是否继续 |

`bean(shelf)` 指名字为 shelf 的受管对象。`&&` 表示还要同时满足另一条件。`execution(public int *(..))` 选择公开、返回 int 的方法，星号匹配方法名，两个点允许不同的参数列表。这里采用 Spring 的代理式 AOP，匹配的调用也必须实际经过代理。

total 用的是 AtomicInteger，incrementAndGet 把加一作为一次原子操作完成。`point.proceed()` 让调用沿着后续逻辑继续，一直到目标方法，再把结果返回。`throws Throwable` 允许原调用抛出的错误继续传给上层。若忘记 proceed，原方法可能根本没有执行。

## 对照三次操作

| WiringTest 中的动作 | 目标操作结果 | 完成后的 trace.calls() |
| --- | ---: | ---: |
| 经容器取到的 shelf.left(1) | 2 | 1 |
| 同一代理调用 shelf.twice(1) | 4 | 2 |
| 手工 new 得到的 direct.left(1) | 2 | 2 |

在最后一个操作之前，目标 Shelf.left 的方法体总共执行过三次，所以标题中的问题只数前两行。第三行又多执行一次方法体，外层计数没有变。AOP 统计量到底代表什么，取决于匹配范围、调用路径和通知的具体位置。

## 让“请求过”与“成功过”出现区别

在练习副本把 stock 工厂返回的表达式改成下面这一段。它接收 id，遇到 0 主动抛出异常，其他输入沿用原规则。

```java
return id -> {
    if (id == 0) throw new IllegalArgumentException("id");
    return id == 1 ? 2 : 0;
};
```

在 throughContainer 最后的断言后、仍在 try 内，追加 `assertThrows(IllegalArgumentException.class, () -> shelf.left(0));` 和 `assertEquals(3, trace.calls());`。先运行。目标方法失败了，原版却在执行前就加了一次，所以这次计数为 3。

<details>
<summary>自己改成只计成功，仍让调用方收到原异常</summary>

把 count 方法体改成下面三行。

```java
Object answer = point.proceed();
total.incrementAndGet();
return answer;
```

成功时才执行第二行。若抛出异常，计数没有变化，异常照常传播。把刚加的最后一条断言改成期望 2，其他断言保留。若想收集无论成功或失败的耗时，再考虑 finally，因为其中代码在异常传播时也会执行。

</details>

[Spring 代理和内部调用](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html)　·　[切点表达式](https://docs.spring.io/spring-framework/reference/core/aop/ataspectj/pointcuts.html)　·　[环绕通知](https://docs.spring.io/spring-framework/reference/core/aop/ataspectj/advice.html)

## 换个情况，自己判断

代理只统计经过它的公开 int 方法。通过同一代理连调两次 twice，每次内部直接调用本对象的 left 两次。计数增多少？

- **A**　2
- **B**　6
- **C**　4

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 A。** 两次从外部进入代理。目标内部直接调用自己的方法，没有再次经过这层代理。

**如果你选了 B**　两个入口加四次内部调用是方法体的总次数。要让六次都被统计，必须改变实际拦截路径。

**如果你选了 C**　这是 left 方法体运行的次数，计数逻辑挂在代理入口上。

</details>

---

**继续动手**　[不启动 Web 服务，先弄清 Spring 容器究竟做了什么](../practice/03-spring/README.md)　·　[独立完成一道变式](../practice/03-spring/README.md#try-b0305)

**原始资料**　[Spring 文档](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html)

[← Spring 容器](spring-container.md)　·　[专题目录](README.md)　·　[Spring Boot →](spring-boot.md)
