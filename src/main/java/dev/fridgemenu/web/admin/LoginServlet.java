package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.AdminAccounts;
import dev.fridgemenu.db.JdbcLifecycle;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.sql.SQLException;
import java.util.UUID;

@WebServlet({"/admin", "/admin/", "/admin/login", "/admin/logout"})
public class LoginServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/admin/logout".equals(request.getServletPath())) {
            response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        if (request.getAttribute("adminName") != null) {
            AdminPages.redirect(request, response, "/admin/recipes");
            return;
        }
        AdminPages.show(request, response, "login");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if ("/admin/logout".equals(request.getServletPath())) {
            request.getSession().invalidate();
            AdminPages.redirect(request, response, "/admin/login");
            return;
        }
        if (!"/admin/login".equals(request.getServletPath())) {
            response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
            return;
        }
        String username = AdminPages.text(request, "username");
        String password = request.getParameter("password");
        AdminAccounts accounts = new AdminAccounts(JdbcLifecycle.dataSource(getServletContext()));
        try {
            if (!username.isBlank() && password != null && accounts.verify(username, password)) {
                request.changeSessionId();
                HttpSession session = request.getSession();
                session.setMaxInactiveInterval(30 * 60);
                session.setAttribute("adminName", username);
                session.setAttribute("csrf", UUID.randomUUID().toString());
                AdminPages.redirect(request, response, "/admin/recipes");
                return;
            }
        } catch (SQLException exception) {
            log("管理员登录失败", exception);
            AdminPages.error(request, response, 503, "暂时无法登录，请稍后重试。");
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        request.setAttribute("username", username);
        request.setAttribute("error", "用户名或密码错误，请重新输入。");
        AdminPages.show(request, response, "login");
    }
}
