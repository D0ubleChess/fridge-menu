package dev.fridgemenu.web.admin;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@WebFilter("/admin/*")
public class AdminFilter extends HttpFilter {
    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        request.setCharacterEncoding(StandardCharsets.UTF_8);
        response.setHeader("Cache-Control", "no-store");
        response.setHeader("X-Frame-Options", "DENY");
        boolean login = "/admin/login".equals(request.getServletPath());
        boolean post = "POST".equals(request.getMethod());
        HttpSession session = request.getSession(false);
        if (!login && (session == null || session.getAttribute("adminName") == null)) {
            if (post) {
                AdminPages.error(request, response, 401, "请先登录后台。");
            } else {
                AdminPages.redirect(request, response, "/admin/login");
            }
            return;
        }
        if (session == null) session = request.getSession();
        String token = (String) session.getAttribute("csrf");
        if (token == null) {
            token = UUID.randomUUID().toString();
            session.setAttribute("csrf", token);
        }
        if (post && !token.equals(request.getParameter("csrf"))) {
            AdminPages.error(request, response, 403, "表单已过期，请返回后刷新页面再试。");
            return;
        }
        request.setAttribute("csrf", token);
        request.setAttribute("adminName", session.getAttribute("adminName"));
        if (!post && session.getAttribute("notice") != null) {
            request.setAttribute("notice", session.getAttribute("notice"));
            session.removeAttribute("notice");
        }
        chain.doFilter(request, response);
    }
}
