namespace Domain.Data;

/// <summary>
/// 数据管理（表浏览 + SQL 操作台）固定策略。
/// <para>刻意不提供配置开关：写能力只由权限码 <c>sys:data:write</c> 控制，其余规则一律写死。</para>
/// <para>放开写操作等于开放全库直连，所以单语句、强制 WHERE、写前备份、全量审计、DDL 拒绝都不做开关。</para>
/// </summary>
public static class DataAdminConstants
{
    /// <summary>单次查询最大返回行数（超出即截断并提示补 LIMIT/WHERE）</summary>
    public const int MaxRows = 1000;

    /// <summary>表浏览分页大小上限</summary>
    public const int PageSizeMax = 500;

    /// <summary>表浏览默认分页大小</summary>
    public const int PageSizeDefault = 50;

    /// <summary>单条语句超时（秒）</summary>
    public const int CommandTimeoutSeconds = 30;

    /// <summary>写前备份保留份数</summary>
    public const int MaxBackups = 10;

    /// <summary>单元格展示最大长度（BLOB 只显示长度）</summary>
    public const int MaxCellLength = 200;

    /// <summary>审计日志保存的 SQL 最大长度</summary>
    public const int MaxSqlLength = 4000;

    /// <summary>备份子目录名（相对数据库文件所在目录）</summary>
    public const string BackupFolderName = "backups";

    /// <summary>备份文件名前缀</summary>
    public const string BackupFilePrefix = "data-admin-";

    /// <summary>敏感列掩码</summary>
    public const string Mask = "******";

    /// <summary>
    /// 需要脱敏的列名（比较时忽略大小写与 <c>_</c> / <c>-</c>，因此 <c>PasswordHash</c> 与
    /// <c>password_hash</c> 等价）。跨表统一处理——宁可多遮。
    /// <para>覆盖用户密码散列、AI 通道 Key、登录令牌、Identity 安全戳。</para>
    /// </summary>
    public static readonly IReadOnlySet<string> MaskedColumns = new HashSet<string>(StringComparer.OrdinalIgnoreCase)
    {
        "password", "passwordhash", "apikey", "secret", "token", "securitystamp"
    };
}
