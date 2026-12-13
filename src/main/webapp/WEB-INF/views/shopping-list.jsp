<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>购物清单 · 冰箱里有什么</title>
    <link rel="stylesheet" href="<c:url value='/assets/home.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/shopping-list.css'/>">
    <script type="module" src="<c:url value='/assets/shopping-list.js'/>"></script>
</head>
<body>
<c:set var="shoppingPage" value="${true}"/>
<%@ include file="recipe-header.jspf" %>
<main class="shell shopping-page">
    <h1>购物清单</h1>
    <c:choose><c:when test="${unavailable}">
        <p class="empty-group">暂时无法加载食材，请稍后刷新。</p>
    </c:when><c:otherwise>
        <noscript><p>请启用 JavaScript 以查看和更新购物清单。</p></noscript>
        <section class="panel" id="shopping-panel" hidden aria-labelledby="shopping-count">
            <div class="shopping-heading">
                <h2 id="shopping-count"></h2>
                <p>点击“已买到”，食材就会放进冰箱。</p>
            </div>
            <ul id="shopping-list"></ul>
        </section>
        <section class="panel empty-list" id="empty-list" hidden aria-labelledby="empty-title">
            <h2 id="empty-title">清单是空的</h2>
            <p>打开菜谱详情，把缺少的食材加入清单。</p>
            <a class="primary" href="<c:url value='/recipes'/>">浏览菜谱图册 <span aria-hidden="true">→</span></a>
        </section>
        <section class="panel empty-list" id="completed-list" hidden aria-labelledby="completed-title">
            <h2 id="completed-title">都买齐了</h2>
            <p>食材已放进冰箱，看看现在能做什么菜。</p>
            <a class="primary" href="<c:url value='/'/>#results">返回选菜 <span aria-hidden="true">→</span></a>
        </section>
        <p id="shopping-feedback" role="status"></p>
        <template id="ingredient-rows">
            <c:forEach items="${ingredients}" var="item">
                <li data-ingredient-id="${item.id()}">
                    <div class="item-info">
                        <strong><c:out value="${item.name()}"/></strong>
                        <span class="muted"><c:out value="${item.category()}"/></span>
                    </div>
                    <button type="button" class="primary" data-action="buy" aria-label="标记<c:out value='${item.name()}'/>为已买到">已买到</button>
                    <button type="button" class="text-button" data-action="remove" aria-label="移除<c:out value='${item.name()}'/>">移除</button>
                </li>
            </c:forEach>
        </template>
        <template id="retired-item">
            <li>
                <div class="item-info"><strong>已下架的食材</strong></div>
                <button type="button" class="text-button" data-action="remove" aria-label="移除已下架的食材">移除</button>
            </li>
        </template>
    </c:otherwise></c:choose>
    <a class="return-home" href="<c:url value='/'/>#results"><span aria-hidden="true">←</span> 返回选菜</a>
</main>
</body></html>
