# 后端渲染怎样确认“可借 2 本”在网页到达之前就已写好

[专题首页](../README.md)　·　[从头学](README.md)　·　[配套实作](../practice/02-servlet/README.md)　·　[独立练习](../practice/02-servlet/README.md#try-b0204)

**第一次读代码**　[基础课](basics/README.md)　·　[术语和符号](basics/symbols.md)　·　[从本机地址到 HTTP 请求与 JSON 响应](basics/network.md)　·　[标签、样式、DOM 和点击事件](basics/page.md)

**需要时回看**　[Servlet 与 Web 容器](servlet.md)　·　[WAR 包](war.md)

浏览器里看到了库存，可能是服务端先查了书、把数字写进 HTML，也可能是浏览器稍后运行 JavaScript 又请求了一次数据。只看最终页面通常分不出来。要区分这两种过程，需要找到浏览器刚收到的第一份文档。

## 在网络里观察第一份响应

按 `practice/02-servlet` 编译并启动原版 Tomcat 练习。访问 `http://127.0.0.1:8392/library/book?id=1`。先记住地址和屏幕上的文字。按下面几步查看服务器实际返回了什么。

1. 在浏览器打开开发者工具，切到 Network（网络），保留这个面板并刷新。
2. 找到类型为 document 的 book?id=1 请求，打开 Response（响应），搜索「可借」。这里应直接看到 `<p>可借 2 本</p>`。
3. 点击页面上的「查看第二本」，选中新出现的文档请求。这一份包含 `<p>可借 0 本</p>`。再看请求地址，id 已经从 1 变为 2。

也可从另一终端运行下面命令。PowerShell 下若 curl 指向其他命令，可以写 curl.exe。

```sh
curl -i "http://127.0.0.1:8392/library/book?id=1"
```

curl 不会像浏览器一样运行网页脚本。它能拿到完整库存文字，说明这一数字在这次 HTTP 响应到达浏览器前就存在。确认生成位置再看配套源码，Servlet 依据请求参数设置库存，JSP 在服务器端生成对应 HTML，这里确实是请求期间的**服务端渲染**，简称 SSR。

## 把一次访问分成四个时刻

| 时刻 | 数据在哪里 | 表示方式 |
| --- | --- | --- |
| 请求到达 | Servlet 的局部变量 | 字符串 "1" |
| 校验通过 | 这次请求的属性 | 整数书号 1，库存 2 |
| 模板执行完 | 服务器发出的响应 | 包含「可借 2 本」的 HTML |
| 浏览器解析后 | 文档对象中的段落 | 页面可见文字 |

这里的“渲染”有两层常见用法。服务端渲染指服务器按数据生成页面内容。浏览器仍然负责解析 HTML、计算布局和把字画到屏幕上。拿到 HTML 并不会让浏览器失去这些任务。

## 做一个只在浏览器里发生的改动

在页面开发者工具 Console 中亲自输入这一行并回车。它只修改当前页的一个段落。

```js
document.querySelector("p").textContent = "可借 99 本"
```

document 指这份网页，querySelector 按 CSS 选择器查找第一个匹配元素，"p" 表示段落。点号后的 textContent 代表文字，单等号写入新值。屏幕变成 99。回到 Network 查看刚才同一条响应，依旧是原来的数字。刷新后页面恢复。Elements 面板能看到脚本修改后的当前结构，所以不能单凭它判断首份文档内容。

有些网站会预先把 HTML 构建成文件，有些会在服务端生成后缓存。单凭 HTML 中有数字，不能证明每个请求都重新查了数据库。配套项目还提供 Servlet 和 JSP 源码，让你能核对生成路径。若改版后希望页面停留时库存自动更新，还得额外设计再次读取或推送。

<details>
<summary>自查　首次文档只有空段落，稍后一次 JSON 请求返回 2，随后段落出现库存。哪一步生成了这块内容？</summary>

对这份库存来说，服务器提供了数据，浏览器中的代码把数据填入页面。同一页面里的标题可能早已在服务端生成。先按具体内容逐块追踪，不必给整站套单一标签。若首页首次就有 2，稍后脚本改成 1，则要分别解释首屏与后续更新。

</details>

[Chrome 网络面板的响应内容](https://developer.chrome.com/docs/devtools/network/reference/#response)　·　[Tomcat 对 JSP 的实现](https://tomcat.apache.org/tomcat-11.0-doc/jasper-howto.html)

## 换个情况，自己判断

想证明服务器第一次发回的 HTML 已经写好「余 4 本」，哪份证据最直接？

- **A**　查看接口 /books/1 的 JSON，发现 left 为 4
- **B**　等页面加载完，在元素面板看到标题里有这几个字
- **C**　查看这次文档请求的响应正文，找到标题内已有这几个字

<details>
<summary>选好了，再看每种说法的理由</summary>

**选 C。** 这份响应记录了浏览器收到的初始内容。还要确认文字在可见标签中，避免把脚本中的数据当作已排好的页面。

**如果你选了 A**　接口能给出 4，仍不能证明第一份 HTML 有没有用这个数生成文字。

**如果你选了 B**　脚本可能已经改动过页面，此时看到的是当前结构。

</details>

---

**继续动手**　[Servlet 接收参数，JSP 渲染 HTML，再封装成 WAR](../practice/02-servlet/README.md)　·　[独立完成一道变式](../practice/02-servlet/README.md#try-b0204)

**原始资料**　[web.dev](https://web.dev/articles/rendering-on-the-web)

[← WAR 包](war.md)　·　[专题目录](README.md)　·　[JSP →](jsp.md)
