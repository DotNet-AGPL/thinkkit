using PolyType;

namespace Application.Audit.LoginHistory.Dto;

/// <summary>登录历史管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class LoginHistoryManageDto
{
    /// <summary>登录历史查询请求</summary>
    [GenerateShape]
    public partial class QueryDto
    {
        public string? UserCode { get; set; }
        public string? Username { get; set; }
        public string? Phone { get; set; }
        public string? LoginStatus { get; set; }
        public string? LoginIp { get; set; }
        public string? DeviceType { get; set; }
        public DateTime? StartTime { get; set; }
        public DateTime? EndTime { get; set; }
        public int PageNum { get; set; } = 1;
        public int PageSize { get; set; } = 10;
    }
}
