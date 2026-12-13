# WAR 包里面要放什么，为什么有时能编译却整个站都是 404

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/02-servlet/README.md)　·　[独立练习](../practice/02-servlet/README.md#try-b0206)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[打开终端、进入目录、读命令、停止服务](basics/terminal.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Servlet 与 Web 容器](servlet.md)

你在 src 目录写了一份 BookServlet.java。Tomcat 运行时需要的是已编译的类、依赖和网页资源，而且要能在约定的位置找到它们。WAR 是 Java Web 应用常用的归档格式，可以当作一组有特定目录布局的文件。先学会打开检查，再看怎么启动。

## 对照编译前后的树

在 `practice/02-servlet` 的新副本中设置 JDK 与 Tomcat，按实作执行两条 javac，暂时停在打包之前。第一条的 `-cp` 告诉编译器去 Tomcat 的 lib 目录找 Servlet 相关类，`-d web/WEB-INF/classes` 把结果写入 Web 应用专用类目录。第二条把启动程序放入外面的 classes。现在应该能对应到下面这些位置。

```text
src/study/BookServlet.java                    修改这里
web/
  WEB-INF/
    classes/study/BookServlet.class          应用运行时使用的字节码
    pages/book.jsp                           内部页面模板
classes/RunWar.class                         在归档外启动 Tomcat 的程序
```

src 和最外层 classes 不需要一起塞入这个应用包。这里由容器提供 Servlet API。若另有应用自己的第三方库，常见位置是 WEB-INF/lib。现代 Servlet 还可以通过注解声明映射，本例用 @WebServlet，因此没有要求你手写 web.xml。

## 亲手比较两个名字相近的归档

在项目根目录执行。下面两份都只是本机练习文件，先只查看，不部署第二份。

```sh
jar --create --file library.war -C web .
jar --list --file library.war
jar --create --file nested.war web
jar --list --file nested.war
```

`--create` 创建，`--file` 后面是目标文件名。第一份的 `-C web .` 表示进入 web 目录，以其中的全部内容作为起点。第二份直接将 web 目录本身纳入。查看两份中同一个类的路径。

| 第一份 | 第二份 |
| --- | --- |
| WEB-INF/classes/study/BookServlet.class | web/WEB-INF/classes/study/BookServlet.class |

容器按入口约定寻找 WEB-INF，不会猜测多包的那层目录。即使压缩文件完好、类也确实存在，根层级不对仍可能导致组件未注册。把后缀改成 .war 不能调整内部布局。

## 谁来打开 WAR

运行配套的 java 命令，注意类路径各项在 PowerShell 下用分号分隔，在 Bash 常见的 Linux 环境用冒号。引号把整个类路径作为一个参数传入。`RunWar` 是我们自己写的启动类。打开 RunWar.java。

- `new Tomcat()` 创建一个嵌入本次程序的容器对象。它的类来自下载的发行包。
- `server.setBaseDir(…)` 指定练习运行数据存放位置，`setPort` 缺省时选用 8392。
- `server.addWebapp("/library", …)` 将刚才的 library.war 映射到 /library。这个路径由这行代码确定，包文件名相同也可以换一个路径。
- start 后开始处理请求，await 等待结束。浏览器通过容器访问，不能用文件管理器直接双击 JSP 获得执行后的 HTML。

排查时从外往内。连不上先核对终端、监听地址和端口。容器有响应却 404，先确认 /library 和 /book 各自对应的代码，再列出 WAR 核对类。只有第一次打开页面报 500，则查 JSP 编译与转发日志。修改 src 后要重新编译，再打包，再启动新版本。

<details>
<summary>独立练习　希望网址是 /campus/book?id=1，必须把包也改叫 campus.war 吗？</summary>

在本例不用。把 RunWar 的 addWebapp 第一个参数改成 "/campus"，第二个参数继续指向 library.war。重新编译 RunWar 并重启。访问新地址应为 200。因为改的是外部启动类，若应用内容未变，已有的 library.war 可复用。自动扫描目录的部署方式可能有另一套命名规则，不能把这个结论套到所有部署方式。

</details>

[JDK 17 的 jar 命令](https://docs.oracle.com/en/java/javase/17/docs/specs/man/jar.html)　·　[Tomcat 11 的应用布局](https://tomcat.apache.org/tomcat-11.0-doc/appdev/deployment.html)

## 换个情况，自己判断

归档内有正确的页面和 Servlet，容器实际将它挂在 /school，类映射 /book。应首先验证哪条请求路径？

- **A**　/school/book
- **B**　/school/WEB-INF/classes/book
- **C**　/book

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 A。** 先按应用上下文 /school 找到部署单元，再在里面匹配 /book。

**如果你选了 B**　WEB-INF/classes 用于放置程序类。外部请求走应用公开的映射。

**如果你选了 C**　它缺少这次部署的上下文路径，通常会落到根应用。

</details>

---

**继续动手**　[Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](../practice/02-servlet/README.md)　·　[独立完成一道变式](../practice/02-servlet/README.md#try-b0206)

**原始资料**　[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/WebApp3.html)　·　[jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1)

[← Servlet 与 Web 容器](servlet.md)　·　[专题目录](README.md)　·　[后端渲染 →](server-rendering.md)
