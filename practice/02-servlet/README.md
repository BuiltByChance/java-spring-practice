# 02　Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR

[← 上一章](../01-java/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-02)　·　[下一章 →](../03-spring/README.md)

**验收目标**　找到一次请求的上下文路径、Servlet 映射和模板，并区分字节码、容器 API 与部署包。

**实测**　JDK 17、Tomcat 11、本机独立容器。核对 WAR 内容、浏览器操作、400 / 404 和受保护的视图路径

<a id="learn-b0202"></a><a id="learn-b0203"></a>

<details>
<summary>先修回顾与原始资料 · J2EE / Servlet 与 Web 容器</summary>

**J2EE（Java 2 Platform, Enterprise Edition）**　J2EE 是 Java 企业平台的历史名称，后续演变为 Java EE 和 Jakarta EE。平台规定 Web 组件等标准，由兼容的服务器或容器实现。

[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/Overview2.html)　·　[tomcat.apache.org](https://tomcat.apache.org/migration-10.html)

**Servlet 与 Web 容器（Servlet Container）**　Servlet 是处理请求、构造响应的服务器端 Java 组件。Web 容器管理组件生命周期，将匹配 URL 的请求交给相应组件处理。

[jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1)

</details>

J2EE 是早期企业 Java 平台名称，后来演进为 Java EE、Jakarta EE。阅读历史工程要先确认规范版本。这里练习它延续下来的 Web 模型，使用 Tomcat 11 与 Jakarta Servlet 6.1。旧示例中的 javax.servlet 类和当前 jakarta.servlet 类不能直接混用。Tomcat 提供 Web 容器相关能力，不能由此推断所有 Jakarta EE 规范的服务都已提供。

安装 JDK 17 并解压 [Tomcat 11 二进制发行包](https://tomcat.apache.org/download-11.cgi)。把 CATALINA_HOME 设置为该目录。下面只读里面的 lib 与 bin/tomcat-juli.jar，在当前章建立独立运行目录，无需注册系统服务。

## 先构建，再定位 URL

<a id="learn-b0206"></a>

<details>
<summary>先修回顾与原始资料 · WAR 包</summary>

**WAR 包（Web Application Archive，.war）**　WAR 按约定目录结构打包 Java Web 模块。常见内容有页面、静态资源、`WEB-INF/classes` 下的应用类和 `WEB-INF/lib` 下的依赖。

[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/WebApp3.html)　·　[jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1)

</details>

在 Bash 中使用以下命令。路径中有空格也要保留引号。

```bash
javac -encoding UTF-8 -cp "$CATALINA_HOME/lib/*" -d web/WEB-INF/classes src/study/BookServlet.java
javac -encoding UTF-8 -cp "$CATALINA_HOME/lib/*" -d classes RunWar.java
jar --create --file library.war -C web .
jar --list --file library.war
java -cp "classes:$CATALINA_HOME/lib/*:$CATALINA_HOME/bin/tomcat-juli.jar" RunWar
```

PowerShell 的等价操作如下。

```powershell
javac -encoding UTF-8 -cp "$env:CATALINA_HOME/lib/*" -d web/WEB-INF/classes src/study/BookServlet.java
javac -encoding UTF-8 -cp "$env:CATALINA_HOME/lib/*" -d classes RunWar.java
jar --create --file library.war -C web .
jar --list --file library.war
java -cp "classes;$env:CATALINA_HOME/lib/*;$env:CATALINA_HOME/bin/tomcat-juli.jar" RunWar
```

WAR 顶层要直接出现 WEB-INF，而非多包一层 web。应用字节码在 WEB-INF/classes，额外应用依赖通常在 WEB-INF/lib。Servlet API 由容器提供。同一进程中，RunWar 用发行包中的类创建监听 127.0.0.1 的容器，把 WAR 挂到 /library。

**[RunWar.java](RunWar.java)**

```java
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.catalina.startup.Tomcat;

public class RunWar {
    public static void main(String[] args) throws Exception {
        var server = new Tomcat();
        var base = Files.createDirectories(Path.of("local-tomcat").toAbsolutePath());
        Files.createDirectories(base.resolve("webapps"));
        server.setBaseDir(base.toString());
        server.setPort(args.length == 0 ? 8392 : Integer.parseInt(args[0]));
        server.getConnector().setProperty("address", "127.0.0.1");
        server.addWebapp("/library", Path.of("library.war").toAbsolutePath().toString());
        server.start();
        server.getServer().await();
    }
}
```

访问 `http://127.0.0.1:8392/library/book?id=1`。URL 由服务器地址、部署上下文 /library、Servlet 映射 /book 和查询参数组成。若要换端口，在运行命令的 RunWar 后面多传一个可用的端口号。Ctrl+C 停止实验。修改源码后重新打包并重启。

## 容器处理并发与转发

**[src/study/BookServlet.java](src/study/BookServlet.java)**

```java
package study;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;

@WebServlet("/book")
public class BookServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException, ServletException {
        String id = req.getParameter("id");
        if (id == null || !id.matches("[1-9][0-9]{0,5}")) {
            resp.sendError(400);
            return;
        }
        if (!id.equals("1") && !id.equals("2")) {
            resp.sendError(404);
            return;
        }
        req.setAttribute("bookId", Integer.parseInt(id));
        req.setAttribute("stock", id.equals("1") ? 2 : 0);
        req.getRequestDispatcher("/WEB-INF/pages/book.jsp").forward(req, resp);
    }
}
```

容器负责创建和调用 Servlet，并把 GET 交给 doGet。同一实例可能服务并发请求，避免把当前访问者的书号放在实例字段。getParameter 读字符串，校验后 setAttribute 存入本次请求。forward 在服务器内转发，浏览器不会为此再请求一次 JSP，地址栏仍是原路径。换成重定向会产生新请求，旧请求属性不会跟过去。

## 在原始响应中找到结果

<a id="learn-b0204"></a><a id="learn-b0205"></a>

<details>
<summary>先修回顾与原始资料 · 后端渲染 / JSP</summary>

**后端渲染（服务端渲染，SSR）**　服务端把数据和模板组合成 HTML 再交给浏览器。动态页面往往在请求到达时生成，浏览器解析 HTML 后就能显示其中的文字。

[web.dev](https://web.dev/articles/rendering-on-the-web)

**JSP（JavaServer Pages，现称 Jakarta Pages）**　用模板文字、表达式和标签组合动态页面。容器把 JSP 转换成 Servlet 并编译，后续请求可以复用编译结果。

[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/JSPIntro4.html)　·　[jakarta.ee](https://jakarta.ee/specifications/pages/4.0/)

</details>

**[web/WEB-INF/pages/book.jsp](web/WEB-INF/pages/book.jsp)**

```jsp
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html><html lang="zh-CN">
<meta charset="utf-8"><title>查询结果</title>
<h1>书号 ${requestScope.bookId}</h1>
<p>可借 ${requestScope.stock} 本</p>
<a href="book?id=2">查看第二本</a>
</html>
```

JSP 由容器翻译与编译成可执行的服务端代码。表达式从 requestScope 读取已验证的整数，浏览器收到的是 HTML，关闭 JavaScript 也能读到「可借 2 本」。JSP 表达式语言不自动保证任意上下文的安全转义。若添加可变标题，应按输出场景编码，不要直接输出未处理的用户输入。

分别试 id=2、id=9、id=x。预期 200 且可借 0 本、404、400。直接访问 `/library/WEB-INF/pages/book.jsp` 应被容器拒绝。这有助于分清入口与内部视图。若首次访问为 500，先读本机日志，确认 JSP 编译器、Java 版本和视图路径。

## 自己改

把入口换成 `/books/details`，页面上切换书号的链接仍要能工作。请求处理时怎么生成与任意上下文兼容的链接？

<details>
<summary>验收办法</summary>

改 WebServlet 注解。链接由当前上下文路径和 /books/details?id=2 组成，JSP 可从 `pageContext.request.contextPath` 读取上下文路径。重新构建，分别在 /library 和修改后另一个上下文下从 1 点到 2。不要把 /library 固定在视图中，也不要把 WEB-INF 设成公开入口。

</details>

[Servlet 6.1](https://jakarta.ee/specifications/servlet/6.1/) · [Jakarta Pages](https://jakarta.ee/specifications/pages/) · [Tomcat 部署](https://tomcat.apache.org/tomcat-11.0-doc/appdev/deployment.html) · [Tomcat 嵌入式 API](https://tomcat.apache.org/tomcat-11.0-doc/api/org/apache/catalina/startup/Tomcat.html)

---

[← 上一章](../01-java/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-02)　·　[下一章 →](../03-spring/README.md)
