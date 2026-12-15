package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.CatalogEditor.RecipeChange;
import dev.fridgemenu.db.RecipeCatalog.Detail;
import dev.fridgemenu.db.RecipeCatalog.RecipeInfo;
import dev.fridgemenu.web.CoverStore;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/admin/recipes/*")
// 容器预留表单空间，略超 5 MB 的图片在应用层提示，保留其他字段。
@MultipartConfig(maxFileSize = 8 * 1024 * 1024, maxRequestSize = 9 * 1024 * 1024)
public class RecipeAdminServlet extends ManagementServlet {
    private final CoverStore covers = new CoverStore();

    @Override
    protected void list(HttpServletRequest request, HttpServletResponse response, String keyword)
            throws SQLException, ServletException, IOException {
        var recipes = catalog.summaries().stream().filter(recipe -> recipe.name().contains(keyword)).toList();
        request.setAttribute("recipes", recipes);
        AdminPages.show(request, response, "recipes");
    }

    @Override
    protected void form(HttpServletRequest request, HttpServletResponse response, Long id)
            throws SQLException, ServletException, IOException {
        Detail detail = id == null ? null : catalog.detail(id).orElse(null);
        if (id != null && detail == null) {
            notFound(request, response);
            return;
        }
        var ingredients = catalog.ingredients();
        RecipeForm form;
        if (isPost(request)) {
            form = RecipeForm.read(request);
            String error = form.validationError(ingredients);
            int status = HttpServletResponse.SC_BAD_REQUEST;
            Part part = AdminFilter.isMultipart(request) ? request.getPart("cover") : null;
            boolean uploading = part != null && part.getSubmittedFileName() != null
                    && !part.getSubmittedFileName().isEmpty();
            if (error == null) {
                RecipeChange change = null;
                try {
                    change = save(id, form, uploading ? part : null);
                } catch (CoverStore.InvalidCover exception) {
                    if (part.getSize() > CoverStore.MAX_BYTES) status = 413;
                    error = exception.getMessage();
                } catch (IOException exception) {
                    log("封面写入失败", exception);
                    status = HttpServletResponse.SC_SERVICE_UNAVAILABLE;
                    error = "封面保存失败，请检查图片目录是否可写后重试。";
                } catch (SQLException exception) {
                    log("保存菜谱失败", exception);
                    status = HttpServletResponse.SC_SERVICE_UNAVAILABLE;
                    error = "菜谱保存失败，请核对配料并重试。";
                }
                if (change != null) {
                    if (change.saved()) success(request, response, "已保存菜谱「" + form.name() + "」。");
                    else notFound(request, response);
                    return;
                }
            }
            response.setStatus(status);
            request.setAttribute("error", error);
            request.setAttribute("reselectCover", uploading);
        } else {
            form = detail == null ? RecipeForm.blank() : RecipeForm.from(detail);
        }
        request.setAttribute("recipe", form);
        request.setAttribute("coverKey", detail == null ? "pantry.jpg" : detail.info().coverKey());
        request.setAttribute("ingredients", ingredients);
        request.setAttribute("categories", catalog.summaries().stream()
                .map(RecipeInfo::category).distinct().sorted().toList());
        AdminPages.show(request, response, "recipe-form");
    }

    private RecipeChange save(Long id, RecipeForm form, Part part)
            throws SQLException, IOException, CoverStore.InvalidCover {
        String key = part == null ? null : covers.save(part);
        RecipeChange change = null;
        try {
            change = editor.saveRecipe(id, form.toData(), key);
            return change;
        } finally {
            if (key != null) {
                removeUnusedCover(change != null && change.saved() ? change.previousCover() : key);
            }
        }
    }

    private void removeUnusedCover(String key) {
        if (!CoverStore.isUpload(key)) return;
        try {
            if (!editor.usesCover(key)) covers.delete(key);
        } catch (SQLException | IOException exception) {
            // 事务结果已经确定，清理失败不应把已保存的菜谱报成失败。
            log("暂时无法清理旧封面 " + key, exception);
        }
    }

    @Override
    protected void delete(HttpServletRequest request, HttpServletResponse response, long id)
            throws SQLException, ServletException, IOException {
        var detail = catalog.detail(id).orElse(null);
        if (detail == null) {
            notFound(request, response);
            return;
        }
        String name = detail.info().name();
        if (isPost(request)) {
            RecipeChange change = editor.deleteRecipe(id);
            if (change.saved()) {
                removeUnusedCover(change.previousCover());
                success(request, response, "已删除菜谱「" + name + "」。");
            } else {
                notFound(request, response);
            }
            return;
        }
        request.setAttribute("kind", "菜谱");
        request.setAttribute("name", name);
        AdminPages.show(request, response, "delete");
    }
}
