namespace Infrastructure.Options;

/// <summary>数据库配置选项（Database 节）；连接串仍从 ConnectionStrings:&lt;Provider&gt; 读取</summary>
public class DatabaseOptions
{
    /// <summary>配置节名称</summary>
    public const string SectionName = "Database";

    /// <summary>数据库提供程序（SQLite/Postgres）</summary>
    public string Provider { get; set; } = "SQLite";
}
