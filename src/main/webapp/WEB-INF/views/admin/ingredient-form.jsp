<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${empty id ? '新增食材' : '编辑食材'}"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page narrow-page">
    <a class="back" href="<c:url value='/admin/ingredients'/>">← 返回食材管理</a>
    <form method="post" class="panel fields form-panel">
        <h1>${pageTitle}</h1>
        <input type="hidden" name="csrf" value="${csrf}">
        <c:if test="${not empty error}"><p class="form-error" role="alert"><c:out value="${error}"/></p></c:if>
        <label>食材名称<input name="name" required maxlength="60" value="<c:out value='${name}'/>"></label>
        <label>食材分类
            <select name="category" required>
                <option value="">请选择分类</option>
                <c:forEach items="${categories}" var="option">
                    <option ${option eq category ? 'selected' : ''}><c:out value="${option}"/></option>
                </c:forEach>
            </select>
        </label>
        <button class="primary" type="submit">保存食材</button>
    </form>
</main>
</body></html>
