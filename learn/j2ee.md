# J2EE、Java EE、Jakarta EE 与 Tomcat 的名字分别说明什么

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/02-servlet/README.md)　·　[独立练习](../practice/02-servlet/README.md#try-b0202)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)

**需要时回看**　[Java](java.md)

在一本旧书里找到一段可以显示书号的代码，第一行导入 `javax.servlet.http.HttpServlet`。下载 Tomcat 11，打开配套程序，发现它却导入 `jakarta.servlet.http.HttpServlet`。两个类名都叫 HttpServlet，为什么不能直接互换？从一次普通的 Java 方法调用开始看。

## 为什么会出现企业版平台

之前运行 Rules，程序从 main 开始，自己调用借阅方法并打印结果。要做一个让许多浏览器同时访问的网站，还得监听端口、解析请求、把不同地址交给对应代码、管理对象的创建和销毁。不同团队若各做一套，写好的应用很难在另一种服务器中运行。

Java 企业平台给一系列常见能力定义了公共约定，称为**规范**。其中一项 Servlet 规范描述服务器和 Java Web 组件如何协作。**实现**是具体满足约定的程序。例如 Tomcat 实现了 Servlet、Pages 等 Web 相关规范。用它运行了一个 Servlet 能证明这一部分可以工作，不足以证明它具备完整企业平台的每一种能力。

| 你手里的东西 | 它解决的问题 | 本章怎样找到它 |
| --- | --- | --- |
| Java SE 与 JDK | 编译与运行普通 Java 程序，提供基础类库和开发工具 | java、javac、jar |
| J2EE、Java EE、Jakarta EE | 企业 Java 平台在不同阶段的名字，指定一组能力和版本 | 旧教材标题、项目配置、规范网页 |
| Servlet API | 请求、响应和处理方法该长什么样 | HttpServlet、HttpServletRequest |
| Web 容器 | 真正接收请求，按照约定调用应用 | Tomcat |
| 你写的应用 | 检查书号、选择库存和页面 | BookServlet.java、book.jsp |

## 看源码识别所处的年代

J2EE 是较早的企业版名称，之后称 Java EE，再演进到 Jakarta EE。容易踩坑的一点是 **Jakarta EE 8 仍沿用很多 javax 名字**。从 Jakarta EE 9 起，相关企业 API 迁到 jakarta 名字空间。对 Servlet 来说，Tomcat 9 的项目和 Tomcat 10 起的项目通常要特别留心这个边界。不能因此把程序中所有 javax 都机械替换，Java SE 中也有仍使用 javax 的包。

在 `practice/02-servlet` 中打开 src/study/BookServlet.java。`import jakarta.servlet.http.*;` 表示允许本文件使用这个包中可访问类型的短名字。星号不会替你下载库，也不递归导入下面所有子包。`import java.io.IOException;` 同时存在，因为读写出错的类型来自 Java 自身。

## 用一份真实的 JAR 核对

按实作准备 JDK 17 和 Tomcat 11，令 CATALINA_HOME 指向解压后的 Tomcat 顶层目录。无需启动系统服务。先执行与终端对应的一条。

```powershell
jar --list --file "$env:CATALINA_HOME/lib/servlet-api.jar" | Select-String 'http/HttpServlet.class'
```

```bash
jar --list --file "$CATALINA_HOME/lib/servlet-api.jar" | grep 'http/HttpServlet.class'
```

竖线把前面输出的一系列文件名交给后面的筛选命令。能看见 `jakarta/servlet/http/HttpServlet.class`。包名中的点在归档里变成目录分隔符。编译时 Java 要能找到完全匹配的类型，运行时容器也要认识你的应用实现的接口。

<details>
<summary>遇到 package javax.servlet.http does not exist，第一步应该改什么？</summary>

先列出源文件实际导入的名字、编译类路径中的 API 版本和目标容器版本。如果目标为本章 Tomcat 11，就按迁移指南调整 Servlet 相关引用和依赖，重新构建并测试。单独再塞一个旧 API 的 JAR 也许让编译通过，却不能让旧类型自动成为新容器期望的类型。若是维护历史项目，要依据其目标平台制定迁移步骤，不要在日常练习机上直接部署过时的网络服务。

</details>

[Jakarta EE 9 平台规范](https://jakarta.ee/specifications/platform/9/)　·　[Tomcat 各版本实现的规范](https://tomcat.apache.org/whichversion.html)　·　[本课使用的 Servlet 6.1](https://jakarta.ee/specifications/servlet/6.1/)

## 换个情况，自己判断

旧项目导入 javax.servlet.http.HttpServlet，新项目只带 Jakarta Servlet 6 的接口包。为什么直接复制会找不到这个类？

- **A**　应用里缺少同名的 Servlet 网页文件
- **B**　HttpServlet 的类名首字母不该大写
- **C**　包名从 javax.servlet 改成了 jakarta.servlet

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 新规范的包名使用 jakarta.servlet。Java 通过包含包名的全名区分类，需要配套迁移相应的引用与依赖。

**如果你选了 A**　编译时解析导入依靠可用的 Java 类型，HTML 文件不能提供这个类。

**如果你选了 B**　HttpServlet 这一类名的大小写正确。这里变化的是前面的包名。

</details>

---

**继续动手**　[Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](../practice/02-servlet/README.md)　·　[独立完成一道变式](../practice/02-servlet/README.md#try-b0202)

**原始资料**　[docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/Overview2.html)　·　[tomcat.apache.org](https://tomcat.apache.org/migration-10.html)

[← JUnit](junit.md)　·　[专题目录](README.md)　·　[Servlet 与 Web 容器 →](servlet.md)
