<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title><c:out value="${empty detail ? '菜谱详情' : detail.info().name()}"/> · 冰箱里有什么</title>
    <link rel="stylesheet" href="<c:url value='/assets/home.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/recipes.css'/>">
    <script type="module" src="<c:url value='/assets/recipe-detail.js'/>"></script>
</head>
<body>
<%@ include file="recipe-header.jspf" %>
<main class="shell cookbook detail-page">
    <c:url var="catalogUrl" value="/recipes">
        <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}"/></c:if>
        <c:if test="${not empty category}"><c:param name="category" value="${category}"/></c:if>
    </c:url>
    <c:choose><c:when test="${param.from eq 'home'}">
        <a class="back-link" href="<c:url value='/'/>#results"><span aria-hidden="true">←</span> 返回选菜结果</a>
    </c:when><c:otherwise>
        <a class="back-link" href="<c:out value='${catalogUrl}'/>"><span aria-hidden="true">←</span> 返回菜谱图册</a>
    </c:otherwise></c:choose>
    <c:choose><c:when test="${unavailable}">
        <h1>暂时无法加载菜谱</h1><p>请稍后刷新。</p>
    </c:when><c:when test="${empty detail}">
        <h1>没有找到这道菜</h1><p>你可以回到图册，按菜名重新查找。</p>
    </c:when><c:otherwise>
        <c:set var="info" value="${detail.info()}"/>
        <section class="recipe-intro" aria-labelledby="recipe-title">
            <img src="<c:url value='/assets/covers/'/><c:out value='${info.coverKey()}'/>" alt="<c:out value='${info.name()}'/>成菜图" fetchpriority="high" width="720" height="480">
            <div class="recipe-copy">
                <p class="recipe-meta"><c:out value="${info.category()}"/> <span>·</span> ${info.minutes()} 分钟</p>
                <h1 id="recipe-title"><c:out value="${info.name()}"/></h1>
                <p><c:out value="${info.summary()}"/></p>
            </div>
        </section>
        <div class="recipe-columns">
            <section class="panel ingredients-panel" aria-labelledby="ingredients-title">
                <h2 id="ingredients-title">食材与用量</h2>
                <p id="pantry-count" class="muted" role="status"></p>
                <noscript><p class="muted">启用 JavaScript 后可查看冰箱里已有的食材。</p></noscript>
                <ul class="portion-list">
                    <c:forEach items="${detail.portions()}" var="portion">
                        <li data-ingredient-id="${portion.id()}">
                            <div class="portion-info">
                                <strong><c:out value="${portion.name()}"/></strong>
                                <span class="amount"><c:out value="${portion.amount()}"/></span>
                            </div>
                            <span class="pantry-state" hidden></span>
                            <button class="add-item" type="button" hidden>加入清单</button>
                        </li>
                    </c:forEach>
                </ul>
                <div class="list-actions">
                    <button id="add-missing" type="button" class="text-button" hidden>加入全部缺料</button>
                    <a id="view-list" href="<c:url value='/shopping-list'/>" hidden>查看购物清单 <span aria-hidden="true">→</span></a>
                </div>
                <p id="list-feedback" role="status" class="muted"></p>
            </section>
            <section class="instructions" aria-labelledby="steps-title">
                <h2 id="steps-title">分步做法</h2>
                <ol class="step-list">
                    <c:forEach items="${detail.steps()}" var="step">
                        <li><c:out value="${step}"/></li>
                    </c:forEach>
                </ol>
            </section>
        </div>
    </c:otherwise></c:choose>
</main>
</body></html>
