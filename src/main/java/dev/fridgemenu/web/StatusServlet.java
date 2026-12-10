package dev.fridgemenu.web;

import dev.fridgemenu.db.JdbcLifecycle;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

@WebServlet("/status")
public class StatusServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        try (Connection connection = JdbcLifecycle.dataSource(getServletContext()).getConnection();
             Statement query = connection.createStatement();
             ResultSet row = query.executeQuery("SELECT DATABASE(), UTC_TIMESTAMP()")) {
            row.next();
            request.setAttribute("databaseName", row.getString(1));
            request.setAttribute("databaseTime", row.getString(2));
        } catch (SQLException exception) {
            log("查询数据库运行状态失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        request.getRequestDispatcher("/WEB-INF/views/status.jsp").forward(request, response);
    }
}
