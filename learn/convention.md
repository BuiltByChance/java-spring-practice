# 约定优于配置，为什么只改一个 package 就找不到页面

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/04-mvc/README.md)　·　[独立练习](../practice/04-mvc/README.md#try-b0308)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[配置文件、缩进、环境变量与占位符](basics/config.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Spring Boot](spring-boot.md)

一个新类写完并编译进包，服务也启动了，访问时却收到 404。Spring 没有看到这个类吗？还是看到了，却没把它当作控制器？要回答，先分清文件在哪里、编译后的类叫什么、框架去哪里找这三件事。

**约定优于配置**是为常见项目预先选好一组做法。遵守约定就能省去重复说明，偏离时再告诉工具自己的选择。工具仍有明确的查找和判断规则。

## 只移动一个入口

沿用上一节 `practice/04-mvc` 副本中的 Hello.java。若还没有写，先按 Spring Boot 一篇的完整代码加上 GET /hello。确保 /api/books/1 和 /hello 都能打开。接下来每次实验都在个人副本中改动，先停止旧进程。为了排除旧 class 文件干扰，**每次用一份全新的练习副本，只放入当前这一种 Hello.java**，再执行 `mvn package` 和 `java -jar target/book-http-1.0.jar`。

| 相对于 src/main/java 的位置 | 文件第一行 | /hello | /api/books/1 |
| --- | --- | ---: | ---: |
| study/Hello.java | `package study;` | 200 | 200 |
| study/web/Hello.java | `package study.web;` | 200 | 200 |
| outside/Hello.java | `package outside;` | 404 | 200 |

为什么最后一个只有新入口消失？Maven 仍然会编译 src/main/java 下合适的 Java 源文件。执行 `jar --list --file target/book-http-1.0.jar`，能在应用类目录里找到 outside/Hello.class。Spring Boot 的主类 Books 声明在 study 包下。默认组件扫描从它所在的包向下找，outside 不在范围里，所以没有注册相应的控制器。原本就在 study 里的 Api 不受影响。

在第三份副本，将 Books.java 中的启动注解改成以下这一行。重新打包启动。

```java
@SpringBootApplication(scanBasePackages = {"study", "outside"})
```

括号给注解的 scanBasePackages 属性传值，花括号里是两个包名组成的数组。现在两处都进入组件扫描，两个地址应该都恢复 200。实际项目若没有跨包需要，共同上层包更容易理解。此属性针对组件扫描，不能由此推断数据库实体等其他机制都自动跟着改了范围。

## 再做一对容易混淆的对照

把 Hello 放回 study，但去掉 @RestController。类在扫描范围内，仍缺少这里将其标成控制器的注解。再恢复注解，只把 GetMapping 的路径改成 /welcome。此时控制器存在，旧路径 404，新路径 200。

可以把排查顺序记成「文件进包了吗、组件注册了吗、请求匹配了吗、业务返回了什么」。自动配置与这组约定可以协同工作，例如默认准备好 MVC 所需组件，但它不会替没有登记的业务方法猜出访问路径。

<details>
<summary>举一反三　端口从 8394 换成 8395，要改组件扫描范围吗？</summary>

不需要。端口属于服务器运行属性，可用 `--server.port=8395` 在启动时覆盖。控制器的包名和 @GetMapping 不变。这一次要调整的是浏览器地址中的端口。排查时只改和问题相关的一个条件。

</details>

[Spring 组件扫描](https://docs.spring.io/spring-framework/reference/core/beans/classpath-scanning.html)　·　[Maven 的目录约定](https://maven.apache.org/guides/introduction/introduction-to-the-standard-directory-layout.html)

## 换个情况，自己判断

启动类位于 study，默认组件扫描。新控制器的类文件在包里，注解正确，却声明 package catalog.web。优先改哪处？

- **A**　给文件名添加 Controller 后缀而保留原包
- **B**　移到 study.web 包并重新构建
- **C**　把处理方法的 Java 名字改成访问的网址

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 B。** 默认扫描从启动类所在包向下展开。catalog.web 在这个范围之外，也可以显式指定扫描范围。

**如果你选了 A**　后缀方便读者辨认职责，不能扩大组件扫描范围。

**如果你选了 C**　使用映射注解时路径由注解决定。连控制器都未登记，改方法名不能让容器找到它。

</details>

---

**继续动手**　[用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](../practice/04-mvc/README.md)　·　[独立完成一道变式](../practice/04-mvc/README.md#try-b0308)

**原始资料**　[Spring 文档](https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html)

[← Spring Boot](spring-boot.md)　·　[专题目录](README.md)　·　[Spring MVC →](spring-mvc.md)
