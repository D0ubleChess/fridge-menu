package dev.fridgemenu.web;

import com.google.gson.Gson;
import dev.fridgemenu.db.JdbcLifecycle;
import dev.fridgemenu.db.RecipeCatalog;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

@WebServlet("/api/matches")
public class MatchesServlet extends HttpServlet {
    private static final Gson JSON = new Gson();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setHeader("Cache-Control", "no-store");
        String[] values = request.getParameterValues("ingredientId");
        Set<Long> selected = new HashSet<>();
        try {
            if (values != null) {
                for (String value : values) {
                    long id = Long.parseLong(value);
                    if (id < 1 || id > 0xffff_ffffL) throw new NumberFormatException();
                    selected.add(id);
                }
            }
        } catch (NumberFormatException exception) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            JSON.toJson(Map.of("error", "食材编号应为有效的正整数。"), response.getWriter());
            return;
        }
        try {
            RecipeCatalog catalog = new RecipeCatalog(JdbcLifecycle.dataSource(getServletContext()));
            JSON.toJson(catalog.matches(selected), response.getWriter());
        } catch (SQLException exception) {
            log("匹配菜谱失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
            JSON.toJson(Map.of("error", "暂时无法查询菜谱。"), response.getWriter());
        }
    }
}
