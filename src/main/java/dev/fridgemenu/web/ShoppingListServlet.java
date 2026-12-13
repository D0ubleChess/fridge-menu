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

@WebServlet("/shopping-list")
public class ShoppingListServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        RecipeCatalog catalog = new RecipeCatalog(JdbcLifecycle.dataSource(getServletContext()));
        response.setHeader("Cache-Control", "no-store");
        try {
            request.setAttribute("ingredients", catalog.ingredients());
        } catch (SQLException exception) {
            log("加载购物清单食材失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            request.setAttribute("unavailable", true);
        }
        request.getRequestDispatcher("/WEB-INF/views/shopping-list.jsp").forward(request, response);
    }
}
