<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>运行状态 · 冰箱里有什么</title>
    <link rel="stylesheet" href="<c:url value='/assets/home.css'/>">
</head>
<body>
<main class="shell status-page">
    <h1>冰箱里有什么</h1>
    <section aria-label="数据库运行状态">
        <c:choose>
            <c:when test="${not empty databaseTime}">
                <h2>数据库已连接</h2>
                <dl>
                    <div><dt>数据库</dt><dd><c:out value="${databaseName}"/></dd></div>
                    <div><dt>查询时间（UTC）</dt><dd><c:out value="${databaseTime}"/></dd></div>
                </dl>
            </c:when>
            <c:otherwise>
                <h2>数据库暂时无法连接</h2>
                <p>请检查 MySQL 服务，再刷新此页。</p>
            </c:otherwise>
        </c:choose>
    </section>
</main>
</body>
</html>
