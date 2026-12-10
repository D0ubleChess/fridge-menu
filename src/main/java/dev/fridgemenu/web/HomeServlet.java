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
import java.util.Comparator;

@WebServlet(urlPatterns = "")
public class HomeServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        RecipeCatalog catalog = new RecipeCatalog(JdbcLifecycle.dataSource(getServletContext()));
        response.setHeader("Cache-Control", "no-store");
        try {
            var ingredients = catalog.ingredients();
            request.setAttribute("ingredients", ingredients);
            request.setAttribute("categories", ingredients.stream()
                    .map(RecipeCatalog.Ingredient::category).distinct().toList());
            request.setAttribute("previews", catalog.recipes().stream()
                    .sorted(Comparator.comparingLong(RecipeCatalog.Recipe::id)).limit(3).toList());
        } catch (SQLException exception) {
            log("加载食材与菜谱失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("unavailable", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
