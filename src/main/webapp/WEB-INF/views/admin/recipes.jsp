<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="菜谱管理"/>
<c:set var="kind" value="菜谱"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page">
    <%@ include file="toolbar.jspf" %>
    <p class="list-count">共 ${recipes.size()} 道菜谱</p>
    <c:if test="${empty recipes}"><p class="empty-group">没有找到符合条件的菜谱。</p></c:if>
    <ul class="records">
        <c:forEach items="${recipes}" var="recipe">
            <li>
                <img class="thumb" alt="" src="<c:url value='/assets/covers/'/><c:out value='${recipe.coverKey()}'/>">
                <div class="record-info">
                    <a class="record-name" href="<c:url value='/recipes/detail'/>?id=${recipe.id()}"><c:out value="${recipe.name()}"/></a>
                    <p class="muted"><c:out value="${recipe.category()}"/> · ${recipe.minutes()} 分钟</p>
                </div>
                <div class="row-actions">
                    <a href="${base}/edit?id=${recipe.id()}" aria-label="编辑<c:out value='${recipe.name()}'/>">编辑</a>
                    <a class="delete-link" href="${base}/delete?id=${recipe.id()}" aria-label="删除<c:out value='${recipe.name()}'/>">删除</a>
                </div>
            </li>
        </c:forEach>
    </ul>
</main>
</body></html>
