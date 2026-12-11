package com.thinkkit.sysModule.sysData.domain;

import java.util.Locale;

/**
 * 结果集脱敏与单元格截断。
 */
public final class DataMasker {

    private DataMasker() {
    }

    /**
     * 列名是否敏感（密码 / Key / 令牌 / 安全戳）。
     */
    public static boolean isSensitive(String columnName) {
        if (columnName == null || columnName.isBlank()) {
            return false;
        }

        var lower = columnName.toLowerCase(Locale.ROOT);
        if (DataAdminConstants.MASKED_COLUMNS.contains(lower)) {
            return true;
        }

        // 归一化：忽略下划线/短横线（PasswordHash == password_hash）
        var normalized = lower.replace("_", "").replace("-", "");
        return DataAdminConstants.MASKED_COLUMNS.contains(normalized);
    }

    /**
     * 生成展示值：敏感列返回掩码；BLOB 只显示长度；超长文本截断。
     */
    public static String display(String columnName, Object value) {
        if (value == null) {
            return null;
        }

        if (isSensitive(columnName)) {
            return DataAdminConstants.MASK;
        }

        if (value instanceof byte[] bytes) {
            return "<BLOB " + bytes.length + " bytes>";
        }

        var text = String.valueOf(value);
        if (text.length() > DataAdminConstants.MAX_CELL_LENGTH) {
            return text.substring(0, DataAdminConstants.MAX_CELL_LENGTH) + "…";
        }

        return text;
    }
}
