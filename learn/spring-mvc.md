# Spring MVC 追踪一本书，从 URL 的 1 到 JSON 里的 left

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/04-mvc/README.md)　·　[独立练习](../practice/04-mvc/README.md#try-b0306)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

**需要时回看**　[Spring Boot](spring-boot.md)　·　[依赖注入](dependency-injection.md)　·　[Servlet 与 Web 容器](servlet.md)

向 `/api/books/1/borrow` 发送 `{"count":2}`，服务把 1 号书的库存从 2 减到 0。是谁把网址里的文字变成整数？谁选择借阅方法？不足时又是谁决定返回 409？沿着一次请求把每个位置找到。

## 先确认实际输入与输出

在 `practice/04-mvc` 目录运行 `mvn package` 和 `java -jar target/book-http-1.0.jar`。从新启动的服务开始，另开一个终端。下面命令适用于 Bash，PowerShell 7 可改用 curl.exe。配套代码只在内存保存书架，重复借之前要注意上次剩余量。

```sh
curl -i http://127.0.0.1:8394/api/books/1
curl -i -H 'Content-Type: application/json' -d '{"count":2}' http://127.0.0.1:8394/api/books/1/borrow
curl -i -H 'Content-Type: application/json' -d '{"count":1}' http://127.0.0.1:8394/api/books/1/borrow
```

`-i` 显示状态和响应头。`-H` 补充请求头并说明正文格式，`-d` 在这里提供正文并让 curl 使用 POST。外层单引号交给终端处理，里面的双引号属于 JSON。三次应该看到 200 余 2、200 余 0、409 库存不足。再次 GET 可以确认失败没有把库存变成负数。

## 先找到控制器，再读方法签名

MVC 全称 Model、View、Controller，分别指业务数据与规则、给使用者呈现结果的视图、接收和协调请求的控制器。Spring MVC 位于 Servlet 技术之上。DispatcherServlet 作为统一入口，按映射选择控制器方法，准备参数并处理返回结果。传统网页可以把模型交给模板生成 HTML。本例是返回 JSON 的接口，结果交给消息转换器写入响应，无须创建 JSP。

打开 src/main/java/study/Api.java。`@RestController` 标记处理 Web 请求并把返回值写入响应体的类。`@RequestMapping("/api/books")` 给这里的方法提供公共前缀。再看方法。

```java
@PostMapping("/{id}/borrow")
public Stock borrow(@PathVariable("id") int id, @RequestBody Request body) {
    return new Stock(id, inventory.borrow(id, body.count()));
}
```

第一行和类上的前缀组合成完整路径。`{id}` 是占位的一段。@PathVariable("id") 指定从路径中拿它，int 让 MVC 尝试转换成整数。@RequestBody 让 MVC 根据请求类型读取正文，转换为 `record Request(int count)` 对应的对象。body.count() 得到整数 2。这里 Request 是项目里定义的输入数据类型，跟整个 HTTP 请求对象不同。

调用 `inventory.borrow(1, 2)` 前，先找到 Inventory 的来源。Api 内部有一个接受 Inventory 的构造器。Inventory 被 @Service 标记为组件，容器创建 Api 时注入它。控制器本身不用在每次请求中 new 一份新库存。

## 进入业务类，再返回响应

Inventory.java 中 `Map<Integer, Integer>` 表示整数书号对应整数库存。`new HashMap<>(Map.of(1, 2, 2, 0))` 把一组固定初值复制进可修改的映射。`synchronized` 修饰实例方法，进入时需要取得这个实例的锁，让同一个库存对象上的这些操作协调执行。它不能跨多台服务器共享。

| 操作 | 进入后发生什么 | 最后结果 |
| --- | --- | --- |
| 1 号借 2 | 范围正常，读到 2，写回 0 | 返回数字 0 |
| 1 号再借 1 | 范围正常，读到 0，不足 | 抛 IllegalStateException |
| 提交 0 | 数量本身就不合法 | 抛 IllegalArgumentException |
| 9 号查库存 | 映射取到 null | 抛 NoSuchElementException |

第一行继续执行 `new Stock(1, 0)`，生成输出记录。消息转换器把它写为包含 id 和 left 的 JSON。其余分支由 Api 里标注 @ExceptionHandler 的方法处理，@ResponseStatus 指定状态 409、400 或 404。方法还没进入就可能出错，例如把整数路径写成 abc，参数转换会先失败。缺少正确的正文媒体类型还可能触发 415。不要把所有 400 都归给业务类。

## 独立完成一个只预览的请求

目标是访问 `/api/books/1/availability?count=2` 得到可借与否。试着先自己写，要求连续查询不扣书，数量范围沿用 1 到 3。提示，问号后的字段使用 @RequestParam。

<details>
<summary>放在 Api 类的最后一个右花括号之前，复用现有导入和处理器</summary>

```java
public record Preview(int id, int requested, boolean available) {}

@GetMapping("/{id}/availability")
public Preview preview(@PathVariable("id") int id,
                       @RequestParam("count") int count) {
    if (count < 1 || count > 3) {
        throw new IllegalArgumentException();
    }
    int left = inventory.left(id);
    return new Preview(id, count, left >= count);
}
```

preview 的最后一个字段需要真假值，`left >= count` 正好得到 boolean。重新打包启动。先查两次 count=2，两次应为 true。真正 POST 借 2，再查 count=1，应变为 false。查 9 号返回 404。预览与真正借阅之间别人可能已经借走最后一本，所以 POST 仍要重新检查库存。若正式维护两个入口，可把相同的数量规则提成一个方法，避免日后只改其中一处。

</details>

[Spring MVC 的统一入口](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html)　·　[请求映射](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)　·　[请求体](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/requestbody.html)　·　[异常处理](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-exceptionhandler.html)

## 换个情况，自己判断

POST /api/books/8/borrow 的 JSON 正文是 {"count":2}。路径变量绑定 id，正文绑定借阅申请。方法收到哪两个数？

- **A**　id 为 8，count 缺失，因为没有 ?count=2
- **B**　id 为 8，count 为 2
- **C**　id 为 2，count 为 8

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 B。** 先根据路径模板取书号，再按正文结构读取申请数量，两处分别绑定。

**如果你选了 A**　本方法从请求正文取数量。只有设计成读取查询参数时才需要相应的查询字符串。

**如果你选了 C**　这把两个来源颠倒了。网址中的 8 位于书号占位符的位置。

</details>

---

**继续动手**　[用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](../practice/04-mvc/README.md)　·　[独立完成一道变式](../practice/04-mvc/README.md#try-b0306)

**原始资料**　[Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responsebody.html)

[← 约定优于配置](convention.md)　·　[专题目录](README.md)　·　[对象关系映射 →](orm.md)
