using Domain.Audit.Aggregates.OperationLogAggregate;
using Riok.Mapperly.Abstractions;
using PolyType;

namespace Application.Audit.Operations.Vo;

/// <summary>操作日志管理页 - 视图对象</summary>
[GenerateShape]
public partial class OperationLogManageVo
{
    /// <summary>操作记录（对应前端 OperationLogEntity）</summary>
    [GenerateShape]
    public partial class LogVo
    {
        public long Id { get; set; }
        public string? Code { get; set; }
        public string? OperationType { get; set; }
        public string? OperationDesc { get; set; }
        public string? TargetTable { get; set; }
        public string? TargetRecordId { get; set; }
        public string? TargetRecordName { get; set; }
        public string? RequestMethod { get; set; }
        public string? RequestUrl { get; set; }
        public string? RequestParams { get; set; }
        public string? RequestBody { get; set; }
        public int? ResponseCode { get; set; }
        public string? ResponseMsg { get; set; }
        public long ExecutionTime { get; set; }
        public string? IpAddress { get; set; }
        public string? Location { get; set; }
        public string? UserAgent { get; set; }
        public string? OperatorCode { get; set; }
        public string? OperatorName { get; set; }
        public string? OperatorDeptCode { get; set; }
        public string? OperatorDeptName { get; set; }
        public int ChangeCount { get; set; }
        public string? ConfigTableName { get; set; }
        public string? SqlStatement { get; set; }
        public string? SqlType { get; set; }
        public DateTime CreateTime { get; set; }

        public static LogVo From(OperationLog l) => Mapper.Map(l);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial LogVo Map(OperationLog l);
        }
        #endregion
    }

    /// <summary>操作记录详情（对应前端 OperationLogDetail）</summary>
    [GenerateShape]
    public partial class DetailVo
    {
        public long Id { get; set; }
        public long OperationLogId { get; set; }
        public string? TableName { get; set; }
        public string? RecordId { get; set; }
        public string? FieldName { get; set; }
        public string? FieldDesc { get; set; }
        public string? OldValue { get; set; }
        public string? NewValue { get; set; }
        public int ChangeType { get; set; }
        public string? ColumnName { get; set; }
        public string? DisplayName { get; set; }
        public string? OldValueDisplay { get; set; }
        public string? NewValueDisplay { get; set; }
        public DateTime CreateTime { get; set; }

        public static DetailVo From(OperationLogDetail d) => Mapper.Map(d);

        #region Mapper 内嵌封装（私有，外部感知不到）
        [Mapper(RequiredMappingStrategy = RequiredMappingStrategy.Target)]
        private static partial class Mapper
        {
            public static partial DetailVo Map(OperationLogDetail d);
        }
        #endregion
    }

    /// <summary>操作记录详情响应（含变更详情）</summary>
    [GenerateShape]
    public partial class DetailResponseVo
    {
        public LogVo OperationLog { get; set; } = null!;
        public List<DetailVo> ChangeDetails { get; set; } = new();
    }

    /// <summary>操作类型选项</summary>
    [GenerateShape]
    public partial class TypeOptionVo
    {
        public string Value { get; set; } = string.Empty;
        public string Label { get; set; } = string.Empty;
    }
}
