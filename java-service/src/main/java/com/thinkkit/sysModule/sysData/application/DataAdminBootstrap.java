package com.thinkkit.sysModule.sysData.application;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 数据管理启动引导：
 * <ol>
 *   <li>幂等补建 {@code sys_data_query_log}（init.sql 只在建库时执行，老库不会自动加表）；</li>
 *   <li>物理删除已下线菜单（测试 / 文件上传测试），连历史版本与角色授权引用一起清掉。</li>
 * </ol>
 */
@Slf4j
@Component
@Order(50)
@RequiredArgsConstructor
public class DataAdminBootstrap implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;

    @Override
    public void run(ApplicationArguments args) {
        ensureSchema();
        removeObsoleteMenus();
    }

    private void ensureSchema() {
        try {
            jdbcTemplate.execute("""
                    CREATE TABLE IF NOT EXISTS sys_data_query_log (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        operator_code TEXT DEFAULT NULL,
                        operator_name TEXT DEFAULT NULL,
                        sql_text TEXT DEFAULT NULL,
                        statement_type TEXT DEFAULT NULL,
                        target_table TEXT DEFAULT NULL,
                        affected_rows INTEGER DEFAULT 0,
                        duration_ms INTEGER DEFAULT 0,
                        success INTEGER DEFAULT 0,
                        error_message TEXT DEFAULT NULL,
                        ip_address TEXT DEFAULT NULL,
                        is_scd2_table INTEGER DEFAULT 0,
                        code TEXT DEFAULT NULL,
                        create_time TEXT DEFAULT NULL,
                        update_time TEXT DEFAULT NULL,
                        deleted INTEGER DEFAULT 0,
                        create_by_code TEXT DEFAULT NULL,
                        update_by_code TEXT DEFAULT NULL,
                        uid TEXT DEFAULT NULL,
                        valid_from TEXT DEFAULT NULL,
                        valid_to TEXT DEFAULT NULL,
                        remark TEXT DEFAULT NULL
                    )
                    """);

            jdbcTemplate.execute(
                    "CREATE UNIQUE INDEX IF NOT EXISTS ux_sys_data_query_log_uid_open ON sys_data_query_log (uid) WHERE valid_to IS NULL");
            jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS ix_sys_data_query_log_create_time ON sys_data_query_log (create_time)");
            jdbcTemplate.execute(
                    "CREATE INDEX IF NOT EXISTS ix_sys_data_query_log_operator ON sys_data_query_log (operator_code)");
        } catch (Exception ex) {
            log.error("数据管理日志表初始化失败（不影响启动）：{}", ex.getMessage());
        }
    }

    private void removeObsoleteMenus() {
        try {
            var roleMenuCount = jdbcTemplate.update(
                    "DELETE FROM sys_role_menu WHERE menu_code IN ('TEST','TEST_UPLOAD')");
            var menuCount = jdbcTemplate.update(
                    "DELETE FROM sys_menus WHERE code IN ('TEST','TEST_UPLOAD')");

            if (roleMenuCount + menuCount > 0) {
                log.info("已清理下线菜单：角色引用 {} 条，菜单 {} 条", roleMenuCount, menuCount);
            }
        } catch (Exception ex) {
            log.error("清理下线菜单失败（不影响启动）：{}", ex.getMessage());
        }
    }
}
