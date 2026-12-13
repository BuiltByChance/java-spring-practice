# Java Web 与 Spring实战笔记

先在一个 Java 文件里算出能否借书。再把请求、对象创建、数据库和事务分别交给合适的组件。

**第一次学**　[从保存文件、运行命令开始](learn/basics/README.md)　·　[看懂术语和符号](learn/basics/symbols.md)　·　[逐步看](learn/walk.md)　·　[第 1 篇　Java 给借书写一条规则，弄懂参数、返回值和异常究竟走向哪里](learn/java.md)　·　[全部 18 篇讲解](learn/README.md)

**短路线**　[让 Java 判断能借几本](learn/README.md)　用有效、越界和刚好到上限的数字，分别测试返回结果和异常。

同一笔图书借阅，先用 Java 证明规则，再用 Servlet 返回网页，用 Spring 装配对象、提供 HTTP 接口，最后验证两种数据库访问方式怎样共享事务。每章独立编译，前一章的输出不必拷进下一章。

**工具**　JDK 17、Maven 3.9，第二章另需 Tomcat 11 的解压目录。先检查 `mvn -version` 显示实际 JDK。网络只用于首次解析依赖。当前示例采用 jakarta 命名空间。历史平台名在第二章单独对照。

[下载源码与笔记 ZIP](https://github.com/BuiltByChance/java-spring-practice/archive/refs/heads/main.zip)　·　[首次运行指南](https://github.com/BuiltByChance/web-protocols-review/blob/main/GETTING_STARTED.md)　·　[按词查找](practice/index.md)　·　[闭卷自测](practice/quiz.md)　·　[离线阅读](https://github.com/BuiltByChance/java-spring-practice/raw/refs/heads/main/workshop.html)　·　[18 个专题总目录](https://github.com/BuiltByChance/web-protocols-review/blob/main/WORKSHOPS.md)

**5 章 · 18 个条目 · 18 道分项练习与对应解法 · 1 道改错挑战 · 1 项综合验收**

## 按技术从头看

先看讲解中的例子，做篇末情境题，对照三种说法的理由。再合上答案自己改一个条件，到配套实作对照源码。

**01　Java 与 JUnit 先把借阅规则写成可执行的约定**

[Java](learn/java.md)　·　[JUnit](learn/junit.md)

**02　Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR**

[J2EE](learn/j2ee.md)　·　[Servlet 与 Web 容器](learn/servlet.md)　·　[WAR 包](learn/war.md)　·　[后端渲染](learn/server-rendering.md)　·　[JSP](learn/jsp.md)

**03　不启动 Web 服务，先弄清 Spring 容器究竟做了什么**

[依赖注入](learn/dependency-injection.md)　·　[控制反转](learn/inversion-of-control.md)　·　[Spring Framework](learn/spring-framework.md)　·　[Spring 容器](learn/spring-container.md)　·　[面向切面编程](learn/spring-aop.md)

**04　用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口**

[Spring Boot](learn/spring-boot.md)　·　[约定优于配置](learn/convention.md)　·　[Spring MVC](learn/spring-mvc.md)

**05　Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存**

[对象关系映射](learn/orm.md)　·　[Hibernate](learn/hibernate.md)　·　[MyBatis](learn/mybatis.md)

## 第一次动手

从仓库下载 ZIP 并解压。准备 JDK 17 与 Maven 3.9，进入 [practice/01-java](practice/01-java/README.md)。

`mvn test`

**通过条件**　边界与异常的六个测试实例都通过。

## 改错挑战

**[借阅服务先查到有书，更新却没有命中](practice/challenge/README.md)**　用构造器注入可替换的库存仓库，区分参数错误、未找到、库存不足和条件写入冲突。

在 `practice/challenge` 中先运行检查，观察失败再改代码。初始版本故意保留问题。JDK 17。已验证初始实现触发失败，参考实现通过同一套 6 项检查。

## 把借阅业务从 Servlet 做到 Spring MVC 与持久层

各章以对应的章节文件夹为工作目录。先预测结果，再运行示例。完成章末的改写任务后，用下方综合练习检验自己能否脱离原代码。

| 章节 | 完成时能验证什么 | 验证范围 |
| --- | --- | --- |
| [01　Java 与 JUnit 先把借阅规则写成可执行的约定](practice/01-java/README.md) | 从源码编译、运行带包名的类，用参数化测试和异常断言给借阅数量划边界。 | 实测 |
| [02　Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](practice/02-servlet/README.md) | 找到一次请求的上下文路径、Servlet 映射和模板，并区分字节码、容器 API 与部署包。 | 实测 |
| [03　不启动 Web 服务，先弄清 Spring 容器究竟做了什么](practice/03-spring/README.md) | 会注册 Bean，沿构造器解释依赖来源，用精确计数检查哪些方法经过切面。 | 实测 |
| [04　用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](practice/04-mvc/README.md) | 能按一次 HTTP 请求定位控制器、构造注入、服务规则与响应序列化，并打包启动。 | 实测 |
| [05　Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](practice/05-data/README.md) | 能识别实体状态、SQL 影响行数与事务提交三类证据，避免把内存对象当作数据库最新状态。 | 实测 |

## 独立验收

实现一个能持久化的 `POST /api/books/1/borrow`。把第四章的内存库存换成第五章的一种数据访问方式，仍要保留输入校验。成功返回剩余量，书号未知、库存不足、并发冲突要能分别追查。

<details>
<summary>按层验收</summary>

纯规则测试能在没有 Spring 时执行。控制器测试证明 400、404、409 与成功返回体。事务测试应从新会话检查借阅与库存一起成功或一起回滚。若走 MyBatis，检查受影响行数。使用 Hibernate 时检查版本异常。最后从实际运行的 JAR 发起请求，记录端口、响应和库中结果。解释为什么一个 @Transactional 标注在同类内部调用时可能没有独立的代理边界。

</details>

## 怎样核对

每章开头注明实际验证的环境和边界。章内可展开概念回顾和原始资料。示例使用练习数据，真实系统还需根据版本、权限、容量与部署环境核对。

**离线复习**　解压后打开 `workshop.html`，点「入门 → 动手改代码」试运行简单的网页。可以在代码旁查语法、选择情境题答案并查看理由、在本机记录进度。首次装依赖和查阅外部资料可能需要网络。

## 接着练

[11　微服务、网关与反向代理](https://github.com/BuiltByChance/distributed-services-practice)　·　[12　关系型、文档型与分布式数据库](https://github.com/BuiltByChance/data-systems-review)

[跨专题总目录](https://github.com/BuiltByChance/web-protocols-review/blob/main/WORKSHOPS.md)　·　[双窗口综合项目](https://github.com/BuiltByChance/web-protocols-review/blob/main/practice/project/README.md)
