# 改错挑战 · 借阅服务先查到有书，更新却没有命中

[专题首页](../../README.md)　·　[技术索引](../index.md)　·　[闭卷自测](../quiz.md)

**目标**　用构造器注入可替换的库存仓库，区分参数错误、未找到、库存不足和条件写入冲突。

**实测**　JDK 17。已验证初始实现触发失败，参考实现通过同一套 6 项检查。

## 先复现失败

工作目录 `practice/challenge`。运行环境为 JDK 17，无需 Maven。初始文件特意保留了问题，第一次出现失败属于预期。只改 [Work.java](Work.java)，保留 [检查程序](Check.java) 作为对照。

控制器收到请求，先读取库存，再执行按版本号扣减。库中的版本可能在两步之间发生变化。起始代码只根据读取结果返回成功。练习使用普通 Java 接口和可记录调用的替身，不需启动 Web 容器。

```sh
javac -encoding UTF-8 -d build Work.java Check.java Answer.java
java -cp build Check
```

练习文件的类名保留 Work。每轮修改后重新编译。使用 `java -cp build Check --answer` 对照参考实现。

## 写下预测后再改

1. `Store.find` 用 `Optional` 表示是否找到了书。`Stock` 记录包含剩余数量和读取时的版本。`take` 只有收到正确版本并完成原子扣减才返回 true。检查程序提供可替换的仓库。
2. `qty` 小于 1 时返回 INVALID 且不要访问仓库。未找到书返回 MISSING，库存不足返回 EMPTY，这两种情况都不调用 `take`。
3. 数量恰好够时允许借出。把原书号、请求数量和读取时的版本传给 `take`。返回 false 要报告 STALE，留给上层决定刷新或重试。一次调用最多发起一次扣减。

**[Work.java](Work.java)**

```java
final class Work implements Check.Service {
    private final Check.Store store;

    Work(Check.Store store) {
        this.store = store;
    }

    public Check.Result borrow(String id, int qty) {
        Check.Stock row = store.find(id).orElse(new Check.Stock(0, 0));
        if (row.free() <= qty) return Check.Result.EMPTY;
        store.take(id, qty, row.version());
        return Check.Result.OK;
    }
}
```

## 对照答案

<details>
<summary>先尝试自己修好，再展开看原因和参考代码</summary>

服务通过构造器接收仓库。测试可以直接注入记录参数的替身，应用中再由 Spring 选择实际实现。先做不会改变状态的判定，最后靠条件更新的结果确认成功。控制器可把 INVALID、MISSING、EMPTY 或 STALE 分别转换为 400、404、409，并在响应中区分后两种业务原因。接数据库后仍须验证事务回滚和真实的竞争写入。

**[Answer.java](Answer.java)**

```java
final class Answer implements Check.Service {
    private final Check.Store store;

    Answer(Check.Store store) {
        this.store = store;
    }

    public Check.Result borrow(String id, int qty) {
        if (qty < 1) return Check.Result.INVALID;
        var maybe = store.find(id);
        if (maybe.isEmpty()) return Check.Result.MISSING;
        Check.Stock row = maybe.get();
        if (row.free() < qty) return Check.Result.EMPTY;
        return store.take(id, qty, row.version()) ? Check.Result.OK : Check.Result.STALE;
    }
}
```

</details>

## 再加一条测试

增加一个仓库替身，在 `take` 中抛出持久化异常。检查调用方不会把它当作借阅成功或库存为零。再用第五章的 MyBatis 或 Hibernate 实现同一契约，并用两个会话复现 STALE。

[构造器依赖注入](https://docs.spring.io/spring-framework/reference/core/beans/dependencies/factory-collaborators.html)　·　[Optional](https://docs.oracle.com/en/java/javase/17/docs/api/java.base/java/util/Optional.html)

**回到对应章节**　[01-java](../01-java/README.md)　·　[03-spring](../03-spring/README.md)　·　[04-mvc](../04-mvc/README.md)　·　[05-data](../05-data/README.md)

---

**全部文件**　[Answer.java](Answer.java)　·　[Check.java](Check.java)　·　[Work.java](Work.java)

[专题首页](../../README.md)　·　[技术索引](../index.md)　·　[闭卷自测](../quiz.md)
