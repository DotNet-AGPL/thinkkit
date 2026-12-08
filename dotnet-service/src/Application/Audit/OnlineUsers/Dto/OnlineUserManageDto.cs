using PolyType;

namespace Application.Audit.OnlineUsers.Dto;

/// <summary>在线用户管理页 - 入参 DTO</summary>
[GenerateShape]
public partial class OnlineUserManageDto
{
    /// <summary>在线用户查询请求</summary>
    [GenerateShape]
    public partial class QueryDto
    {
        public string? Username { get; set; }
        public string? Phone { get; set; }
        public string? Code { get; set; }
        public string? DeviceType { get; set; }
        public string? LoginIp { get; set; }
        public int PageNum { get; set; } = 1;
        public int PageSize { get; set; } = 10;
    }
}
