<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!doctype html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <title>菜谱图册 · 冰箱里有什么</title>
    <link rel="stylesheet" href="<c:url value='/assets/home.css'/>">
    <link rel="stylesheet" href="<c:url value='/assets/recipes.css'/>">
</head>
<body>
<%@ include file="recipe-header.jspf" %>
<main class="shell cookbook">
    <h1>菜谱图册</h1>
    <c:choose><c:when test="${unavailable}">
        <p class="empty-group">暂时无法加载菜谱，请稍后刷新。</p>
    </c:when><c:otherwise>
        <c:url var="catalogUrl" value="/recipes"/>
        <form class="catalog-filter" action="${catalogUrl}" method="get" role="search">
            <label class="search-wrap"><span class="search-icon" aria-hidden="true"></span>
                <input type="search" name="q" aria-label="搜索菜名" placeholder="搜索菜名" value="<c:out value='${keyword}'/>">
            </label>
            <select name="category" aria-label="菜品分类">
                <option value="">全部分类</option>
                <c:forEach items="${categories}" var="item">
                    <option value="<c:out value='${item}'/>" ${item eq category ? 'selected' : ''}><c:out value="${item}"/></option>
                </c:forEach>
                <c:if test="${not empty category and not categories.contains(category)}">
                    <option selected value="<c:out value='${category}'/>"><c:out value="${category}"/></option>
                </c:if>
            </select>
            <button type="submit" class="primary">查找菜谱</button>
        </form>
        <div class="catalog-count"><p>共 <strong>${recipes.size()}</strong> 道菜谱</p>
            <c:if test="${not empty keyword or not empty category}"><a href="${catalogUrl}">清除筛选</a></c:if>
        </div>
        <c:if test="${empty recipes}"><p class="empty-group">没有找到符合条件的菜谱，试试其他菜名或分类。</p></c:if>
        <div class="catalog-grid">
            <c:forEach items="${recipes}" var="recipe">
                <c:url var="detailUrl" value="/recipes/detail">
                    <c:param name="id" value="${recipe.id()}"/>
                    <c:if test="${not empty keyword}"><c:param name="q" value="${keyword}"/></c:if>
                    <c:if test="${not empty category}"><c:param name="category" value="${category}"/></c:if>
                </c:url>
                <article class="recipe-card">
                    <img src="<c:url value='/assets/covers/'/><c:out value='${recipe.coverKey()}'/>" alt="" loading="lazy" width="480" height="320">
                    <div class="card-body">
                        <p class="meta"><c:out value="${recipe.category()}"/> · ${recipe.minutes()} 分钟</p>
                        <h2><a class="recipe-link" href="<c:out value='${detailUrl}'/>"><c:out value="${recipe.name()}"/></a></h2>
                        <p class="card-summary"><c:out value="${recipe.summary()}"/></p>
                    </div>
                </article>
            </c:forEach>
        </div>
    </c:otherwise></c:choose>
</main>
</body></html>
