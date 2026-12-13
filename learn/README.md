# Java Web 与 Spring · 从头学

[专题首页](../README.md)　·　[从保存文件开始](basics/README.md)　·　[查语法](basics/symbols.md)　·　[逐步看](walk.md)　·　[按词找练习](../practice/index.md)　·　[闭卷自测](../practice/quiz.md)

先在一个 Java 文件里算出能否借书。再把请求、对象创建、数据库和事务分别交给合适的组件。

## 先完成一件小事　让 Java 判断能借几本

[打开终端、进入目录、读命令、停止服务](basics/terminal.md) → [Java 从文件、类、方法到对象](basics/java.md) → [Java](java.md) → [JUnit](junit.md)

用有效、越界和刚好到上限的数字，分别测试返回结果和异常。

## 逐篇学习

第一次读代码，先按 [基础课目录](basics/README.md) 选择要补的写法。每篇开头给出本篇会用到的基础。遇到长程序先跟一组明确输入，看执行到哪一行时结果发生变化。每篇结尾有一道情境题，先选答案，再展开三种说法的理由，最后独立修改配套程序。

| 顺序 | 这篇解决什么问题 | 动手 |
| ---: | --- | --- |
| 01 | [Java 给借书写一条规则，弄懂参数、返回值和异常究竟走向哪里](java.md) | [实作 01](../practice/01-java/README.md#learn-b0201) · [自己试](../practice/01-java/README.md#try-b0201) |
| 02 | [JUnit 把“库存 2，借 2，应该余 0”变成能自动运行的例子](junit.md) | [实作 01](../practice/01-java/README.md#learn-b0803) · [自己试](../practice/01-java/README.md#try-b0803) |
| 03 | [J2EE、Java EE、Jakarta EE 与 Tomcat 的名字分别说明什么](j2ee.md) | [实作 02](../practice/02-servlet/README.md#learn-b0202) · [自己试](../practice/02-servlet/README.md#try-b0202) |
| 04 | [Servlet 的 doGet 没人调用，浏览器为什么却拿到了书号](servlet.md) | [实作 02](../practice/02-servlet/README.md#learn-b0203) · [自己试](../practice/02-servlet/README.md#try-b0203) |
| 05 | [WAR 包里面要放什么，为什么有时能编译却整个站都是 404](war.md) | [实作 02](../practice/02-servlet/README.md#learn-b0206) · [自己试](../practice/02-servlet/README.md#try-b0206) |
| 06 | [后端渲染怎样确认“可借 2 本”在网页到达之前就已写好](server-rendering.md) | [实作 02](../practice/02-servlet/README.md#learn-b0204) · [自己试](../practice/02-servlet/README.md#try-b0204) |
| 07 | [JSP 怎样把请求属性填入 HTML，浏览器为什么看不到美元符号](jsp.md) | [实作 02](../practice/02-servlet/README.md#learn-b0205) · [自己试](../practice/02-servlet/README.md#try-b0205) |
| 08 | [依赖注入怎样让查书程序不用改一行就能换库存来源](dependency-injection.md) | [实作 03](../practice/03-spring/README.md#learn-b0303) · [自己试](../practice/03-spring/README.md#try-b0303) |
| 09 | [控制反转到底把哪一步交给了谁](inversion-of-control.md) | [实作 03](../practice/03-spring/README.md#learn-b0302) · [自己试](../practice/03-spring/README.md#try-b0302) |
| 10 | [Spring Framework 从第一次 getBean 开始，看懂配置和对象怎样连起来](spring-framework.md) | [实作 03](../practice/03-spring/README.md#learn-b0301) · [自己试](../practice/03-spring/README.md#try-b0301) |
| 11 | [Spring 容器怎样挑选对象，同一个类为什么能有两份 Bean](spring-container.md) | [实作 03](../practice/03-spring/README.md#learn-b0304) · [自己试](../practice/03-spring/README.md#try-b0304) |
| 12 | [Spring AOP 为什么执行了三次 left，计数器却只增加两次](spring-aop.md) | [实作 03](../practice/03-spring/README.md#learn-b0305) · [自己试](../practice/03-spring/README.md#try-b0305) |
| 13 | [Spring Boot 为什么只写一个 main 就能启动网站](spring-boot.md) | [实作 04](../practice/04-mvc/README.md#learn-b0307) · [自己试](../practice/04-mvc/README.md#try-b0307) |
| 14 | [约定优于配置，为什么只改一个 package 就找不到页面](convention.md) | [实作 04](../practice/04-mvc/README.md#learn-b0308) · [自己试](../practice/04-mvc/README.md#try-b0308) |
| 15 | [Spring MVC 追踪一本书，从 URL 的 1 到 JSON 里的 left](spring-mvc.md) | [实作 04](../practice/04-mvc/README.md#learn-b0306) · [自己试](../practice/04-mvc/README.md#try-b0306) |
| 16 | [ORM 到底把一行数据库记录变成了什么](orm.md) | [实作 05](../practice/05-data/README.md#learn-b0701) · [自己试](../practice/05-data/README.md#try-b0701) |
| 17 | [Hibernate 为什么 find 第二次仍读到旧库存，refresh 后才变成 1](hibernate.md) | [实作 05](../practice/05-data/README.md#learn-b0702) · [自己试](../practice/05-data/README.md#try-b0702) |
| 18 | [MyBatis 用一个没有方法体的接口执行 SQL，返回的 1 到底是什么](mybatis.md) | [实作 05](../practice/05-data/README.md#learn-b0703) · [自己试](../practice/05-data/README.md#try-b0703) |

---

[专题首页](../README.md)　·　[从保存文件开始](basics/README.md)　·　[查语法](basics/symbols.md)　·　[逐步看](walk.md)　·　[按词找练习](../practice/index.md)　·　[闭卷自测](../practice/quiz.md)
