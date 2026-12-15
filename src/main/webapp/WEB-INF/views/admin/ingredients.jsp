<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="食材管理"/>
<c:set var="kind" value="食材"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page">
    <%@ include file="toolbar.jspf" %>
    <p class="list-count">共 ${ingredients.size()} 种食材</p>
    <c:if test="${empty ingredients}"><p class="empty-group">没有找到符合条件的食材。</p></c:if>
    <ul class="records ingredient-records">
        <c:forEach items="${ingredients}" var="item">
            <li>
                <div class="record-info">
                    <strong class="record-name"><c:out value="${item.name()}"/></strong>
                    <p class="muted"><c:out value="${item.category()}"/></p>
                </div>
                <div class="uses">
                    <c:choose><c:when test="${empty uses[item.id()]}"><span class="muted">尚未使用</span></c:when>
                    <c:otherwise>
                        <c:forEach items="${uses[item.id()]}" var="recipe">
                            <a href="<c:url value='/admin/recipes/edit'/>?id=${recipe.id()}"><c:out value="${recipe.name()}"/></a>
                        </c:forEach>
                    </c:otherwise></c:choose>
                </div>
                <div class="row-actions">
                    <a href="${base}/edit?id=${item.id()}" aria-label="编辑<c:out value='${item.name()}'/>">编辑</a>
                    <a class="delete-link" href="${base}/delete?id=${item.id()}" aria-label="删除<c:out value='${item.name()}'/>">删除</a>
                </div>
            </li>
        </c:forEach>
    </ul>
</main>
</body></html>
