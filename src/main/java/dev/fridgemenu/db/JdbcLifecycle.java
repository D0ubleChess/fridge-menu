package dev.fridgemenu.db;

import com.mysql.cj.jdbc.AbandonedConnectionCleanupThread;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class JdbcLifecycle implements ServletContextListener {
    @Override
    public void contextDestroyed(ServletContextEvent event) {
        // 驱动随 WAR 加载，应用卸载时释放它的清理线程。
        AbandonedConnectionCleanupThread.checkedShutdown();
    }
}
