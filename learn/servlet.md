# Servlet 的 doGet 没人调用，浏览器为什么却拿到了书号

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/02-servlet/README.md)　·　[独立练习](../practice/02-servlet/README.md#try-b0203)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Java](java.md)　·　[J2EE](j2ee.md)

普通程序由你在 main 里决定调用哪个方法。现在一个读者在地址栏输入 `http://127.0.0.1:8392/library/book?id=1`，你的 Java 程序要接到这件事。Web 容器在中间等请求，再替你调用相应的处理方法。我们先做一个只显示固定文字的 Servlet，然后让它读参数。

## 用最小版本确认调用方向

复制 `practice/02-servlet`，按实作设置 JDK 17 和 Tomcat 11 的 CATALINA_HOME。保留原文件的副本到项目目录外。将练习副本中的 src/study/BookServlet.java 暂时全部换成以下内容。

```java
package study;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet("/book")
public class BookServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {
        resp.setContentType("text/plain;charset=UTF-8");
        resp.getWriter().println("已经进入 doGet");
    }
}
```

在副本根目录执行配套实作中对应自己终端的两条 javac、两条 jar 和最后的 java 命令。它们分别编译应用、编译启动器、打包、核对内容、启动独立容器。下一篇会单独拆开打包命令。保持运行，打开上面的网址，看到「已经进入 doGet」。先把 id 改成 2，会发现输出没有变。原因是现在代码没有读取它。

## 逐个找出谁负责哪一段地址

| 地址的一部分 | 对应代码 | 含义 |
| --- | --- | --- |
| 127.0.0.1:8392 | RunWar 中的地址与端口 | 当前电脑上的这个容器 |
| /library | `server.addWebapp("/library", …)` | 选择容器内的这个应用，称作上下文路径 |
| /book | `@WebServlet("/book")` | 选择要执行的 Servlet |
| ?id=1 | `req.getParameter("id")` | 读取这次请求带来的参数 |

`extends HttpServlet` 表示从已有类继承处理 HTTP 的通用能力。容器接收请求，按照映射选择 Servlet，HttpServlet 的处理逻辑再按 HTTP 方法分派。浏览器用 GET 访问时进入我们覆盖的 doGet。`@Override` 要求编译器核对确实覆盖了已有方法。试着把名字误写成 doget，重新编译时就能发现拼写错误。

`protected` 是 Java 的访问级别，允许同包代码及满足条件的子类访问。`void` 表示不经 Java 返回值交回页面。req 表示容器准备的这次请求，resp 是用来设置响应的对象。先设内容类型，再取用于书写文字的 Writer，调用 println 把结果写进响应。若写 `System.out.println`，文字会去服务端终端。`throws IOException` 声明写入时可能发生的异常交给调用方处理。

## 让两个地址真的给出不同结果

停止服务。下面这段只替换方法大括号内原本的两行，其他部分保留。重新编译打包并启动。

```java
String id = req.getParameter("id");
if (id == null || !id.matches("[1-9][0-9]{0,5}")) {
    resp.sendError(400);
    return;
}
if (!id.equals("1") && !id.equals("2")) {
    resp.sendError(404);
    return;
}
int stock = id.equals("1") ? 2 : 0;
resp.setContentType("text/plain;charset=UTF-8");
resp.getWriter().println("书号 " + id + " 可借 " + stock + " 本");
```

参数 id 先是字符串，没传时为 null。`||` 左边为真时不再执行右边，因此先判断 null 能避免在空引用上调用方法。matches 按模式检查整个字符串。`[1-9]` 要求第一位是 1 到 9 中的一个，`[0-9]{0,5}` 表示后面再跟 0 到 5 个数字。`!` 表示取反。第一段拒绝缺失、字母、0、前导 0 和过长格式。sendError 设置 HTTP 错误，随后的 return 防止继续写成功内容。

`id.equals("1")` 比较两个字符串的内容。对引用用 == 判断的是是否指同一个对象，不能代替字符串内容比较。两个“不等于”用 && 连接，表示两个合法书号都没匹配。只有通过才计算库存。`条件 ? 2 : 0` 表示条件成立取 2，否则取 0。

依次访问 /library/book、带 ?id=x、?id=9、?id=1、?id=2。打开浏览器开发者工具 Network，核对状态码 400、400、404、200、200。最后一个显示 0 本，仍是一条成功的查询。

## 把页面交给 JSP

还原最初的 BookServlet.java。前面的验证相同，原版最后使用 `req.setAttribute` 将整数放在这一次请求对象上，通过 `forward(req, resp)` 把同一对对象转交给内部 JSP。浏览器地址栏不会因此变化。视图可以读取已验证的值。原版还声明 throws ServletException，包含转发可能带来的 Servlet 错误。

容器会管理 Servlet 的创建、初始化、处理请求和销毁。同一个实例可能同时处理多个访问。把 id 和 stock 留在方法内作为本次调用的局部变量。若把「当前读者的书号」存进共享实例字段，另一次请求有可能在这次用完前改掉它。

<details>
<summary>改写题　书号 3 新增 5 本，只加一个库存判断够吗？</summary>

先扩充第二个条件，只有三次 equals 比较都没匹配才返回 404。再把赋值写成 `int stock = id.equals("1") ? 2 : (id.equals("3") ? 5 : 0);`。重新构建后，1、2、3 分别显示 2、0、5，9 仍为 404。书目继续增长时，换成按书号查表，避免校验列表和库存列表分开维护。

</details>

[HttpServlet 的方法约定](https://jakarta.ee/specifications/servlet/6.1/apidocs/jakarta.servlet/jakarta/servlet/http/HttpServlet.html)　·　[ServletRequest 参数与属性](https://jakarta.ee/specifications/servlet/6.1/apidocs/jakarta.servlet/jakarta/servlet/ServletRequest.html)

## 换个情况，自己判断

容器把 /book 的两个并发请求交给同一个 Servlet。把当前读者的编号存入它的实例字段，有什么后果？

- **A**　浏览器会自动按不同的请求创建两个 Java 对象
- **B**　请求共享同一个实例，可能误读另一个读者的编号
- **C**　每次调用 doGet 都会自动复制所有实例字段

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 B。** 实例字段属于这一个共享对象。请求专属数据宜用方法局部变量或当前请求对象携带。

**如果你选了 A**　浏览器发送 HTTP 请求，Java 对象的创建和调度由服务器一侧的容器管理。

**如果你选了 C**　每次调用都有自己的局部变量。共享对象的字段没有按请求复制。

</details>

---

**继续动手**　[Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](../practice/02-servlet/README.md)　·　[独立完成一道变式](../practice/02-servlet/README.md#try-b0203)

**原始资料**　[jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1)

[← J2EE](j2ee.md)　·　[专题目录](README.md)　·　[WAR 包 →](war.md)
