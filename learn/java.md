# Java 给借书写一条规则，弄懂参数、返回值和异常究竟走向哪里

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/01-java/README.md)　·　[独立练习](../practice/01-java/README.md#try-b0201)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[Java 从文件、类、方法到对象](basics/java.md)　·　[Java 集合、泛型、异常与接口](basics/java-values.md)　·　[包名、类路径、JAR 和 Maven](basics/maven.md)

[先猜结果，再一步步核对](walk.md#walk-borrow)

先做一个不用网页的程序。图书馆的要求是每次借 1 至 3 本，不能借到负库存。输入有两个数字，库存和这次想借的本数。成功时需要知道还剩多少、借出了多少。失败时需要告诉调用者，究竟是申请不合法还是书不够。

没写过 Java，先走页首的基础课。那里的 Shelf.java 从安装 JDK、保存文件、编译到运行，逐项拆开 public、static、void、main、new 和大括号。这里把这些语法用在一条真正会被其他程序复用的规则里。

## 第一步，先用最简单的返回值

在空目录新建 `Borrow.java`，暂时只处理能借的情况。

```java
public class Borrow {
    static int after(int stock, int count) {
        return stock - count;
    }

    public static void main(String[] args) {
        int available = 2;
        int left = after(available, 1);
        System.out.println(available);
        System.out.println(left);
    }
}
```

在同一目录执行 `javac -encoding UTF-8 Borrow.java`，然后运行 `java -cp . Borrow`。两行分别是 2 和 1。为什么第一个没有变？

先进入 main。声明的变量 available 保存整数 2。计算 `after(available, 1)` 时，这两个实参的值按顺序交给形参 stock、count。Java 按值传递参数，对这里的基本整数来说，方法收到的是 2 和 1 的副本。`static int after` 里的 int 指它要交回一个整数。return 把差值 1 送回调用处，这个值才赋给 left。

若想让下一笔从新库存出发，可写 `available = after(available, 1);`。等号右边先用旧数计算，成功返回才赋给左边。如果把输入改成 2 和 3，旧程序会算出 -1。算术没有错，但程序违反了业务要求。

## 第二步，先拒绝不可能的请求，再返回两项结果

将文件全部替换为下面这版，重新编译。依次运行 `java -cp . Borrow 2 1`、`java -cp . Borrow 2 2`、`java -cp . Borrow 2 3` 和 `java -cp . Borrow 6 4`。

```java
public class Borrow {
    record Result(int left, int borrowed) {}

    static Result borrow(int stock, int count) {
        if (stock < 0 || count < 1 || count > 3) {
            throw new IllegalArgumentException("请求超出范围");
        }
        if (stock < count) {
            throw new IllegalStateException("库存不足");
        }
        return new Result(stock - count, count);
    }

    public static void main(String[] args) {
        if (args.length != 2) {
            System.out.println("请给出库存和借阅数量两个整数");
            return;
        }
        try {
            int stock = Integer.parseInt(args[0]);
            int count = Integer.parseInt(args[1]);
            Result result = borrow(stock, count);
            System.out.println("余 " + result.left() + "，借出 " + result.borrowed());
        } catch (NumberFormatException e) {
            System.out.println("需要整数");
        } catch (IllegalArgumentException | IllegalStateException e) {
            System.out.println(e.getMessage());
        }
    }
}
```

先看最上面。record 定义一种专门承载数据的记录类。Result 的两个组成部分都为整数。Java 自动提供相应的构造方法和读取方法。`new Result(1, 1)` 得到一份结果，`result.left()` 读取剩余量。空的花括号表示没有额外定义。把两个数放到一个有名字的结果里，能避免调用者拿到一串裸数字却记错位置。

然后看中间。`||` 是逻辑或，三个条件任一成立就进入第一段。`throw new …` 创建异常对象并中断正常流程。第一种 IllegalArgumentException 表示给出的参数本身不合规定。第二种 IllegalStateException 表示参数合法，可现在的状态无法满足。若已在第一处抛出，就到不了第二个 if。

最后看 main。args.length 是命令行参数个数，`!=` 比较不相等。main 声明 void，里面的 `return;` 不携带值，作用是立即结束。`Integer.parseInt` 把命令行文字转换成整数。try 包住可能失败的操作，catch 按类型处理。最后一个 catch 中单条竖线分隔两种可以按相同方式处理的异常类型。它和条件中的双竖线用途不同。

| 输入 | 第一个 if | 第二个 if | 终端应该显示 |
| --- | --- | --- | --- |
| 2 1 | 不进入 | 不进入 | 余 1，借出 1 |
| 2 2 | 不进入 | 2 < 2 为假 | 余 0，借出 2 |
| 2 3 | 不进入 | 2 < 3 为真 | 库存不足 |
| 6 4 | 4 > 3 为真 | 没机会判断 | 请求超出范围 |
| 2 abc | 还没进入 borrow | 还没进入 borrow | 需要整数 |

## 第三步，对照配套项目

进入 `practice/01-java`。打开 src/main/java/study/Rules.java。最前面的 `package study;` 把类放进 study 包，public final class Rules 中的 final 表示不能继续继承这个类。内部的 Balance 相当于我们刚写的 Result。演示入口只传了固定值，但公开静态方法 `Rules.borrow(2, 1)` 可以被另一份测试代码调用。

```sh
javac -encoding UTF-8 -d out src/main/java/study/Rules.java
java -cp out study.Rules
```

输出 `Balance[left=1, borrowed=1]` 来自记录类生成的字符串表示。它没有连接数据库，也没有保存上一次调用的结果。两个读者都拿着同一个旧库存 2 来调用，两次都能算出合法结果。要保证并发时不会重复借出，还需要在修改共享库存的地方实施约束。

<details>
<summary>独立实现　一次借阅要求至少留一本供馆内阅读。哪些输入能把新旧规则分开？</summary>

保留首个参数范围判断，将第二个判断改为 `stock - count < 1`。原本能借的 2 借 2 现在应该报告库存不足，3 借 2 仍成功且余 1。给库存 0 请求 1 也应拒绝。不要把条件写成 `stock < 1`，那只看了借之前。这个练习只改自己的 Borrow.java，后面 JUnit 实作仍以原规则为准。

</details>

[Java 中的类](https://dev.java/learn/classes-objects/)　·　[记录类](https://dev.java/learn/records/)　·　[抛出和处理异常](https://dev.java/learn/exceptions/)　·　[本实作用到的 Java 17 编译器](https://docs.oracle.com/en/java/javase/17/docs/specs/man/javac.html)

## 换个情况，自己判断

把整数 7 存在 x 里，调用 after(x, 2) 算出差值，却没有把返回值赋给任何变量。下一行打印 x 会看到什么？

- **A**　2
- **B**　5
- **C**　7

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 调用时把整数值传给了形参。返回的 5 没有写回 x，所以原变量仍保存 7。

**如果你选了 A**　第二个实参被用来做减法。它没有赋给调用方的 x。

**如果你选了 B**　方法 return 把结果送回调用处。要覆盖 x，还需要写 x = after(x, 2)。

</details>

---

**继续动手**　[Java 与 JUnit 先把借阅规则写成可执行的约定](../practice/01-java/README.md)　·　[独立完成一道变式](../practice/01-java/README.md#try-b0201)

**原始资料**　[docs.oracle.com · 1](https://docs.oracle.com/javase/tutorial/getStarted/intro/definition.html)　·　[docs.oracle.com · 2](https://docs.oracle.com/en/java/javase/21/docs/specs/man/javac.html)

[专题目录](README.md)　·　[JUnit →](junit.md)
