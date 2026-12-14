package com.thinkkit.sysModule.sysData.infrastructure.persistence;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysData.domain.DataAdminConstants;
import com.thinkkit.sysModule.sysData.domain.DataMasker;
import com.thinkkit.sysModule.sysData.domain.DataModels.SqlExecuteRequest;
import com.thinkkit.sysModule.sysData.domain.DataModels.SqlExecution;
import com.thinkkit.sysModule.sysData.domain.DataQueryLog;
import com.thinkkit.sysModule.sysData.domain.DataQueryLogRepository;
import com.thinkkit.sysModule.sysData.domain.SqlAnalysis;
import com.thinkkit.sysModule.sysData.domain.SqlGuard;
import com.thinkkit.sysModule.sysData.domain.SqlStatementKind;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import javax.sql.DataSource;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.ResultSetMetaData;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQL 操作台执行器（查询 / 增删改 + 审计）。
 * <p>固定策略：单语句、UPDATE/DELETE 必须带 WHERE、DDL 拒绝、写前自动备份、超时 30s、行数上限 1000。</p>
 * <p>写操作与审计日志同一事务提交；失败回滚后补一条失败日志（不掩盖原始错误）。</p>
 */
@Slf4j
@Service
public class SqlConsoleExecutor {

    private static final DateTimeFormatter BACKUP_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMddHHmmssSSS");

    private final JdbcTemplate jdbcTemplate;

    private final DataSource dataSource;

    private final DataQueryLogRepository logRepository;

    private final DataIntrospector introspector;

    private final TransactionTemplate transactionTemplate;

    public SqlConsoleExecutor(
            JdbcTemplate jdbcTemplate,
            DataSource dataSource,
            DataQueryLogRepository logRepository,
            DataIntrospector introspector,
            PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.dataSource = dataSource;
        this.logRepository = logRepository;
        this.introspector = introspector;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    /**
     * 执行一条 SQL（校验 → 备份 → 执行 → 审计）。
     */
    public SqlExecution execute(SqlExecuteRequest request) {
        requireSqlite();

        var analysis = SqlGuard.validate(request.sql());

        if (analysis.isDml() && !request.allowDml()) {
            throw new BusinessException(403, "当前入口只允许查询，写操作请使用执行接口");
        }

        var isScd2 = analysis.tables().stream().anyMatch(introspector::isScd2);

        if (analysis.isDml() && isScd2) {
            log.warn("数据管理：直接写拉链表 {}（操作人 {}），版本链可能被绕过",
                    analysis.tables(), request.operatorCode());
        }

        return analysis.isDml()
                ? executeDml(request, analysis, isScd2)
                : executeQuery(request, analysis, isScd2);
    }

    /**
     * 数据管理模块当前只实现了 SQLite 的自省 / 备份；其它数据库直接给出明确提示，
     * 避免在 PostgreSQL 等库上执行写操作却没有备份。
     */
    private void requireSqlite() {
        try (var connection = dataSource.getConnection()) {
            var product = connection.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase(Locale.ROOT).contains("sqlite")) {
                throw new BusinessException(400, "数据管理当前仅支持 SQLite 数据库");
            }
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(500, "读取数据库类型失败：" + ex.getMessage());
        }
    }

    // ==================== 查询 ====================

    private SqlExecution executeQuery(SqlExecuteRequest request, SqlAnalysis analysis, boolean isScd2) {
        var startedAt = System.currentTimeMillis();

        try {
            var result = jdbcTemplate.query(connection -> {
                var statement = connection.prepareStatement(request.sql());
                statement.setQueryTimeout(DataAdminConstants.COMMAND_TIMEOUT_SECONDS);
                return statement;
            }, rs -> {
                var meta = rs.getMetaData();
                var columns = readColumnLabels(meta);
                var rows = new ArrayList<Map<String, String>>();
                var truncated = false;

                while (rs.next()) {
                    if (rows.size() >= DataAdminConstants.MAX_ROWS) {
                        truncated = true;
                        break;
                    }
                    var row = new LinkedHashMap<String, String>(columns.size());
                    for (var i = 1; i <= columns.size(); i++) {
                        var name = columns.get(i - 1);
                        row.put(name, DataMasker.display(name, rs.getObject(i)));
                    }
                    rows.add(row);
                }

                return new QueryResult(columns, rows, truncated);
            });

            var duration = System.currentTimeMillis() - startedAt;
            writeLog(buildLog(analysis, request, true, result.rows().size(), duration, null, isScd2));

            return new SqlExecution(
                    SqlStatementKind.QUERY,
                    analysis.primaryKeyword(),
                    result.columns(),
                    result.rows(),
                    result.rows().size(),
                    duration,
                    result.truncated(),
                    isScd2,
                    null);
        } catch (Exception ex) {
            var duration = System.currentTimeMillis() - startedAt;
            log.error("数据管理查询失败：{}", request.sql(), ex);
            writeLog(buildLog(analysis, request, false, 0, duration, truncate(ex.getMessage(), 900), isScd2));

            if (ex instanceof BusinessException businessException) {
                throw businessException;
            }
            throw new BusinessException(400, "查询失败：" + ex.getMessage());
        }
    }

    // ==================== 写操作 ====================

    private SqlExecution executeDml(SqlExecuteRequest request, SqlAnalysis analysis, boolean isScd2) {
        // 备份必须在事务之外执行（VACUUM 不能跑在事务里）
        var backupFile = backup();

        var startedAt = System.currentTimeMillis();

        try {
            var affectedRows = transactionTemplate.execute(status -> {
                var affected = jdbcTemplate.update(request.sql());
                var log = buildLog(analysis, request, true, affected,
                        System.currentTimeMillis() - startedAt, null, isScd2);
                logRepository.insert(log);
                return affected;
            });

            var duration = System.currentTimeMillis() - startedAt;
            var affected = affectedRows == null ? 0 : affectedRows;

            log.info("数据管理写操作：{} {} 影响 {} 行，操作人 {}，备份 {}",
                    analysis.primaryKeyword(), analysis.tables(), affected, request.operatorCode(), backupFile);

            return new SqlExecution(
                    SqlStatementKind.DML,
                    analysis.primaryKeyword(),
                    List.of(),
                    List.of(),
                    affected,
                    duration,
                    false,
                    isScd2,
                    backupFile);
        } catch (Exception ex) {
            var duration = System.currentTimeMillis() - startedAt;
            log.error("数据管理写操作失败：{}", request.sql(), ex);

            writeLog(buildLog(analysis, request, false, 0, duration, truncate(ex.getMessage(), 900), isScd2));

            if (ex instanceof BusinessException businessException) {
                throw businessException;
            }
            throw new BusinessException(400, "执行失败：" + ex.getMessage());
        }
    }

    // ==================== 备份 ====================

    private String backup() {
        var databasePath = resolveDatabasePath();
        if (databasePath == null) {
            return null;
        }

        var directory = Paths.get(databasePath).getParent().resolve(DataAdminConstants.BACKUP_FOLDER_NAME);
        var fileName = DataAdminConstants.BACKUP_FILE_PREFIX
                + LocalDateTime.now().format(BACKUP_TIME_FORMAT) + ".db";
        var filePath = directory.resolve(fileName);

        try {
            Files.createDirectories(directory);
            try (var connection = dataSource.getConnection();
                 var statement = connection.prepareStatement("VACUUM INTO ?")) {
                statement.setString(1, filePath.toString());
                statement.execute();
            }
        } catch (Exception ex) {
            throw new BusinessException(500, "写操作前自动备份失败，已取消执行：" + ex.getMessage());
        }

        cleanupBackups(directory);
        return fileName;
    }

    private String resolveDatabasePath() {
        try (var connection = dataSource.getConnection()) {
            var url = connection.getMetaData().getURL();
            if (url == null || !url.startsWith("jdbc:sqlite:")) {
                return null;
            }

            var path = url.substring("jdbc:sqlite:".length());
            var queryIndex = path.indexOf('?');
            if (queryIndex >= 0) {
                path = path.substring(0, queryIndex);
            }

            if (path.isBlank() || ":memory:".equals(path)) {
                return null;
            }

            return Paths.get(path).toAbsolutePath().normalize().toString();
        } catch (Exception ex) {
            log.warn("解析 SQLite 数据库路径失败，跳过备份：{}", ex.getMessage());
            return null;
        }
    }

    private static void cleanupBackups(Path directory) {
        try (var files = Files.list(directory)) {
            var expired = files
                    .filter(path -> path.getFileName().toString()
                            .startsWith(DataAdminConstants.BACKUP_FILE_PREFIX))
                    .sorted(Comparator.comparingLong(SqlConsoleExecutor::lastModified).reversed())
                    .skip(DataAdminConstants.MAX_BACKUPS)
                    .toList();

            for (var file : expired) {
                Files.deleteIfExists(file);
            }
        } catch (Exception ex) {
            // 清理失败不影响主流程
            log.debug("清理数据管理备份失败：{}", ex.getMessage());
        }
    }

    private static long lastModified(Path path) {
        try {
            return Files.getLastModifiedTime(path).toMillis();
        } catch (Exception ex) {
            return 0L;
        }
    }

    // ==================== 辅助 ====================

    private DataQueryLog buildLog(SqlAnalysis analysis, SqlExecuteRequest request, boolean success,
                                  int affectedRows, long durationMs, String error, boolean isScd2) {
        return new DataQueryLog()
                .setOperatorCode(request.operatorCode())
                .setOperatorName(request.operatorName())
                .setSqlText(truncate(request.sql(), DataAdminConstants.MAX_SQL_LENGTH))
                .setStatementType(analysis.primaryKeyword())
                .setTargetTable(analysis.tables().isEmpty() ? null : analysis.tables().getFirst())
                .setAffectedRows(affectedRows)
                .setDurationMs(durationMs)
                .setSuccess(success)
                .setErrorMessage(error)
                .setIpAddress(request.ipAddress())
                .setIsScd2Table(isScd2);
    }

    private void writeLog(DataQueryLog queryLog) {
        try {
            logRepository.insert(queryLog);
        } catch (Exception ex) {
            log.error("写入数据管理审计日志失败", ex);
        }
    }

    private static List<String> readColumnLabels(ResultSetMetaData meta) throws java.sql.SQLException {
        var columns = new ArrayList<String>(meta.getColumnCount());
        for (var i = 1; i <= meta.getColumnCount(); i++) {
            columns.add(meta.getColumnLabel(i));
        }
        return columns;
    }

    private static String truncate(String value, int maxLength) {
        if (value == null || value.length() <= maxLength) {
            return value;
        }
        return value.substring(0, maxLength);
    }

    private record QueryResult(List<String> columns, List<Map<String, String>> rows, boolean truncated) {
    }
}
