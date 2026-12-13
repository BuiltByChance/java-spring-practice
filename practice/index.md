# Java Web 与 Spring · 技术与任务对照

[回到专题首页](../README.md)　·　[闭卷自测](quiz.md)

按技术名搜索，点左栏进入对应操作。右栏直达规范、官方手册、维护方文档或原始论文。

[改错挑战 · 借阅服务先查到有书，更新却没有命中](challenge/README.md)

## [01　Java 与 JUnit 先把借阅规则写成可执行的约定](01-java/README.md)

| 技术或概念 | 动手验证 | 资料 |
| --- | --- | --- |
| [Java](01-java/README.md#learn-b0201) | [做题](01-java/README.md#try-b0201) | [docs.oracle.com · 1](https://docs.oracle.com/javase/tutorial/getStarted/intro/definition.html)　·　[docs.oracle.com · 2](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html) |
| [JUnit（Java）](01-java/README.md#learn-b0803) | [做题](01-java/README.md#try-b0803) | [docs.junit.org](https://docs.junit.org/current/writing-tests/parameterized-classes-and-tests.html) |

## [02　Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](02-servlet/README.md)

| 技术或概念 | 动手验证 | 资料 |
| --- | --- | --- |
| [J2EE（Java 2 Platform, Enterprise Edition）](02-servlet/README.md#learn-b0202) | [做题](02-servlet/README.md#try-b0202) | [docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/Overview2.html)　·　[tomcat.apache.org](https://tomcat.apache.org/migration-10.html) |
| [Servlet 与 Web 容器（Servlet Container）](02-servlet/README.md#learn-b0203) | [做题](02-servlet/README.md#try-b0203) | [jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1) |
| [WAR 包（Web Application Archive，.war）](02-servlet/README.md#learn-b0206) | [做题](02-servlet/README.md#try-b0206) | [docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/WebApp3.html)　·　[jakarta.ee](https://jakarta.ee/specifications/servlet/6.1/jakarta-servlet-spec-6.1) |
| [后端渲染（服务端渲染，SSR）](02-servlet/README.md#learn-b0204) | [做题](02-servlet/README.md#try-b0204) | [web.dev](https://web.dev/articles/rendering-on-the-web) |
| [JSP（JavaServer Pages，现称 Jakarta Pages）](02-servlet/README.md#learn-b0205) | [做题](02-servlet/README.md#try-b0205) | [docs.oracle.com](https://docs.oracle.com/javaee/1.4/tutorial/doc/JSPIntro4.html)　·　[jakarta.ee](https://jakarta.ee/specifications/pages/4.0/) |

## [03　不启动 Web 服务，先弄清 Spring 容器究竟做了什么](03-spring/README.md)

| 技术或概念 | 动手验证 | 资料 |
| --- | --- | --- |
| [Spring Framework](03-spring/README.md#learn-b0301) | [做题](03-spring/README.md#try-b0301) | [Spring 文档](https://docs.spring.io/spring-framework/reference/overview.html) |
| [控制反转（IoC，Inversion of Control）](03-spring/README.md#learn-b0302) | [做题](03-spring/README.md#try-b0302) | [Spring 文档](https://docs.spring.io/spring-framework/reference/core/beans/introduction.html) |
| [依赖注入（DI，Dependency Injection）](03-spring/README.md#learn-b0303) | [做题](03-spring/README.md#try-b0303) | [Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/annotation-config/autowired-qualifiers.html) |
| [Spring 容器（IoC Container）](03-spring/README.md#learn-b0304) | [做题](03-spring/README.md#try-b0304) | [Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/core/beans/basics.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/core/beans/factory-scopes.html) |
| [面向切面编程（AOP，Aspect-Oriented Programming）](03-spring/README.md#learn-b0305) | [做题](03-spring/README.md#try-b0305) | [Spring 文档](https://docs.spring.io/spring-framework/reference/core/aop/proxying.html) |

## [04　用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](04-mvc/README.md)

| 技术或概念 | 动手验证 | 资料 |
| --- | --- | --- |
| [Spring Boot](04-mvc/README.md#learn-b0307) | [做题](04-mvc/README.md#try-b0307) | [Spring 文档](https://docs.spring.io/spring-boot/reference/using/auto-configuration.html) |
| [约定优于配置（Convention over Configuration）](04-mvc/README.md#learn-b0308) | [做题](04-mvc/README.md#try-b0308) | [Spring 文档](https://docs.spring.io/spring-boot/reference/using/structuring-your-code.html) |
| [Spring MVC](04-mvc/README.md#learn-b0306) | [做题](04-mvc/README.md#try-b0306) | [Spring 文档 · 1](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-servlet.html)　·　[Spring 文档 · 2](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-methods/responsebody.html) |

## [05　Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](05-data/README.md)

| 技术或概念 | 动手验证 | 资料 |
| --- | --- | --- |
| [对象关系映射（ORM，Object-Relational Mapping）](05-data/README.md#learn-b0701) | [做题](05-data/README.md#try-b0701) | [docs.sqlalchemy.org](https://docs.sqlalchemy.org/en/20/orm/quickstart.html)　·　[docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/) |
| [Hibernate（Java）](05-data/README.md#learn-b0702) | [做题](05-data/README.md#try-b0702) | [docs.hibernate.org](https://docs.hibernate.org/orm/7.1/introduction/html_single/) |
| [MyBatis（Java）](05-data/README.md#learn-b0703) | [做题](05-data/README.md#try-b0703) | [mybatis.org](https://mybatis.org/mybatis-3/sqlmap-xml.html) |
