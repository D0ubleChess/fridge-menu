package dev.fridgemenu.db;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import com.mysql.cj.jdbc.MysqlDataSource;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionTrackingMode;
import jakarta.servlet.annotation.WebListener;

import javax.sql.DataSource;
import java.sql.SQLException;
import java.util.Set;

@WebListener
public class JdbcLifecycle implements ServletContextListener {
    @Override
    public void contextInitialized(ServletContextEvent event) {
        MysqlDataSource source = new MysqlDataSource();
        source.setURL(requiredSetting("JDBC_URL"));
        source.setUser(requiredSetting("DB_USER"));
        source.setPassword(requiredSetting("DB_PASSWORD"));
        ServletContext context = event.getServletContext();
        context.setAttribute(DataSource.class.getName(), source);
        context.setSessionTrackingModes(Set.of(SessionTrackingMode.COOKIE));
        context.getSessionCookieConfig().setHttpOnly(true);
        context.getSessionCookieConfig().setAttribute("SameSite", "Lax");
        try {
            boolean ready = new AdminAccounts(source).initialize(
                    System.getenv("ADMIN_USERNAME"), System.getenv("ADMIN_PASSWORD"));
            context.setAttribute("adminConfigured", ready);
        } catch (SQLException exception) {
            context.log("管理员初始化失败，请检查数据库表和连接配置", exception);
        }
    }

    private static String requiredSetting(String name) {
        String value = System.getenv(name);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException("缺少环境变量 " + name);
        }
        return value;
    }

    public static DataSource dataSource(ServletContext context) {
        return (DataSource) context.getAttribute(DataSource.class.getName());
    }

    @Override
    public void contextDestroyed(ServletContextEvent event) {
        // 驱动随 WAR 加载，应用卸载时释放它的清理线程。
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
