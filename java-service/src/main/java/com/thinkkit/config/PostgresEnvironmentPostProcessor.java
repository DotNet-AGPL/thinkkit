package com.thinkkit.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.Ordered;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ScriptUtils;

import java.sql.Connection;
import java.sql.DriverManager;

/**
 * PostgreSQL 启动引导：首次启动自动执行 {@code db/init-pg.sql} 建表 + 灌种子。
 *
 * <p>与 {@link SqliteEnvironmentPostProcessor} 对称：</p>
 * <ul>
 *   <li>只在数据源 URL 为 {@code jdbc:postgresql:} 时生效；</li>
 *   <li>用 EnvironmentPostProcessor，保证在 Bean 的 {@code @PostConstruct} 之前完成建库；</li>
 *   <li>幂等：仅在 {@code sys_user} 表不存在时执行初始化脚本。</li>
 * </ul>
 */
public class PostgresEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String INIT_SCRIPT = "db/init-pg.sql";
    private static final String URL_KEY = "spring.datasource.dynamic.datasource.master.url";
    private static final String USERNAME_KEY = "spring.datasource.dynamic.datasource.master.username";
    private static final String PASSWORD_KEY = "spring.datasource.dynamic.datasource.master.password";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        var url = environment.getProperty(URL_KEY);
        if (url == null || !url.startsWith("jdbc:postgresql:")) {
            return;
        }

        var username = environment.getProperty(USERNAME_KEY, "postgres");
        var password = environment.getProperty(PASSWORD_KEY, "");

        try (Connection connection = DriverManager.getConnection(url, username, password)) {
            if (!tableExists(connection, "sys_user")) {
                System.out.println("[postgres] 首次启动，执行初始化脚本 " + INIT_SCRIPT);
                ScriptUtils.executeSqlScript(connection, new ClassPathResource(INIT_SCRIPT));
                System.out.println("[postgres] 初始化完成");
            }
        } catch (Exception ex) {
            throw new IllegalStateException("PostgreSQL 初始化失败：" + url, ex);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 21;
    }

    private static boolean tableExists(Connection connection, String table) throws Exception {
        try (var ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM information_schema.tables "
                        + "WHERE table_schema = current_schema() AND table_name = ?")) {
            ps.setString(1, table);
            try (var rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }
}
