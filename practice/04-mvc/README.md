# 04　用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口

[← 上一章](../03-spring/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-04)　·　[下一章 →](../05-data/README.md)

**验收目标**　能按一次 HTTP 请求定位控制器、构造注入、服务规则与响应序列化，并打包启动。

**实测**　Spring Boot 4.0、MockMvc、独立可执行 JAR。验证状态码、响应体、扣减后再读和运行时端口覆盖

<details>
<summary>本章文件 · 6 份</summary>

- [pom.xml](pom.xml)
- [src/main/java/study/Api.java](src/main/java/study/Api.java)
- [src/main/java/study/Books.java](src/main/java/study/Books.java)
- [src/main/java/study/Inventory.java](src/main/java/study/Inventory.java)
- [src/main/resources/application.properties](src/main/resources/application.properties)
- [src/test/java/study/ApiTest.java](src/test/java/study/ApiTest.java)

</details>

<a id="learn-b0307"></a><a id="learn-b0308"></a>

**先读懂这一步**　[Spring Boot](../../learn/spring-boot.md)　·　[约定优于配置](../../learn/convention.md)

<details>
<summary>先修回顾与原始资料 · Spring Boot / 约定优于配置</summary>

**Spring Boot**　在 Spring 基础上用依赖组合与条件式自动配置简化应用启动。类路径上的库、配置属性以及已有 Bean 共同决定某个默认配置是否生效。

[Spring 文档](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html)　·　[独立练习](#try-b0307)

**约定优于配置（Convention over Configuration）**　框架把常见的项目组织方式设为默认行为，开发者只需明确声明例外。理解扫描起点，比记住所有配置项更有助于定位组件缺失。

[Spring 文档](https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html)　·　[独立练习](#try-b0308)

</details>

在本目录使用 JDK 17 和 Maven 3.9，初次构建需要下载依赖。运行 `mvn package`。测试通过后，执行 `java -jar target/book-http-1.0.jar`。服务使用 [application.properties](src/main/resources/application.properties) 中的 127.0.0.1 和 8394。终端 Ctrl+C 结束。再执行 `java -jar target/book-http-1.0.jar --server.port=8395`，验证命令行覆盖。

**[src/main/java/study/Books.java](src/main/java/study/Books.java)**

```java
package study;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class Books {
    public static void main(String[] args) {
        SpringApplication.run(Books.class, args);
    }
}
```

[构建文件](pom.xml) 声明 Web MVC starter 与 Boot 打包插件。SpringApplication 创建应用上下文，自动配置会根据类路径和现有 Bean 等条件决定是否提供默认实现，内嵌服务器随应用启动。主类放在 study 根包，常规扫描便能找到子包组件。若把控制器移出扫描路径，启动成功也可能找不到路由。可临时传 `--debug` 查看条件评估报告。

## 从路由一路跟到库存

<a id="learn-b0306"></a>

**先读懂这一步**　[Spring MVC](../../learn/spring-mvc.md)

<details>
<summary>先修回顾与原始资料 · Spring MVC</summary>

**Spring MVC**　基于 Servlet 的 Web 框架。`DispatcherServlet` 接收请求，通过映射和适配器调用控制器，再根据返回值处理视图或写入响应体。

[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responsebody.html)　·　[独立练习](#try-b0306)

</details>

**[src/main/java/study/Inventory.java](src/main/java/study/Inventory.java)**

```java
package study;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.stereotype.Service;

@Service
public class Inventory {
    private final Map<Integer, Integer> stock = new HashMap<>(Map.of(1, 2, 2, 0));

    public synchronized int left(int id) {
        var n = stock.get(id);
        if (n == null) throw new NoSuchElementException();
        return n;
    }

    public synchronized int borrow(int id, int count) {
        if (count < 1 || count > 3) throw new IllegalArgumentException();
        int n = left(id);
        if (n < count) throw new IllegalStateException();
        stock.put(id, n - count);
        return n - count;
    }
}
```
**[src/main/java/study/Api.java](src/main/java/study/Api.java)**

```java
package study;

import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/books")
public class Api {
    private final Inventory inventory;
    public Api(Inventory inventory) { this.inventory = inventory; }

    public record Request(int count) {}
    public record Stock(int id, int left) {}
    public record Problem(String error) {}

    @GetMapping("/{id}")
    public Stock read(@PathVariable("id") int id) {
        return new Stock(id, inventory.left(id));
    }

    @PostMapping("/{id}/borrow")
    public Stock borrow(@PathVariable("id") int id, @RequestBody Request body) {
        return new Stock(id, inventory.borrow(id, body.count()));
    }

    @ExceptionHandler(NoSuchElementException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Problem missing() { return new Problem("missing"); }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Problem invalid() { return new Problem("count must be 1..3"); }

    @ExceptionHandler(IllegalStateException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public Problem conflict() { return new Problem("not enough copies"); }
}
```

DispatcherServlet 将请求交给匹配的方法。类上的公共路径和方法上的相对路径组合成完整 URL。@PathVariable 转换路径变量，@RequestBody 交给消息转换器处理 JSON，@RestController 让返回值写入响应体。单一构造器表达 Inventory 依赖。服务只判断数量与库存，不依赖 HTTP 类型。控制器把三类业务异常转换成具体状态码。大型应用宜定义更精确的异常类型，并把共享映射放到统一异常处理器。

在 Bash 中按顺序运行以下命令。Windows PowerShell 7 也可把 curl 换成 curl.exe。切换端口时同步修改 URL。

```sh
curl -i http://127.0.0.1:8394/api/books/1
curl -i -H 'Content-Type: application/json' -d '{"count":2}' http://127.0.0.1:8394/api/books/1/borrow
curl -i -H 'Content-Type: application/json' -d '{"count":1}' http://127.0.0.1:8394/api/books/1/borrow
curl -i http://127.0.0.1:8394/api/books/9
```

依次应为 200 且 left 2、200 且 left 0、409、404。传 count 0 返回 400。若得到 415，检查请求 Content-Type。若连接失败，先查进程和端口，别先改控制器映射。synchronized 在同一服务实例内串行化操作，不保护多进程的共同库存，服务重启也会重新初始化。

## 进程内与真实 HTTP 的区别

**[src/test/java/study/ApiTest.java](src/test/java/study/ApiTest.java)**

```java
package study;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
class ApiTest {
    @Autowired WebApplicationContext context;

    @Test void borrowThroughMvc() throws Exception {
        var mvc = MockMvcBuilders.webAppContextSetup(context).build();
        String path = "/api/books/1/borrow";
        mvc.perform(get("/api/books/9")).andExpect(status().isNotFound());
        mvc.perform(post(path).contentType("application/json").content("{\"count\":0}"))
            .andExpect(status().isBadRequest());
        mvc.perform(post(path).contentType("application/json").content("{\"count\":2}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.left").value(0));
        mvc.perform(post(path).contentType("application/json").content("{\"count\":1}"))
            .andExpect(status().isConflict());
        mvc.perform(get("/api/books/1")).andExpect(jsonPath("$.left").value(0));
    }
}
```

MockMvc 使用真正的 MVC 映射和应用上下文，却没有实际监听端口。它能验证请求绑定、状态码和 JSON 字段。仍需要启动打包产物检查端口、配置与真实 HTTP。测试里有状态顺序，若拆分多个方法，请为每个用例准备独立状态，不能依靠测试运行顺序。

## 练习

新增 `GET /api/books/1/availability?count=2`，只预估能否借阅，不扣库存。未知书仍返回 404。写两次查询和一次真实借阅来证明查询没有副作用。

<details>
<summary>参考思路</summary>

用 @RequestParam 接收 count，复用范围规则，取一次 left 后比较。新建只包含 id、requested 与 available 的响应类型。按「预计借 2 → 再预计借 2 → 真借 2 → 再预计借 1」顺序测试，前三次允许，最后一次不可借。预估无法替代写入侧再次判断。

</details>

[Boot 构建](https://docs.spring.io/spring-boot/4.0/reference/using/build-systems.html) · [自动配置](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html) · [MVC 方法参数与结果](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods.html) · [MockMvc](https://docs.spring.io/spring-framework/reference/testing/mockmvc.html)

## 分项练习

先合上示例，完成下列改写或推演，再展开核对。每次保留一份能证明结果的记录，例如测试输出、前后对照或时序图。

<a id="try-b0307"></a>

### Spring Boot

在项目根运行 mvn package，关掉 IDE 后只靠构建产物启动服务，并换一个端口。

<details>
<summary>核对做法与结果</summary>

使用 java -jar 启动可执行包，传入 --server.port=8395。检查服务日志和新端口的 API 响应。内嵌容器、依赖和入口由打包配置组织，不能把普通类文件改名当作可执行包。

[回看讲解](#learn-b0307)

</details>

<a id="try-b0308"></a>

### 约定优于配置（Convention over Configuration）

同一个包分别使用默认配置与命令行覆盖值启动。列出哪些默认设置成立需要前提。

<details>
<summary>核对做法与结果</summary>

比较实际监听端口，利用 --debug 的条件报告检查类路径、现有 Bean 和属性。若组件挪出启动类的扫描范围，先查扫描路径和注册条件，不能期待约定自动发现所有包。

[回看讲解](#learn-b0308)

</details>

<a id="try-b0306"></a>

### Spring MVC

为 /api/books/{id}/borrow 准备无效数量、缺失书号和超库存三种请求。

<details>
<summary>核对做法与结果</summary>

按绑定、服务规则、异常映射三层定位。检查 400、404、409 及对应 JSON 字段，最后 GET 确认库存未变。用层内请求测试和实际 HTTP 调用各验一次。

[回看讲解](#learn-b0306)

</details>

---

[← 上一章](../03-spring/README.md)　·　[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-04)　·　[下一章 →](../05-data/README.md)
