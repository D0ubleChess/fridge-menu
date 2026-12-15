<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" session="false" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="${empty id ? '新增菜谱' : '编辑菜谱'}"/>
<%@ include file="head.jspf" %>
<main class="shell admin-page editor-page">
    <a class="back" href="<c:url value='/admin/recipes'/>">← 返回菜谱管理</a>
    <form method="post" enctype="multipart/form-data" class="panel fields form-panel">
        <h1>${pageTitle}</h1>
        <input type="hidden" name="csrf" value="${csrf}">
        <c:if test="${not empty error}"><p class="form-error" role="alert"><c:out value="${error}"/></p></c:if>
        <div class="dish-fields">
            <label>菜名<input name="name" required maxlength="100" value="<c:out value='${recipe.name()}'/>"></label>
            <label>菜品分类
                <input name="category" list="categories" required maxlength="20" value="<c:out value='${recipe.category()}'/>">
                <datalist id="categories">
                    <c:forEach items="${categories}" var="option">
                        <option value="<c:out value='${option}'/>"></option>
                    </c:forEach>
                </datalist>
            </label>
            <label>用时（分钟）<input name="minutes" type="number" min="1" max="65535" required value="<c:out value='${recipe.minutes()}'/>"></label>
        </div>
        <label>简介（选填）<input name="summary" maxlength="255" value="<c:out value='${recipe.summary()}'/>"></label>
        <section class="cover-field" aria-labelledby="cover-title">
            <img id="cover-preview" src="<c:url value='/assets/covers/'/><c:out value='${coverKey}'/>" alt="当前菜谱封面" width="180" height="120">
            <div>
                <h2 id="cover-title">菜谱封面（选填）</h2>
                <p id="cover-hint" class="muted">JPEG 或 PNG，最多 5&nbsp;MB。</p>
                <div class="cover-actions">
                    <label class="cover-picker">
                        ${empty id ? '选择封面' : '更换封面'}
                        <input type="file" name="cover" accept="image/jpeg,image/png" aria-describedby="cover-hint cover-status">
                    </label>
                    <button type="button" class="text-button" id="cancel-cover" hidden>取消选择</button>
                </div>
                <p id="cover-status" class="muted" aria-live="polite"><c:if test="${reselectCover}">图片未保存，重试时请重新选择。</c:if></p>
            </div>
        </section>
        <section aria-labelledby="portions-heading" class="portions">
            <div class="heading-row">
                <h2 id="portions-heading">必需食材与用量</h2>
                <button type="button" class="text-button" id="add-portion">＋ 添加食材</button>
            </div>
            <c:if test="${empty ingredients}">
                <p>请先<a href="<c:url value='/admin/ingredients/new'/>">新增食材</a>，再编写菜谱。</p>
            </c:if>
            <div id="portions">
                <c:forEach items="${recipe.lines()}" var="line">
                    <div class="portion">
                        <select name="ingredientId" required aria-label="食材">
                            <option value="">选择食材</option>
                            <c:forEach items="${ingredients}" var="item">
                                <option value="${item.id()}" ${line.matches(item.id()) ? 'selected' : ''}><c:out value="${item.name()}"/></option>
                            </c:forEach>
                        </select>
                        <input name="amount" required maxlength="40" aria-label="用量" placeholder="如 2 个、80 克" value="<c:out value='${line.amount()}'/>">
                        <button type="button" class="text-button" data-remove>移除</button>
                    </div>
                </c:forEach>
            </div>
        </section>
        <label>分步做法（每行一步）
            <textarea name="steps" required rows="5" placeholder="按制作顺序填写，每一步另起一行。"><c:out value="${recipe.steps()}"/></textarea>
        </label>
        <div class="row-actions">
            <button class="primary" type="submit">保存菜谱</button>
            <a href="<c:url value='/admin/recipes'/>">取消</a>
        </div>
    </form>
</main>
<script type="module" src="<c:url value='/assets/admin-recipe.js'/>"></script>
</body></html>
