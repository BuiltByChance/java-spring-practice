# 01　Java 与 JUnit 先把借阅规则写成可执行的约定

[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-01)　·　[下一章 →](../02-servlet/README.md)

**验收目标**　从源码编译、运行带包名的类，用参数化测试和异常断言给借阅数量划边界。

**实测**　JDK 17、Maven 3.9、JUnit Jupiter 6。运行 main 和六个测试实例

<details>
<summary>本章文件 · 3 份</summary>

- [pom.xml](pom.xml)
- [src/main/java/study/Rules.java](src/main/java/study/Rules.java)
- [src/test/java/study/RulesTest.java](src/test/java/study/RulesTest.java)

</details>

<a id="learn-b0201"></a>

**先读懂这一步**　[Java](../../learn/java.md)

<details>
<summary>先修回顾与原始资料 · Java</summary>

**Java**　Java 是静态类型编程语言，也有配套的开发和运行平台。常规构建中，编译器将源文件编译为字节码，兼容的 Java 虚拟机负责执行。

[docs.oracle.com · 1](https://docs.oracle.com/javase/tutorial/getStarted/intro/definition.html)　·　[docs.oracle.com · 2](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html)　·　[独立练习](#try-b0201)

</details>

安装 JDK 17 与 Maven 3.9，执行 `java -version`、`javac -version`、`mvn -version`，确认使用同一主版本。先不启动框架，执行以下命令。

```sh
javac -encoding UTF-8 -d out src/main/java/study/Rules.java
java -cp out study.Rules
```

应看到 `Balance[left=1, borrowed=1]`。javac 根据 package 把字节码放在 out/study。运行时类路径写包目录的上一级，类名使用 study.Rules，不附 .class。找不到类时先核对当前目录、包名与 -cp。

**[src/main/java/study/Rules.java](src/main/java/study/Rules.java)**

```java
package study;

public final class Rules {
    public record Balance(int left, int borrowed) {}

    public static Balance borrow(int stock, int count) {
        if (stock < 0 || count < 1 || count > 3) {
            throw new IllegalArgumentException("range");
        }
        if (stock < count) {
            throw new IllegalStateException("insufficient");
        }
        return new Balance(stock - count, count);
    }

    public static void main(String[] args) {
        System.out.println(borrow(2, 1));
    }
}
```

## 把状态与变化分开

stock 和 count 是调用方传入的 int 值。方法不会改写调用者的库存，返回 record 保存剩余量和本次借出量。用 left() 读取组件。record 在这里仅含基本数值，适合传递这次计算的快照。真实系统仍需要在存储层防止两个调用方基于同一旧值写回。

先判断范围，再判断库存。输入 6 和 4 时，即使货架有 6 本，也因超过单次 3 本上限而拒绝。库存 0、请求 1 本是合法格式下的业务冲突。调用方能据此映射不同响应。

## 用 JUnit 复核六个例子

<a id="learn-b0803"></a>

**先读懂这一步**　[JUnit](../../learn/junit.md)

<details>
<summary>先修回顾与原始资料 · JUnit</summary>

**JUnit（Java）**　JUnit Jupiter 用注解声明测试方法，配合断言比较实际与期望。参数化测试能让同一项规则在多组输入下分别执行并报告结果。

[docs.junit.org](https://docs.junit.org/current/writing-tests/parameterized-classes-and-tests.html)　·　[独立练习](#try-b0803)

</details>

**[src/test/java/study/RulesTest.java](src/test/java/study/RulesTest.java)**

```java
package study;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class RulesTest {
    @ParameterizedTest
    @CsvSource({"2,1,1", "2,2,0", "3,3,0", "10,3,7"})
    void keepsBalance(int stock, int count, int expected) {
        var result = Rules.borrow(stock, count);
        assertEquals(expected, result.left());
        assertEquals(stock, result.left() + result.borrowed());
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(-1, 1));
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(2, 0));
        assertThrows(IllegalArgumentException.class, () -> Rules.borrow(6, 4));
    }

    @Test
    void rejectsEmptyShelf() {
        assertThrows(IllegalStateException.class, () -> Rules.borrow(0, 1));
    }
}
```

查看 [pom.xml](pom.xml)。Jupiter 依赖放在 test 作用域，Maven 分别编译 src/main/java 和 src/test/java，Surefire 在 test 阶段发现并执行测试。

```sh
mvn test
mvn "-Dtest=RulesTest#keepsBalance" test
```

参数化方法四组输入各算一次，另两个 @Test 方法各算一次。结果摘要应为 6，第二条命令只选择四组正常输入。测试既断言结果，又断言守恒关系。assertThrows 接受一段待执行的操作，能检查特定异常类型。断言中的第一个实参是预期，第二个是实际值。不要在测试中照抄生产公式当唯一预期。

## 刻意改错

在个人副本中把库存判定 `stock < count` 改成 `stock <= count`，先预测哪些测试会失败。恢复后给负数 count 补一条边界测试。

<details>
<summary>核对</summary>

四组成功例中，2 借 2 和 3 借 3 应失败，原因是恰好借完被误判。恢复严格小于。补 `assertThrows(IllegalArgumentException.class, () -> Rules.borrow(2, -1))`。再用新测试区分「输入越界」和「数量合法但库存不足」，避免只断言 RuntimeException。

</details>

[Java 编译与运行](https://dev.java/learn/getting-started/) · [记录类](https://dev.java/learn/records/) · [JUnit 参数化](https://docs.junit.org/current/writing-tests/parameterized-classes-and-tests.html) · [Surefire](https://maven.apache.org/surefire/maven-surefire-plugin/)

## 分项练习

先合上示例，完成下列改写或推演，再展开核对。每次保留一份能证明结果的记录，例如测试输出、前后对照或时序图。

<a id="try-b0201"></a>

### Java

把借阅纯函数独立编译到一个空的输出目录。给库存 2 分别借 1、2、3，解释正常值和异常。

<details>
<summary>核对做法与结果</summary>

用 javac -d 生成包目录，从类路径根通过完全限定类名运行。前两次独立调用分别剩余 1 和 0。第三次应进入不足分支，记录输入库存与返回对象由谁保存。

[回看讲解](#learn-b0201)

</details>

<a id="try-b0803"></a>

### JUnit（Java）

让 JUnit 能发现把 `stock < count` 改成 `stock <= count` 的错误。

<details>
<summary>核对做法与结果</summary>

加入库存恰好等于申请数的参数行，断言成功且剩余为零。临时改坏条件，保留失败测试名，再恢复并用 mvn test 复核。非法数量用 assertThrows 单独覆盖。

[回看讲解](#learn-b0803)

</details>

---

[从零学](../../learn/README.md)　·　[专题首页](../../README.md)　·　[按词找练习](../index.md)　·　[本章自测](../quiz.md#quiz-01)　·　[下一章 →](../02-servlet/README.md)
