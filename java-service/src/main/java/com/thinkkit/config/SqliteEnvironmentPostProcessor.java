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
 * SQLite 启动引导：在 Spring 容器创建任何 Bean 之前完成建库/灌种子。
 * <p>用 EnvironmentPostProcessor 而不是 main()/ApplicationRunner：</p>
 * <ul>
 *   <li>{@code @SpringBootTest} 不经过 main()，但会经过 EnvironmentPostProcessor；</li>
 *   <li>必须先于 Bean 的 {@code @PostConstruct}（如 TokenBlacklistService 会查登录历史表）。</li>
 * </ul>
 * <p>只在数据源 URL 为 {@code jdbc:sqlite:} 时生效。</p>
 */
public class SqliteEnvironmentPostProcessor implements EnvironmentPostProcessor, Ordered {

    private static final String INIT_SCRIPT = "db/init.sql";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment environment, SpringApplication application) {
        var url = environment.getProperty("spring.datasource.dynamic.datasource.master.url");
        if (url == null || !url.startsWith("jdbc:sqlite:")) {
            return;
        }

        var path = url.substring("jdbc:sqlite:".length());
        var queryIndex = path.indexOf('?');
        if (queryIndex >= 0) {
            path = path.substring(0, queryIndex);
        }

        // 测试环境每次启动前清空测试库，避免历史数据干扰
        var activeProfiles = String.join(",", environment.getActiveProfiles());
        if (activeProfiles.contains("test")) {
            for (var suffix : new String[]{"", "-wal", "-shm"}) {
                var old = new java.io.File(path + suffix);
                if (old.exists() && !old.delete()) {
                    System.out.println("[sqlite] 无法删除旧测试库：" + old.getAbsolutePath());
                }
            }
        }

        var parent = new java.io.File(path).getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) {
            throw new IllegalStateException("无法创建 SQLite 数据目录：" + parent.getAbsolutePath());
        }

        try (Connection connection = DriverManager.getConnection(url)) {
            if (!tableExists(connection, "sys_user")) {
                System.out.println("[sqlite] 首次启动，执行初始化脚本 " + INIT_SCRIPT + " -> " + path);
                ScriptUtils.executeSqlScript(connection, new ClassPathResource(INIT_SCRIPT));
                System.out.println("[sqlite] 初始化完成，表数=" + countTables(connection));
            }
        } catch (Exception ex) {
            throw new IllegalStateException("SQLite 初始化失败：" + path, ex);
        }
    }

    @Override
    public int getOrder() {
        return Ordered.HIGHEST_PRECEDENCE + 20;
    }

    private static boolean tableExists(Connection connection, String table) throws Exception {
        try (var ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name = ?")) {
            ps.setString(1, table);
            try (var rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    private static long countTables(Connection connection) throws Exception {
        try (var ps = connection.prepareStatement(
                "SELECT COUNT(*) FROM sqlite_master WHERE type = 'table' AND name NOT LIKE 'sqlite_%'");
             var rs = ps.executeQuery()) {
            return rs.next() ? rs.getLong(1) : 0;
        }
    }
}
