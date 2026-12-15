package dev.fridgemenu.web.admin;

import dev.fridgemenu.db.CatalogEditor;
import dev.fridgemenu.db.JdbcLifecycle;
import dev.fridgemenu.db.RecipeCatalog;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.sql.SQLException;

abstract class ManagementServlet extends HttpServlet {
    protected RecipeCatalog catalog;
    protected CatalogEditor editor;

    @Override
    public void init() {
        var source = JdbcLifecycle.dataSource(getServletContext());
        catalog = new RecipeCatalog(source);
        editor = new CatalogEditor(source);
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        dispatch(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        dispatch(request, response);
    }

    private void dispatch(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String path = request.getPathInfo();
        request.setAttribute("section", request.getServletPath());
        try {
            if (path == null || path.equals("/")) {
                if (isPost(request)) {
                    response.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
                    return;
                }
                String keyword = AdminPages.text(request, "q");
                request.setAttribute("keyword", keyword);
                list(request, response, keyword);
            } else if (path.equals("/new")) {
                form(request, response, null);
            } else if (path.equals("/edit") || path.equals("/delete")) {
                long id = parseId(request.getParameter("id"));
                if (id == 0) {
                    notFound(request, response);
                    return;
                }
                request.setAttribute("id", id);
                if (path.equals("/edit")) form(request, response, id);
                else delete(request, response, id);
            } else {
                notFound(request, response);
            }
        } catch (SQLException exception) {
            log("读取管理数据失败", exception);
            AdminPages.error(request, response, 503, "暂时无法加载数据，请稍后重试。");
        }
    }

    static long parseId(String value) {
        try {
            long id = Long.parseLong(value);
            return id > 0 && id <= 0xffff_ffffL ? id : 0;
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    static boolean isPost(HttpServletRequest request) {
        return "POST".equals(request.getMethod());
    }

    static void success(HttpServletRequest request, HttpServletResponse response, String message)
            throws IOException {
        request.getSession().setAttribute("notice", message);
        AdminPages.redirect(request, response, request.getServletPath());
    }

    static void notFound(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        AdminPages.error(request, response, 404, "没有找到这条记录，请返回列表查看。");
    }

    protected abstract void list(HttpServletRequest request, HttpServletResponse response, String keyword)
            throws SQLException, ServletException, IOException;

    protected abstract void form(HttpServletRequest request, HttpServletResponse response, Long id)
            throws SQLException, ServletException, IOException;

    protected abstract void delete(HttpServletRequest request, HttpServletResponse response, long id)
            throws SQLException, ServletException, IOException;
}
