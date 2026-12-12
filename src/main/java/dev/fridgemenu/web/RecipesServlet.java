package dev.fridgemenu.web;

import dev.fridgemenu.db.JdbcLifecycle;
import dev.fridgemenu.db.RecipeCatalog;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

@WebServlet(urlPatterns = {"/recipes", "/recipes/detail"})
public class RecipesServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        RecipeCatalog catalog = new RecipeCatalog(JdbcLifecycle.dataSource(getServletContext()));
        boolean detailPage = request.getServletPath().equals("/recipes/detail");
        String keyword = parameter(request, "q");
        String category = parameter(request, "category");
        request.setAttribute("keyword", keyword);
        request.setAttribute("category", category);
        try {
            if (detailPage) {
                loadDetail(request, response, catalog);
            } else {
                var recipes = catalog.summaries();
                request.setAttribute("categories", recipes.stream().map(RecipeCatalog.RecipeInfo::category)
                        .distinct().sorted().toList());
                request.setAttribute("recipes", recipes.stream()
                        .filter(recipe -> recipe.name().contains(keyword))
                        .filter(recipe -> category.isEmpty() || recipe.category().equals(category)).toList());
            }
        } catch (SQLException exception) {
            log("读取菜谱失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("unavailable", true);
        }
        String view = detailPage ? "recipe-detail" : "recipes";
        request.getRequestDispatcher("/WEB-INF/views/" + view + ".jsp").forward(request, response);
    }

    private void loadDetail(HttpServletRequest request, HttpServletResponse response, RecipeCatalog catalog)
            throws SQLException {
        long id;
        try {
            id = Long.parseLong(parameter(request, "id"));
        } catch (NumberFormatException exception) {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        var detail = catalog.detail(id);
        if (detail.isPresent()) {
            request.setAttribute("detail", detail.get());
        } else {
            response.setStatus(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private String parameter(HttpServletRequest request, String name) {
        String value = request.getParameter(name);
        return value == null ? "" : value.strip();
    }
}
