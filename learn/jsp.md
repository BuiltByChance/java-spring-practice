# JSP 怎样把请求属性填入 HTML，浏览器为什么看不到美元符号

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/02-servlet/README.md)　·　[独立练习](../practice/02-servlet/README.md#try-b0205)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[标签、样式、DOM 和点击事件](basics/page.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Servlet 与 Web 容器](servlet.md)　·　[后端渲染](server-rendering.md)

书号和库存已经在 Java 中算好。用 Java 连续拼接标题、段落和链接，很难一眼看清页面。JSP（现在的 Jakarta Pages）允许在服务器端使用一份接近 HTML 的模板，把每次请求的不同数据放到指定位置。我们从浏览器看不见的那次内部转发开始。

## 数据怎样进入模板

打开 `practice/02-servlet/src/study/BookServlet.java`，看最后三行。它们位于参数检查之后。

```java
req.setAttribute("bookId", Integer.parseInt(id));
req.setAttribute("stock", id.equals("1") ? 2 : 0);
req.getRequestDispatcher("/WEB-INF/pages/book.jsp").forward(req, resp);
```

第一个参数是取用时要写的名字，第二个是准备保存的值。书号为 "1" 时，Integer.parseInt 将它转换为整数 1。接着把库存整数 2 保存到名为 stock 的位置。`getRequestDispatcher` 找到服务器中的目标页面，`forward(req, resp)` 将**这一份请求和响应**转给它继续处理。浏览器地址仍是 /library/book?id=1。

不要把两类输入混在一起。`req.getParameter("id")` 是从外部请求读来的一段文字，往往需要检查。`req.getAttribute("stock")` 读的是服务器刚才为该请求设置的属性。名字相同也不代表来源相同。

## 逐字符拆开 book.jsp

配套源文件在 web/WEB-INF/pages/book.jsp。保留原件，在个人副本里换成下面这一版。重新按实作打包、启动，打开 1 号书。

```jsp
<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html>
<html lang="zh-CN">
<meta charset="utf-8">
<title>查看库存</title>
<h1>书号 ${requestScope.bookId}</h1>
<p>可借 ${requestScope.stock} 本</p>
<p>现在有库存吗？${requestScope.stock > 0}</p>
<a href="${pageContext.request.contextPath}/book?id=2">查看第二本</a>
</html>
```

第一行以 `<%@` 开始、`%>` 结束，是给 JSP 容器的指令。pageEncoding 指定怎样读模板文件，contentType 指定返回的内容类型与字符集。中间的 HTML 负责页面结构。`${…}` 是表达式语言的标记，容器在服务端求出里面的值并写到对应位置。

| 表达式 | 请求 1 号书 | 请求 2 号书 |
| --- | --- | --- |
| `${requestScope.bookId}` | 1 | 2 |
| `${requestScope.stock}` | 2 | 0 |
| `${requestScope.stock > 0}` | true | false |
| `${pageContext.request.contextPath}` | /library | /library |

requestScope 指本次请求范围。点号右边的名字必须和 setAttribute 保存时一致。pageContext 能找到当前请求，contextPath 是这次应用部署所在的路径。这样链接就不会写死 /library。`<a href="…">` 是 HTML 链接，点击时浏览器才发另一个请求。

## JSP 在什么时候变成响应

Tomcat 的 JSP 引擎能把模板翻译成 Servlet 相关的 Java 代码并编译执行。首次访问或模板需要重新编译时可能多做这一步。每次处理仍然会读取这次请求的数据。浏览器收到的只有结果，例如 `<h1>书号 1</h1>`。查看原始响应找不到 requestScope，是因为表达式已经在服务器端处理了。

WEB-INF 下的页面不作为普通静态资源允许外部直接读取。直接访问 /library/WEB-INF/pages/book.jsp 在这个项目中得到 404。若绕过 Servlet 把 JSP 放到外面直接打开，也没有谁替它准备库存属性。不要把打印变量等同于自动进行所有 HTML 上下文的安全转义。本例仅插入经过检查的数字、布尔值与应用上下文。显示读者输入的任意文字时需要按输出位置编码。

<details>
<summary>故障排查　网页显示“可借  本”，连 0 都没有，应先查哪里？</summary>

在副本中把表达式 stock 改为 stocks，重新打包运行即可复现。空值在此处输出为空字符串，数字 0 应正常显示。依次核对属性名、有没有执行 setAttribute，以及是否使用了同一个请求。如果由 forward 改成重定向，浏览器重新发请求，之前的请求属性不会自动传过去。改回 stock 再测试 2 号书。

</details>

[Jakarta Pages 规范](https://jakarta.ee/specifications/pages/4.0/)　·　[Tomcat 的 JSP 引擎](https://tomcat.apache.org/tomcat-11.0-doc/jasper-howto.html)

## 换个情况，自己判断

Servlet 在 request 上放入 left，随后发重定向让浏览器重新请求另一个页面。为什么新页面读不到原来的请求属性？

- **A**　JSP 只能读取数据库字段，不能读请求属性
- **B**　重定向会把所有属性自动改成大写键名
- **C**　浏览器又发起一次请求，原请求的属性没有随之传递

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 若希望同一次请求内由 JSP 渲染，可在服务器内转发。跨请求的数据则要有明确的传递方式。

**如果你选了 A**　表达式可以取请求作用域里的值，关键是这个值是否就在当前请求里。

**如果你选了 B**　重定向给的是新地址，没有自动发生属性复制和改名。

</details>

---

**继续动手**　[Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](../practice/02-servlet/README.md)　·　[独立完成一道变式](../practice/02-servlet/README.md#try-b0205)

**原始资料**　[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/JSPIntro4.html)　·　[jakarta.ee](https://jakarta.ee/specifications/pages/4.0/)

[← 后端渲染](server-rendering.md)　·　[专题目录](README.md)　·　[依赖注入 →](dependency-injection.md)
