package dev.fridgemenu.web;

import com.mysql.cj.jdbc.MysqlDataSource;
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

@WebServlet(urlPatterns = "", loadOnStartup = 1)
public class HomeServlet extends HttpServlet {
    private final MysqlDataSource dataSource = new MysqlDataSource();

    @Override
    public void init() throws ServletException {
        dataSource.setURL(requiredSetting("JDBC_URL"));
        dataSource.setUser(requiredSetting("DB_USER"));
        dataSource.setPassword(requiredSetting("DB_PASSWORD"));
    }

    private static String requiredSetting(String name) throws ServletException {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new ServletException("缺少环境变量 " + name);
        }
        return value;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.setHeader("Cache-Control", "no-store");
        try (Connection connection = dataSource.getConnection();
             Statement query = connection.createStatement();
             ResultSet row = query.executeQuery("SELECT DATABASE(), UTC_TIMESTAMP()")) {
            row.next();
            request.setAttribute("databaseName", row.getString(1));
            request.setAttribute("databaseTime", row.getString(2));
        } catch (SQLException exception) {
            log("查询数据库运行状态失败", exception);
            response.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        }
        request.getRequestDispatcher("/WEB-INF/views/home.jsp").forward(request, response);
    }
}
