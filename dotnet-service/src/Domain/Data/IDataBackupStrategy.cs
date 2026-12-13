namespace Domain.Data;

/// <summary>
/// 写操作前的自动备份（按数据库提供程序实现）。
/// <para>固定策略：写前必须备份；备份失败即中止执行（不做开关）。</para>
/// <para>SQLite：整库 <c>VACUUM INTO</c> 文件备份；PostgreSQL：写前把目标表快照到独立 schema。</para>
/// </summary>
public interface IDataBackupStrategy
{
    /// <summary>
    /// 备份本次语句将写入的表，返回备份标识（写入执行结果与审计；无备份时返回 null）。
    /// </summary>
    /// <param name="tables">本次语句涉及的表名（来自 SQL 静态分析，可能为空）</param>
    /// <param name="cancellationToken">取消令牌</param>
    Task<string?> BackupAsync(IReadOnlyList<string> tables, CancellationToken cancellationToken = default);
}
