<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="删除${kind}"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page narrow-page">
    <section class="panel form-panel">
        <c:choose><c:when test="${not empty references}">
            <h1>「<c:out value="${name}"/>」正在使用</h1>
            <p>请先从以下菜谱中移除该食材，再回来删除。</p>
            <div class="uses">
                <c:forEach items="${references}" var="recipe">
                    <a href="<c:url value='/admin/recipes/edit'/>?id=${recipe.id()}"><c:out value="${recipe.name()}"/></a>
                </c:forEach>
            </div>
            <a href="<c:url value='/admin/ingredients'/>">返回食材管理</a>
        </c:when><c:otherwise>
            <h1>删除${kind}「<c:out value="${name}"/>」？</h1>
            <p>删除后无法撤销。</p>
            <form class="row-actions" method="post">
                <input type="hidden" name="csrf" value="${csrf}">
                <button class="primary danger" type="submit">确认删除</button>
                <a href="<c:url value='${section}'/>">取消</a>
            </form>
        </c:otherwise></c:choose>
    </section>
</main>
</body></html>
