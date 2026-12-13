# Java Web 与 Spring · 自测

[回到专题首页](../README.md)　·　[按词找练习](index.md)

先回答，再展开核对。能解释原理后，回到对应小节，改动一个输入或条件，预测并检查结果。

[改错挑战 · 借阅服务先查到有书，更新却没有命中](challenge/README.md)

<a id="quiz-01"></a>

## [01　Java 与 JUnit 先把借阅规则写成可执行的约定](01-java/README.md)

**1**　本机编译成功的类为什么可能在旧服务器加载失败？

<details>
<summary>展开核对</summary>

**[Java](01-java/README.md#learn-b0201)**　Java 是静态类型编程语言，也有配套的开发和运行平台。常规构建中，编译器将源文件编译为字节码，兼容的 Java 虚拟机负责执行。

对包含主方法且未声明包名的 `BookApp.java` 执行 `javac BookApp.java`，再在相同目录执行 `java BookApp` 运行。

跨平台仍有版本前提。面向较新 JDK 编译的类可能超出旧运行时支持的版本，可用 `--release` 指定受支持的目标平台。

[用具体任务验证](01-java/README.md#try-b0201)

</details>

**2**　只允许增加两个测试库存值时，为什么零和一比五和十更有价值？

<details>
<summary>展开核对</summary>

**[JUnit（Java）](01-java/README.md#learn-b0803)**　JUnit Jupiter 用注解声明测试方法，配合断言比较实际与期望。参数化测试能让同一项规则在多组输入下分别执行并报告结果。

若规则规定库存大于零才允许借阅，可以对 `@ParameterizedTest` 配置 `@CsvSource({"0,false","1,true","2,true"})`，逐行验证。

参数应覆盖规则发生变化的位置。只选 2、5、10 这类正常值，无法发现把条件误写成大于等于零的问题。

[用具体任务验证](01-java/README.md#try-b0803)

</details>

<a id="quiz-02"></a>

## [02　Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](02-servlet/README.md)

**3**　旧项目的 Servlet 源码能编译，为什么换容器后还要检查包名？

<details>
<summary>展开核对</summary>

**[J2EE（Java 2 Platform, Enterprise Edition）](02-servlet/README.md#learn-b0202)**　J2EE 是 Java 企业平台的历史名称，后续演变为 Java EE 和 Jakarta EE。平台规定 Web 组件等标准，由兼容的服务器或容器实现。

维护旧借阅系统时，看到 `javax.servlet` 说明需要核对目标容器。迁入采用 Jakarta Servlet 的 Tomcat 10 时需考虑 `jakarta.servlet` 包名变化。

历史教程适合理解组件职责。应用依赖、导入路径与容器版本必须配套，简单替换服务器可能导致类加载失败。

[用具体任务验证](02-servlet/README.md#try-b0202)

</details>

**4**　把当前读者编号存在 Servlet 的可变实例字段里会产生什么风险？

<details>
<summary>展开核对</summary>

**[Servlet 与 Web 容器（Servlet Container）](02-servlet/README.md#learn-b0203)**　Servlet 是处理请求、构造响应的服务器端 Java 组件。Web 容器管理组件生命周期，将匹配 URL 的请求交给相应组件处理。

两个读者同时查书时，容器可以并发调用同一个 Servlet 实例。把当前读者编号放进方法局部变量，可避免两个请求覆盖同一个字段。

Servlet 实例字段可能由多个请求共享。与某次请求绑定的数据应保存在该请求或局部变量中。

[用具体任务验证](02-servlet/README.md#try-b0203)

</details>

**5**　部署时报缺少某个数据库驱动，除检查服务器环境，还应到 WAR 的哪个位置查找？

<details>
<summary>展开核对</summary>

**[WAR 包（Web Application Archive，.war）](02-servlet/README.md#learn-b0206)**　WAR 按约定目录结构打包 Java Web 模块。常见内容有页面、静态资源、`WEB-INF/classes` 下的应用类和 `WEB-INF/lib` 下的依赖。

解开 `library.war` 后可以查找负责书目查询的类文件，并检查它依赖的库是否已随包发布或由运行环境提供。

WAR 描述应用交付结构。它通常交给兼容容器部署，能否直接运行还取决于是否额外配置了可执行入口和嵌入式运行环境。

[用具体任务验证](02-servlet/README.md#try-b0206)

</details>

**6**　响应中有完整书名，能否证明每次访问都实时查询了库存？

<details>
<summary>展开核对</summary>

**[后端渲染（服务端渲染，SSR）](02-servlet/README.md#learn-b0204)**　服务端把数据和模板组合成 HTML 再交给浏览器。动态页面往往在请求到达时生成，浏览器解析 HTML 后就能显示其中的文字。

访问详情页后查看网络面板中主文档的响应。若服务端已把书名填入标题，即使尚未运行前端脚本也能在那里找到书名。

现成的 HTML 也可能来自构建阶段或缓存。仅凭响应中有书名，无法判定本次请求是否执行了数据库查询。

[用具体任务验证](02-servlet/README.md#try-b0204)

</details>

**7**　为什么第二次打开书页时能看到不同书名，却通常无须重新编译模板？

<details>
<summary>展开核对</summary>

**[JSP（JavaServer Pages，现称 Jakarta Pages）](02-servlet/README.md#learn-b0205)**　用模板文字、表达式和标签组合动态页面。容器把 JSP 转换成 Servlet 并编译，后续请求可以复用编译结果。

控制器把 `book` 放到请求作用域，模板用 `${book.title}` 读取属性。查看 HTML 响应时将看到对应书名。

模板负责组织展示。数据库查询留在服务或数据访问层，更便于复用与测试。普通表达式输出仍应按上下文处理转义。

[用具体任务验证](02-servlet/README.md#try-b0205)

</details>

<a id="quiz-03"></a>

## [03　不启动 Web 服务，先弄清 Spring 容器究竟做了什么](03-spring/README.md)

**8**　排查控制器如何获得借阅服务时，应先看 Spring 的哪类能力？

<details>
<summary>展开核对</summary>

**[Spring Framework](03-spring/README.md#learn-b0301)**　Java 应用框架，围绕对象装配提供事务、数据访问、Web 开发等模块。应用可以选择所需模块，将核心业务写在普通 Java 对象中。

借阅服务只依赖库存接口。Spring 负责把实际仓库传给服务，Web 模块负责把外部请求转成对服务的方法调用。

Spring 生态包含多个项目。分析代码时可分开查找负责对象管理的核心框架、负责 HTTP 的 MVC 模块和提供自动配置的 Boot。

[用具体任务验证](03-spring/README.md#try-b0301)

</details>

**9**　仓库实现从数据库换成内存版本时，哪一方应负责选择新实现？

<details>
<summary>展开核对</summary>

**[控制反转（IoC，Inversion of Control）](03-spring/README.md#learn-b0302)**　把对象创建、依赖选择或调用时机等控制权交给外部机制。以 Spring 为例，容器根据配置创建对象并装配它们之间的关系。

原先借阅服务在内部创建数据库仓库。改造后它只声明需要一个仓库，启动时由容器决定实际使用哪个实现。

IoC 描述控制权的归属。依赖注入是实现它的一种方法，手工传入依赖也可以让业务对象摆脱对具体实现的选择。

[用具体任务验证](03-spring/README.md#try-b0302)

</details>

**10**　两个仓库都实现同一个接口时，如何消除自动装配歧义？

<details>
<summary>展开核对</summary>

**[依赖注入（DI，Dependency Injection）](03-spring/README.md#learn-b0303)**　对象通过构造器、工厂方法参数或属性接收协作者。构造器注入可直接表达必需依赖，便于在不同环境里单独创建和测试对象。

`new LoanService(fakeRepo)` 给服务传入内存仓库，测试可以预先设定库存并验证处理结果。

若两个 Bean 同时实现所需接口，按类型装配可能出现歧义。可用限定符指定候选项，或为常用实现设定首选地位。

[用具体任务验证](03-spring/README.md#try-b0303)

</details>

**11**　默认单例能否保证整台机器上的所有应用只创建一个实例？

<details>
<summary>展开核对</summary>

**[Spring 容器（IoC Container）](03-spring/README.md#learn-b0304)**　`ApplicationContext` 读取配置，创建并管理称为 Bean 的对象。对象作用域决定实例如何复用，默认单例按容器内的 Bean 定义计算。

两个控制器在同一上下文注入同一个默认作用域的借阅服务，通常拿到相同对象。另一个独立上下文可以创建自己的实例。

共享实例并不会自动获得线程安全。把当前用户等可变请求数据存入单例字段，会让并发请求相互干扰。

[用具体任务验证](03-spring/README.md#try-b0304)

</details>

**12**　切点匹配了 `check()`，为何从同一个对象内部调用却看不到计时？

<details>
<summary>展开核对</summary>

**[面向切面编程（AOP，Aspect-Oriented Programming）](03-spring/README.md#learn-b0305)**　把计时、日志和事务等跨多个方法的共同行为提取为切面。Spring AOP 常用代理拦截符合条件的方法调用，在目标方法前后执行附加逻辑。

控制器经代理调用 `borrow()` 时会计时。该对象内部执行 `this.check()`，内部这次调用绕过代理，针对 `check()` 的计时可能没有记录。

排查切面失效时要看调用路径。若内部方法需要独立拦截，可以把它移到另一个经注入的 Bean 中。

[用具体任务验证](03-spring/README.md#try-b0305)

</details>

<a id="quiz-04"></a>

## [04　用 Spring MVC 和 Spring Boot 暴露可测试的借阅接口](04-mvc/README.md)

**13**　为什么引入内嵌数据库后，应用仍可能使用自定义的数据源？

<details>
<summary>展开核对</summary>

**[Spring Boot](04-mvc/README.md#learn-b0307)**　在 Spring 基础上用依赖组合与条件式自动配置简化应用启动。类路径上的库、配置属性以及已有 Bean 共同决定某个默认配置是否生效。

存在合适的嵌入式数据库依赖且满足其他条件时，Boot 可配置数据源。显式提供 `DataSource` Bean 后，默认创建逻辑会退让。

发现配置未生效时，先看条件评估报告和用户定义的 Bean。添加依赖并不保证所有相关功能都会启用。

[用具体任务验证](04-mvc/README.md#try-b0307)

</details>

**14**　为什么同一个服务类只改了包名，应用启动时就可能找不到它？

<details>
<summary>展开核对</summary>

**[约定优于配置（Convention over Configuration）](04-mvc/README.md#learn-b0308)**　框架把常见的项目组织方式设为默认行为，开发者只需明确声明例外。理解扫描起点，比记住所有配置项更有助于定位组件缺失。

启动类位于 `org.example.library` 时，默认组件扫描可覆盖其子包 `org.example.library.loans`。同级的 `org.example.catalog` 通常不在范围内。

添加 `@Service` 后仍找不到 Bean，应检查包结构及扫描范围。可上移启动类或显式指定需要扫描的包。

[用具体任务验证](04-mvc/README.md#try-b0308)

</details>

**15**　同样返回字符串，为什么有的接口直接输出文字，有的却去查找页面模板？

<details>
<summary>展开核对</summary>

**[Spring MVC](04-mvc/README.md#learn-b0306)**　基于 Servlet 的 Web 框架。`DispatcherServlet` 接收请求，通过映射和适配器调用控制器，再根据返回值处理视图或写入响应体。

`GET /books/42` 命中返回图书对象的方法。在 `@RestController` 和 JSON 转换器配合下，客户端收到序列化后的图书数据。

普通 `@Controller` 返回字符串时，字符串通常表示视图名。若希望直接输出文本，需要明确采用响应体语义。

[用具体任务验证](04-mvc/README.md#try-b0306)

</details>

<a id="quiz-05"></a>

## [05　Hibernate 和 MyBatis 访问同一张表，为什么读到两个库存](05-data/README.md)

**16**　页面只调用一次列表方法，为什么数据库日志却可能出现四条 SELECT？

<details>
<summary>展开核对</summary>

**[对象关系映射（ORM，Object-Relational Mapping）](05-data/README.md#learn-b0701)**　ORM 建立对象属性与表字段之间的对应关系，把关联和常见读写转换为 SQL。具体工具可能自动跟踪实体变化，也可能要求显式保存。

借阅记录通过 `book_id` 关联图书。访问三条记录各自的书名时，若按需逐条加载，可能产生一次列表查询和三次关联查询。

遇到 N+1 查询应检查实际 SQL 和加载方式。批量预取或连接查询可减少往返，但大规模关联也可能使返回行数膨胀。

[用具体任务验证](05-data/README.md#try-b0701)

</details>

**17**　为什么日志里已经出现 UPDATE，最后重新查询却仍看到旧库存？

<details>
<summary>展开核对</summary>

**[Hibernate（Java）](05-data/README.md#learn-b0702)**　Hibernate ORM 在持久化上下文中跟踪受管实体。脏检查识别对象的字段变化，在刷新阶段将待处理的修改同步到数据库。

在普通事务中加载受管的 `Book`，调用 `book.setStock(0)`。采用默认刷新策略时，Hibernate 可在提交前生成更新语句。

刷新也可能发生在查询之前。SQL 已发出并不等于事务已经提交，后续回滚仍可撤销事务中的写入。脱管对象也不会自动被持续跟踪。

[用具体任务验证](05-data/README.md#try-b0702)

</details>

**18**　修改返回对象后一直没有 UPDATE，应检查哪种映射操作是否被调用？

<details>
<summary>展开核对</summary>

**[MyBatis（Java）](05-data/README.md#learn-b0703)**　以 SQL 映射为中心，开发者编写语句，由框架绑定参数并将结果映射到对象。可用 `resultMap` 处理列名、属性名和关联结构的差异。

在映射语句中写 `WHERE id = #{id}` 传入图书编号，再把查询结果中的 `book_title` 映射给对象的 `title` 属性。

`#{id}` 通过预处理语句绑定参数，`${id}` 执行文本替换。普通输入值应使用绑定参数。修改查询返回的对象后仍需明确执行更新语句。

[用具体任务验证](05-data/README.md#try-b0703)

</details>
