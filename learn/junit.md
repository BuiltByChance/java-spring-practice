# JUnit 把“库存 2，借 2，应该余 0”变成能自动运行的例子

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/01-java/README.md)　·　[独立练习](../practice/01-java/README.md#try-b0803)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

**需要时回看**　[Java](java.md)　·　[单元测试](https://github.com/BuiltByChance/backend-engineering-review/blob/main/learn/unit-testing.md)

你今天写的规则，明天换一个判断符号就可能失效。JUnit 可以反复运行一组 Java 例子，比较实际值和你事先写下的预期。这里用 JUnit Jupiter 的注解和断言。Maven 负责准备所需的库并启动测试。

## 加一条测试，先让它失败

进入 `practice/01-java` 的副本。运行 `mvn test`，确认原来的六个测试实例都通过。第一次执行需要联网下载依赖，完成后看控制台里的 Tests run、Failures 和 Errors。

在 `src/test/java/study` 中新建 `FirstTest.java`。放在这个目录下，和 RulesTest.java 并排。

```java
package study;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;

class FirstTest {
    @Test
    void canBorrowLastCopy() {
        Rules.Balance result = Rules.borrow(2, 2);
        assertEquals(1, result.left());
    }
}
```

在 pom.xml 所在目录执行 `mvn "-Dtest=FirstTest" test`。会看到失败，预期 1，实际 0。拿纸写一次算式，2 本借走 2 本应该余 0。这里是演示时故意写错预期。把 1 改成 0，重跑看见通过。真正遇到失败时要先核对规则，也有可能是实现错了。

- package 与被测代码都为 study。`import static` 让我们直接写断言的方法名，免去每次加 Assertions 前缀。
- `@Test` 是给测试引擎读的注解，标记下面的方法要作为一条测试运行。它不靠 main 方法启动。
- `Rules.Balance` 是在 Rules 里声明的类型。`Rules.borrow` 是调用静态方法。点号右侧分别是类型名和方法名。
- `assertEquals(期望, 实际)` 判断二者是否相等。次序会影响错误消息里的解释。这里把规则允许的结果直接写出来，避免用和实现完全一样的程序去算自己的标准答案。

## 为什么原项目只有三个方法却跑了六次

打开原有 RulesTest.java。先看这一段。

```java
@ParameterizedTest
@CsvSource({"2,1,1", "2,2,0", "3,3,0", "10,3,7"})
void keepsBalance(int stock, int count, int expected) {
    var result = Rules.borrow(stock, count);
    assertEquals(expected, result.left());
    assertEquals(stock, result.left() + result.borrowed());
}
```

`@ParameterizedTest` 让一个方法可按多组参数分别运行。CsvSource 里的四个字符串各表示一行，逗号分隔列，JUnit 按方法参数类型转换。第二行会传入整数 2、2、0。var 让编译器从右侧推断 result 为 Rules.Balance。第二条断言检查原库存等于剩余量加借出量。四次运行加上下面两个普通 @Test 就是六次。新建 FirstTest 后不筛选会有七次。

用 `mvn "-Dtest=RulesTest#keepsBalance" test` 只选这一个方法，会运行四组。引号将整个选项交给命令，避免终端把其中的特殊符号另作解释。

## 异常也可以是正确结果

```java
assertThrows(IllegalStateException.class, () -> Rules.borrow(0, 1));
```

这里要读成「执行第二个参数给的动作，确认它抛出第一种类型的异常」。`.class` 代表要比较的类型。`() ->` 是没有输入参数的 Lambda 表达式，先把尚未执行的动作传给 assertThrows，由断言方法负责执行和观察。若事先调用 borrow，异常会在断言有机会检查前就冒出去。

把 Rules.java 中 `stock < count` 临时改成 `stock <= count`，运行仅筛选 keepsBalance 的命令，应该有两组出错。它们是恰好借完的两种情况，异常出现在本该正常返回的位置。恢复后再运行。若只看全部成功的样例，很难分辨测试是否真正覆盖了边界。

<details>
<summary>自己补一条　最多借 3 本。选择哪组参数能单独暴露上限检查被删的错误？</summary>

选库存充足的 6 借 4，期待 IllegalArgumentException。若选 2 借 4，即使删掉上限也可能因为库存不足而抛另一种异常。原版 rejectsBadInput 已经有 6 借 4。自己再给它增加 `assertThrows(IllegalArgumentException.class, () -> Rules.borrow(2, -1));` 验证负数。新增断言若仍在同一个方法里，测试实例数不会增加。

</details>

[JUnit 写测试](https://docs.junit.org/current/writing-tests/test-classes-and-methods.html)　·　[断言](https://docs.junit.org/current/writing-tests/assertions.html)　·　[Maven Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/)

## 换个情况，自己判断

有人把拒绝借阅的条件从 stock &lt; count 改成 stock &lt;= count。哪条 JUnit 用例最能抓住这个错误？

- **A**　库存 3 借 2，断言余 1
- **B**　库存 3 借 3，断言成功且余 0
- **C**　库存 2 借 3，断言库存不足

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 B。** 两个运算符只有在两边相等时给出不同结果。原规则允许刚好借完。

**如果你选了 A**　3 比 2 大，两种写法都不会拒绝，错误会被漏掉。

**如果你选了 C**　2 比 3 小，两种写法都会拒绝，测试都能通过。

</details>

---

**继续动手**　[Java 与 JUnit 先把借阅规则写成可执行的约定](../practice/01-java/README.md)　·　[独立完成一道变式](../practice/01-java/README.md#try-b0803)

**原始资料**　[docs.junit.org](https://docs.junit.org/current/writing-tests/parameterized-classes-and-tests.html)

[← Java](java.md)　·　[专题目录](README.md)　·　[J2EE →](j2ee.md)
