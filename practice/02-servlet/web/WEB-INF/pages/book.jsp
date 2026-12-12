<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!doctype html><html lang="zh-CN">
<meta charset="utf-8"><title>查询结果</title>
<h1>书号 ${requestScope.bookId}</h1>
<p>可借 ${requestScope.stock} 本</p>
<a href="book?id=2">查看第二本</a>
</html>
