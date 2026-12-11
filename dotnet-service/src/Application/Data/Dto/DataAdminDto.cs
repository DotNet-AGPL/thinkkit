using PolyType;

namespace Application.Data.Dto;

/// <summary>数据管理 - 请求对象</summary>
[GenerateShape]
public partial class DataAdminDto
{
    /// <summary>SQL 查询</summary>
    [GenerateShape]
    public partial class Query
    {
        /// <summary>SQL 语句</summary>
        public string Sql { get; set; } = string.Empty;
    }

    /// <summary>SQL 写操作（UPDATE / DELETE / INSERT）</summary>
    [GenerateShape]
    public partial class Execute
    {
        /// <summary>SQL 语句</summary>
        public string Sql { get; set; } = string.Empty;

        /// <summary>二次确认文本：UPDATE 填表名，DELETE 填 DELETE</summary>
        public string? Confirm { get; set; }
    }
}
