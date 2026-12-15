<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="操作提示"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page narrow-page">
    <section class="panel form-panel">
        <h1>操作未完成</h1>
        <p role="alert"><c:out value="${error}"/></p>
        <a class="primary" href="<c:url value='/admin'/>">返回后台</a>
    </section>
</main>
</body></html>
