# Spring Boot 为什么只写一个 main 就能启动网站

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/04-mvc/README.md)　·　[独立练习](../practice/04-mvc/README.md#try-b0307)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[配置文件、缩进、环境变量与占位符](basics/config.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Spring Framework](spring-framework.md)　·　[Spring 容器](spring-container.md)　·　[WAR 包](war.md)

前面的 Servlet 实验有一份 RunWar.java，亲自创建 Tomcat、指定地址、加载 WAR、调用 start。打开这次的 Books.java，main 里只有一行。服务器从哪里来，Spring 又怎样知道要扫描哪个目录？这次先启动一个现成服务，再添一个自己写的地址。

## 先把应用跑到能访问

用 JDK 17、Maven 3.9，在 `practice/04-mvc` 的练习副本打开终端。运行以下两条命令，第一条成功后再运行第二条。

```sh
mvn package
java -jar target/book-http-1.0.jar
```

Maven 根据 pom.xml 准备依赖、编译、运行测试并打包。用到的 Spring Boot Maven 插件会把本项目做成包含相应启动信息和依赖的可执行 JAR。`java -jar` 让 Java 按包的入口启动。这次不需要单独配置 CATALINA_HOME。保持终端运行，访问 `http://127.0.0.1:8394/api/books/1`，预期看到 id 为 1、left 为 2 的 JSON。若提示端口被占用，后面有只对这次生效的换端口方法。

## 从 main 一路找出三个线索

第一处在 `src/main/java/study/Books.java`，文件的核心部分如下。

```java
@SpringBootApplication
public class Books {
    public static void main(String[] args) {
        SpringApplication.run(Books.class, args);
    }
}
```

`Books.class` 是交给启动程序的主要配置类型，args 是启动时传入的字符串数组。run 建立 Spring 应用上下文并完成启动。注解 @SpringBootApplication 合并了配置、自动配置和组件扫描等常用能力。扫描通常从主类所在的包开始，这里就是 study 以及它下面的包。Inventory 标了 @Service，Api 标了 @RestController，因而可以在扫描中被识别。

第二处在 pom.xml。`spring-boot-starter-webmvc` 是一组配套依赖的入口，称作 starter，当前项目由它带入 MVC 和默认内嵌 Web 服务器等组件。Boot 的**自动配置**会检查运行时能找到哪些类、已经注册哪些对象、怎样设置了属性，再决定应用哪些默认配置。它仍然使用前面学到的 Spring 容器。没有相关依赖的普通命令行项目也能使用 Spring Boot，不一定开启网站。

第三处在 `src/main/resources/application.properties`。`server.address=127.0.0.1` 限定监听本机，`server.port=8394` 设定端口。运行下面命令前用 Ctrl+C 停掉刚才的应用。

```sh
java -jar target/book-http-1.0.jar --server.port=8395
```

现在访问 `http://127.0.0.1:8395/api/books/1`。这次命令行参数覆盖了包内文件中的端口，jar 本身没有改变。省略这个参数再启动又回到 8394。可以额外传 `--debug`，在启动日志的条件评估报告中搜索 WebMvcAutoConfiguration，观察匹配依据。读日志时先找 Started、实际端口，失败再看原因行。

## 自己加一个完全独立的入口

停止服务。在 `src/main/java/study` 新建 `Hello.java`，输入以下完整内容。

```java
package study;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class Hello {
    @GetMapping("/hello")
    public String hello() {
        return "book service ready";
    }
}
```

重新执行 mvn package 和默认端口的启动命令。访问 `http://127.0.0.1:8394/hello`，直接得到 book service ready。@RestController 让这里的方法结果写进 HTTP 响应体。@GetMapping 将 GET 与 /hello 对应。方法名可以改成 greeting，只要注解中的路径保持不变，网址不需要跟着变。

想确认库是否真的打进包里，可执行 `jar --list --file target/book-http-1.0.jar`。在大量行中找 BOOT-INF/classes 下自己的 Books.class、Hello.class 和 BOOT-INF/lib 下的 Web 相关 JAR。编辑源码之后若只重启旧包就找不到变化，先查打包时间和清单。

## 判断是哪一层的问题

| 现象 | 第一个检查点 |
| --- | --- |
| mvn package 没有成功 | 是下载、Java 编译还是测试失败 |
| 报端口已被占用 | 改用另一个空闲端口，核对浏览器地址 |
| 旧 /api/books/1 能打开，新 /hello 返回 404 | Hello 是否进包、扫描范围、映射路径和请求方法 |
| 访问 /api/books/9 返回 404 | 原始示例里对未知书号主动返回的结果，检查响应内容 |

<details>
<summary>换个项目结构　把 Hello 移到 study.web 包，扫描还会发现吗？</summary>

将文件放到 study/web，第一行改为 `package study.web;`，重新打包启动。它仍在 study 的子包中，能找到。若变成与 study 同级的 outside 且未另外配置扫描范围，这个入口通常消失。不要只移动文件而不修改 package 声明。读下一篇时可以用这两个包名做完整对照。

</details>

[Spring Boot 项目结构](https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html)　·　[启动类注解](https://docs.spring.io/spring-boot/reference/using/using-the-springbootapplication-annotation.html)　·　[外部配置](https://docs.spring.io/spring-boot/reference/features/external-config.html)　·　[可执行包](https://docs.spring.io/spring-boot/specification/executable-jar/nested-jars.html)

## 换个情况，自己判断

默认端口在应用配置里是 8394，这次启动时加了 --server.port=8395，正常生效。停止后去掉参数再启动，端口是什么？

- **A**　8394
- **B**　8395
- **C**　8080

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 A。** 命令行只覆盖这一次启动的取值。文件里的默认值仍为 8394，且题中没有其他覆盖来源。

**如果你选了 B**　命令行不会把参数反写进打好的应用包。

**如果你选了 C**　只有在没有本项目端口设置等条件下，才会使用框架通常的默认端口。

</details>

---

**继续动手**　[用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](../practice/04-mvc/README.md)　·　[独立完成一道变式](../practice/04-mvc/README.md#try-b0307)

**原始资料**　[Spring 文档](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html)

[← 面向切面编程](spring-aop.md)　·　[专题目录](README.md)　·　[约定优于配置 →](convention.md)
