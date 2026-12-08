using System.Text.Json;
using Application.BI.BiReports.Services;
using Domain.BI.Aggregates.BiReportAggregate;

namespace UnitTest;

/// <summary>
/// BI 报表 SQL 构造：自定义 SQL 优先、字段/聚合/分组、参数过滤转义、分页大小夹紧。
/// </summary>
public class BiReportQueryBuilderTests
{
    private static readonly JsonSerializerOptions JsonOptions = new(JsonSerializerDefaults.Web);
    private static readonly BiReportQueryBuilder Builder = new();

    [Fact]
    public void 自定义SQL_原样返回()
    {
        var report = new BiReport { QuerySql = "SELECT 1", TableName = "ignored" };

        var sql = Builder.BuildQuerySql(report, new Dictionary<string, object?>());

        Assert.Equal("SELECT 1", sql);
    }

    [Fact]
    public void 字段配置_生成聚合与别名并跳过隐藏字段()
    {
        var fields = new[]
        {
            new BiReportFieldConfig { FieldName = "id", AggregateFunction = "COUNT", Alias = "cnt" },
            new BiReportFieldConfig { FieldName = "secret", IsDisplay = false }
        };

        var report = new BiReport
        {
            TableName = "notice",
            QueryFields = JsonSerializer.Serialize(fields, JsonOptions),
            QueryGroupBy = "notice_type"
        };

        var sql = Builder.BuildQuerySql(report, new Dictionary<string, object?>());

        Assert.Contains("SELECT COUNT(id) AS cnt FROM notice", sql);
        Assert.DoesNotContain("secret", sql);
        Assert.Contains("GROUP BY notice_type", sql);
    }

    [Fact]
    public void 参数过滤_单引号被转义()
    {
        var paramConfigs = new[]
        {
            new BiReportFilterConfig { ParamKey = "kw", TableName = "t", ColumnName = "name", Operator = "LIKE" }
        };
        var report = new BiReport
        {
            TableName = "t",
            QueryParams = JsonSerializer.Serialize(paramConfigs, JsonOptions)
        };

        var sql = Builder.BuildQuerySql(report, new Dictionary<string, object?> { ["kw"] = "O'Brien" });

        Assert.Contains("t.name LIKE '%O''Brien%'", sql);
    }

    [Fact]
    public void 分页大小_按最大与默认值夹紧()
    {
        var report = new BiReport { MaxPageSize = 100, PageSize = 20 };

        Assert.Equal(100, BiReportQueryBuilder.GetValidPageSize(report, 500));
        Assert.Equal(20, BiReportQueryBuilder.GetValidPageSize(report, 0));
        Assert.Equal(10, BiReportQueryBuilder.GetValidPageSize(report, 10));
    }

    [Fact]
    public void 动态排序_生成ORDER_BY()
    {
        var report = new BiReport { TableName = "t" };
        var sorts = new List<Application.BI.BiReports.Dto.BiReportViewDto.ExecuteDto.SortDto>
        {
            new() { FieldName = "id", OrderDirection = "DESC" }
        };

        var sql = Builder.BuildQuerySql(report, new Dictionary<string, object?>(), null, sorts);

        Assert.Contains("ORDER BY", sql);
        Assert.Contains("DESC", sql);
    }
}
