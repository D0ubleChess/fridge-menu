<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>冰箱里有什么 · 按食材选菜</title>
    <link rel="stylesheet" href="<c:url value='/assets/home.css'/>">
    <script type="module" src="<c:url value='/assets/home.js'/>"></script>
</head>
<body>
<header class="site-header"><div class="shell header-inner">
    <a class="brand" href="<c:url value='/'/>"><span class="fridge-mark" aria-hidden="true"><i></i></span>冰箱里有什么</a>
    <nav aria-label="主导航">
        <c:if test="${not unavailable}"><a href="#pantry">我的食材</a><a href="#results">菜谱匹配</a></c:if>
        <a href="<c:url value='/recipes'/>">菜谱图册</a>
    </nav>
</div></header>
<main class="shell">
<c:choose><c:when test="${unavailable}">
    <h1>暂时无法加载食材</h1><p>请稍后刷新页面。</p>
</c:when><c:otherwise>
    <section class="hero" aria-labelledby="hero-title">
        <div class="hero-copy">
            <h1 id="hero-title">今天吃什么？</h1>
            <p>选出冰箱里现有的食材，找到现在就能做的菜。</p>
            <a href="#pantry" id="choose-link" class="primary">选择食材 <span aria-hidden="true">↓</span></a>
        </div>
        <img class="hero-photo" src="<c:url value='/assets/covers/pantry.jpg'/>" alt="" fetchpriority="high">
    </section>
    <noscript><p>请启用 JavaScript 以勾选食材并即时匹配菜谱。</p></noscript>
    <div class="workspace" id="workspace" data-api="<c:url value='/api/matches'/>" data-covers="<c:url value='/assets/covers/'/>" data-detail="<c:url value='/recipes/detail'/>">
        <section id="pantry" class="pantry panel" aria-labelledby="pantry-title">
            <div class="heading-row"><h2 id="pantry-title">我的食材</h2><button type="button" id="clear" class="text-button" disabled>清空</button></div>
            <p class="selection-note">已选 <strong id="selected-count">0</strong> 种食材</p>
            <div id="selected-list" aria-label="已选食材"></div>
            <details id="picker" open>
                <summary>选择食材<span aria-hidden="true" class="toggle-arrow">⌄</span></summary>
                <div class="filters">
                    <label class="search-wrap"><span class="search-icon" aria-hidden="true"></span>
                        <input id="search" type="search" placeholder="搜索食材" aria-label="搜索食材" autocomplete="off">
                    </label>
                    <select id="category" aria-label="食材分类">
                        <option value="">全部分类</option>
                        <c:forEach items="${categories}" var="category"><option><c:out value="${category}"/></option></c:forEach>
                    </select>
                </div>
                <div id="choices">
                    <c:forEach items="${ingredients}" var="item">
                        <button class="chip" type="button" data-id="${item.id()}" data-category="<c:out value='${item.category()}'/>" aria-pressed="false"><c:out value="${item.name()}"/></button>
                    </c:forEach>
                </div>
                <p class="muted" hidden id="no-ingredients">没有找到符合条件的食材。</p>
            </details>
        </section>
        <section id="results" aria-labelledby="results-title">
            <div class="heading-row"><h2 id="results-title" tabindex="-1">菜谱匹配</h2><span class="muted" id="result-count" role="status"></span></div>
            <div id="empty-fridge">
                <p class="intro">选择食材开始匹配，或从下面的一道菜试起。</p>
                <section aria-labelledby="preview-title" id="sample-recipes">
                    <div class="heading-row preview-heading"><h3 id="preview-title">菜谱预览</h3>
                        <a class="sample-button" href="<c:url value='/recipes'/>">浏览全部菜谱 <span aria-hidden="true">→</span></a>
                    </div>
                    <div class="card-grid">
                        <c:forEach items="${previews}" var="recipe">
                            <article class="recipe-card">
                                <img src="<c:url value='/assets/covers/'/><c:out value='${recipe.coverKey()}'/>" alt="" width="480" height="320">
                                <div class="card-body">
                                    <p class="meta"><c:out value="${recipe.category()}"/> · ${recipe.minutes()} 分钟</p>
                                    <c:url var="detailUrl" value="/recipes/detail"><c:param name="id" value="${recipe.id()}"/><c:param name="from" value="home"/></c:url>
                                    <h4><a class="recipe-link" href="<c:out value='${detailUrl}'/>"><c:out value="${recipe.name()}"/></a></h4>
                                    <button class="sample-button" data-ids="${recipe.ingredientIds()}" type="button" aria-label="选入<c:out value='${recipe.name()}'/>的食材">选入这道菜的食材 <span aria-hidden="true">↗</span></button>
                                </div>
                            </article>
                        </c:forEach>
                    </div>
                </section>
            </div>
            <div id="match-groups" hidden>
                <section aria-labelledby="ready-title"><h3 id="ready-title" class="group-title ready-title">现在能做 <span id="ready-count"></span></h3>
                    <div id="ready" class="card-grid"></div>
                </section>
                <section aria-labelledby="almost-title"><h3 id="almost-title" class="group-title almost-title">只差一种 <span id="almost-count"></span></h3>
                    <div id="almost" class="card-grid"></div>
                </section>
            </div>
            <div id="match-error" hidden><p>菜谱加载失败，已保留你选中的食材。</p><button id="retry" type="button" class="sample-button">重试</button></div>
        </section>
    </div>
</c:otherwise></c:choose>
</main>
</body></html>
