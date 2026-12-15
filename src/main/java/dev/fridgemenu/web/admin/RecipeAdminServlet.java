package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.RecipeCatalog.Detail;
import dev.fridgemenu.db.RecipeCatalog.RecipeInfo;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet("/admin/recipes/*")
public class RecipeAdminServlet extends ManagementServlet {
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
            if (error == null) {
                try {
                    if (editor.saveRecipe(id, form.toData())) {
                        success(request, response, "已保存菜谱「" + form.name() + "」。");
                    } else {
                        notFound(request, response);
                    }
                    return;
                } catch (SQLException exception) {
                    log("保存菜谱失败", exception);
                    status = HttpServletResponse.SC_SERVICE_UNAVAILABLE;
                    error = "菜谱保存失败，请核对配料并重试。";
                }
            }
            response.setStatus(status);
            request.setAttribute("error", error);
        } else {
            form = detail == null ? RecipeForm.blank() : RecipeForm.from(detail);
        }
        request.setAttribute("recipe", form);
        request.setAttribute("ingredients", ingredients);
        request.setAttribute("categories", catalog.summaries().stream()
                .map(RecipeInfo::category).distinct().sorted().toList());
        AdminPages.show(request, response, "recipe-form");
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
            if (editor.deleteRecipe(id)) success(request, response, "已删除菜谱「" + name + "」。");
            else notFound(request, response);
            return;
        }
        request.setAttribute("kind", "菜谱");
        request.setAttribute("name", name);
        AdminPages.show(request, response, "delete");
    }
}
