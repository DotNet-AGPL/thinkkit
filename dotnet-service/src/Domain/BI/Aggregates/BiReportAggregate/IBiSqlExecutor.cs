using PolyType;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI原生SQL执行器</summary>
public interface IBiSqlExecutor
{
    /// <summary>执行查询（可选分页）</summary>
    Task<BiQueryResult> ExecuteQueryAsync(string sql, Dictionary<string, object?>? parameters, int? pageNum = null, int? pageSize = null);
}

/// <summary>BI查询结果</summary>
[GenerateShape]
public partial class BiQueryResult
{
    /// <summary>数据</summary>
    public List<Dictionary<string, object?>> Data { get; set; } = new();

    /// <summary>总行数</summary>
    public long Total { get; set; }

    /// <summary>执行耗时（毫秒）</summary>
    public long ExecutionTime { get; set; }
}
