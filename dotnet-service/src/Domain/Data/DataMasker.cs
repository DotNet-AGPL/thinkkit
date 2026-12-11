namespace Domain.Data;

/// <summary>结果集脱敏与单元格截断</summary>
public static class DataMasker
{
    /// <summary>列名是否敏感（密码 / Key / 令牌 / 安全戳）</summary>
    public static bool IsSensitive(string columnName)
    {
        if (string.IsNullOrWhiteSpace(columnName))
            return false;

        if (DataAdminConstants.MaskedColumns.Contains(columnName))
            return true;

        // 归一化：忽略下划线/短横线与大小写（PasswordHash == password_hash）
        var normalized = columnName.Replace("_", string.Empty).Replace("-", string.Empty);
        return DataAdminConstants.MaskedColumns.Contains(normalized);
    }

    /// <summary>
    /// 生成展示值：敏感列返回掩码；BLOB 只显示长度；超长文本截断。
    /// </summary>
    /// <param name="columnName">列名</param>
    /// <param name="value">原始值</param>
    /// <param name="truncate">是否截断超长文本（导出时传 false 保留全文）</param>
    public static object? Display(string columnName, object? value, bool truncate = true)
    {
        if (value is null || value is DBNull)
            return null;

        if (IsSensitive(columnName))
            return DataAdminConstants.Mask;

        if (value is byte[] bytes)
            return $"<BLOB {bytes.Length} bytes>";

        if (value is ReadOnlyMemory<byte> memory)
            return $"<BLOB {memory.Length} bytes>";

        if (!truncate)
            return value;

        if (value is string text && text.Length > DataAdminConstants.MaxCellLength)
            return text[..DataAdminConstants.MaxCellLength] + "…";

        return value;
    }
}
