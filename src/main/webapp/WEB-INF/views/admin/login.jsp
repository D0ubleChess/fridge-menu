<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="管理员登录"/>
<%@ include file="head.jspf" %>
<main class="shell login-page">
    <div class="panel login-panel">
        <img src="<c:url value='/assets/covers/pantry.jpg'/>" alt="">
        <form method="post" action="<c:url value='/admin/login'/>" class="fields">
            <h1>管理员登录</h1>
            <c:if test="${not empty error}"><p class="form-error" role="alert"><c:out value="${error}"/></p></c:if>
            <c:choose><c:when test="${applicationScope.adminConfigured}">
                <input type="hidden" name="csrf" value="${csrf}">
                <label>用户名<input name="username" autocomplete="username" required maxlength="64" value="<c:out value='${username}'/>"></label>
                <label>密码<input name="password" type="password" autocomplete="current-password" required></label>
                <button class="primary" type="submit">登录后台</button>
            </c:when><c:otherwise>
                <p class="form-error" role="alert">后台账号尚未就绪，请检查管理员初始配置与数据库连接后重启服务。</p>
            </c:otherwise></c:choose>
        </form>
    </div>
</main>
</body></html>
