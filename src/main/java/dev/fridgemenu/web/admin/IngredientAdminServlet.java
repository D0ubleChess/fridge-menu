package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.RecipeCatalog.Ingredient;
import dev.fridgemenu.db.RecipeCatalog.Recipe;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/admin/ingredients/*")
public class IngredientAdminServlet extends ManagementServlet {
    private static final List<String> CATEGORIES = List.of(
            "蔬菜", "蛋奶", "主食", "豆制品", "水产", "肉类", "菌菇", "调味食材");

    @Override
    protected void list(HttpServletRequest request, HttpServletResponse response, String keyword)
            throws SQLException, ServletException, IOException {
        var ingredients = catalog.ingredients().stream().filter(item -> item.name().contains(keyword)).toList();
        Map<Long, List<Recipe>> uses = new HashMap<>();
        for (Recipe recipe : catalog.recipes()) {
            for (Ingredient item : recipe.ingredients()) {
                uses.computeIfAbsent(item.id(), key -> new ArrayList<>()).add(recipe);
            }
        }
        request.setAttribute("ingredients", ingredients);
        request.setAttribute("uses", uses);
        AdminPages.show(request, response, "ingredients");
    }

    @Override
    protected void form(HttpServletRequest request, HttpServletResponse response, Long id)
            throws SQLException, ServletException, IOException {
        String name = AdminPages.text(request, "name");
        String category = AdminPages.text(request, "category");
        if (isPost(request)) {
            String error;
            int status = HttpServletResponse.SC_BAD_REQUEST;
            if (name.isBlank() || name.length() > 60) {
                error = "食材名称需填写 1 至 60 个字。";
            } else if (!CATEGORIES.contains(category)) {
                error = "请选择食材分类。";
            } else {
                try {
                    if (editor.saveIngredient(id, name, category)) {
                        success(request, response, "已保存食材「" + name + "」。");
                    } else {
                        notFound(request, response);
                    }
                    return;
                } catch (SQLException exception) {
                    if (exception.getErrorCode() == 1062) {
                        error = "该食材名称已存在，请换一个名称。";
                    } else {
                        log("保存食材失败", exception);
                        status = HttpServletResponse.SC_SERVICE_UNAVAILABLE;
                        error = "食材保存失败，请稍后重试。";
                    }
                }
            }
            response.setStatus(status);
            request.setAttribute("error", error);
        } else if (id != null) {
            Ingredient item = findIngredient(id);
            if (item == null) {
                notFound(request, response);
                return;
            }
            name = item.name();
            category = item.category();
        }
        request.setAttribute("name", name);
        request.setAttribute("category", category);
        request.setAttribute("categories", CATEGORIES);
        AdminPages.show(request, response, "ingredient-form");
    }

    private Ingredient findIngredient(long id) throws SQLException {
        return catalog.ingredients().stream().filter(item -> item.id() == id).findFirst().orElse(null);
    }

    @Override
    protected void delete(HttpServletRequest request, HttpServletResponse response, long id)
            throws SQLException, ServletException, IOException {
        Ingredient item = findIngredient(id);
        if (item == null) {
            notFound(request, response);
            return;
        }
        if (isPost(request)) {
            try {
                if (editor.deleteIngredient(id)) success(request, response, "已删除食材「" + item.name() + "」。");
                else notFound(request, response);
                return;
            } catch (SQLException exception) {
                if (exception.getErrorCode() != 1451) throw exception;
                response.setStatus(HttpServletResponse.SC_CONFLICT);
            }
        }
        var uses = catalog.recipes().stream()
                .filter(recipe -> recipe.ingredients().stream().anyMatch(ingredient -> ingredient.id() == id))
                .toList();
        request.setAttribute("kind", "食材");
        request.setAttribute("name", item.name());
        request.setAttribute("references", uses);
        AdminPages.show(request, response, "delete");
    }
}
