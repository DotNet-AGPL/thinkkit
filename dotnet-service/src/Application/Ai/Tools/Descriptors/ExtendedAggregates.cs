using System.Linq.Expressions;
using Application.Ai.Tools;
using Domain.Audit.Aggregates.OperationLogAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Identity.Aggregates.UserAggregate;

namespace Application.Ai.Tools.Descriptors;

/// <summary>用户</summary>
public sealed class UserQuery(IUserRepository repository) : AggregateQueryBase<User>
{
    public override string Name => "user";

    public override string Description =>
        "查询用户。字段：code/userName/nickname/phoneNumber/email/status/isAdmin/lastLoginTime/createTime。" +
        "过滤：code、userName、nickname、phoneNumber、email（文本），lastLoginTime/createTime（From/To 后缀），status/gender（枚举）、isAdmin（布尔）。";

    protected override IQueryable<User> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<User, object?>> Projectors { get; } =
        new Dictionary<string, Func<User, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["userName"] = x => x.UserName,
            ["nickname"] = x => x.Nickname,
            ["phoneNumber"] = x => x.PhoneNumber,
            ["email"] = x => x.Email,
            ["status"] = x => x.Status.ToString(),
            ["isAdmin"] = x => x.IsAdmin,
            ["lastLoginTime"] = x => x.LastLoginTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<User, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<User, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["userName"] = x => x.UserName,
            ["nickname"] = x => x.Nickname,
            ["phoneNumber"] = x => x.PhoneNumber,
            ["email"] = x => x.Email
        };

    protected override IReadOnlyDictionary<string, Expression<Func<User, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<User, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["lastLoginTime"] = x => x.LastLoginTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<User, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<User, int?>>>(StringComparer.OrdinalIgnoreCase);

    protected override IReadOnlyDictionary<string, IFieldFilter<User>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<User>>(StringComparer.OrdinalIgnoreCase)
        {
            ["status"] = new EnumFilter<User, User.StatusEnum>(x => x.Status),
            ["gender"] = new EnumFilter<User, User.GenderEnum>(x => x.Gender),
            ["isAdmin"] = new BoolFilter<User>(x => x.IsAdmin)
        };

    protected override string[] DefaultFields { get; } = ["code", "userName", "nickname", "phoneNumber", "status", "isAdmin"];
}

/// <summary>登录历史</summary>
public sealed class LoginHistoryQuery(IUserLoginHistoryRepository repository) : AggregateQueryBase<UserLoginHistory>
{
    public override string Name => "login_history";

    public override string Description =>
        "查询登录历史。字段：userCode/username/ipAddress/location/browser/os/deviceType/loginStatus/loginTime/logoutTime/createTime。" +
        "过滤：userCode、username、ipAddress、browser、os（文本），loginTime/logoutTime/createTime（From/To 后缀），deviceType/loginStatus（枚举）。";

    protected override IQueryable<UserLoginHistory> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<UserLoginHistory, object?>> Projectors { get; } =
        new Dictionary<string, Func<UserLoginHistory, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["userCode"] = x => x.UserCode,
            ["username"] = x => x.Username,
            ["ipAddress"] = x => x.IpAddress,
            ["location"] = x => x.Location,
            ["browser"] = x => x.Browser,
            ["os"] = x => x.Os,
            ["deviceType"] = x => x.DeviceType.ToString(),
            ["loginStatus"] = x => x.LoginStatus.ToString(),
            ["loginTime"] = x => x.LoginTime,
            ["logoutTime"] = x => x.LogoutTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["userCode"] = x => x.UserCode,
            ["username"] = x => x.Username,
            ["ipAddress"] = x => x.IpAddress,
            ["browser"] = x => x.Browser,
            ["os"] = x => x.Os
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["loginTime"] = x => x.LoginTime,
            ["logoutTime"] = x => x.LogoutTime,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, int?>>>(StringComparer.OrdinalIgnoreCase);

    protected override IReadOnlyDictionary<string, IFieldFilter<UserLoginHistory>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<UserLoginHistory>>(StringComparer.OrdinalIgnoreCase)
        {
            ["deviceType"] = new EnumFilter<UserLoginHistory, UserLoginHistory.DeviceTypeEnum>(x => x.DeviceType),
            ["loginStatus"] = new EnumFilter<UserLoginHistory, UserLoginHistory.LoginStatusEnum>(x => x.LoginStatus)
        };

    protected override string[] DefaultFields { get; } = ["userCode", "username", "ipAddress", "loginTime", "logoutTime"];
}

/// <summary>在线用户（登录历史中仍有效的会话）</summary>
public sealed class OnlineUserQuery(IUserLoginHistoryRepository repository) : AggregateQueryBase<UserLoginHistory>
{
    public override string Name => "online_user";

    public override string Description =>
        "查询当前在线用户（未登出且登录成功）。字段与 login_history 相同。过滤：userCode/username/ipAddress（文本），loginTime（From/To 后缀），deviceType（枚举）。" +
        "注意：按登录会话计数，同一用户可能有多条；统计人数请用 distinct=true 且 fields=[\"userCode\"]，或 groupBy=userCode。";

    /// <inheritdoc />
    protected override string? Note =>
        "本聚合是「登录会话」而非人数：同一用户可能有多条未登出会话；统计人数请 distinct=true + fields=[\"userCode\"] 或 groupBy=userCode。";

    protected override IQueryable<UserLoginHistory> Source()
        => repository.GetQueryable().Where(x => x.LogoutTime == null && x.LoginStatus == UserLoginHistory.LoginStatusEnum.SUCCESS);

    protected override IReadOnlyDictionary<string, Func<UserLoginHistory, object?>> Projectors { get; } =
        new Dictionary<string, Func<UserLoginHistory, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["userCode"] = x => x.UserCode,
            ["username"] = x => x.Username,
            ["ipAddress"] = x => x.IpAddress,
            ["location"] = x => x.Location,
            ["deviceType"] = x => x.DeviceType.ToString(),
            ["loginTime"] = x => x.LoginTime,
            ["lastAccessTime"] = x => x.LastAccessTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["userCode"] = x => x.UserCode,
            ["username"] = x => x.Username,
            ["ipAddress"] = x => x.IpAddress
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["loginTime"] = x => x.LoginTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<UserLoginHistory, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<UserLoginHistory, int?>>>(StringComparer.OrdinalIgnoreCase);

    protected override IReadOnlyDictionary<string, IFieldFilter<UserLoginHistory>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<UserLoginHistory>>(StringComparer.OrdinalIgnoreCase)
        {
            ["deviceType"] = new EnumFilter<UserLoginHistory, UserLoginHistory.DeviceTypeEnum>(x => x.DeviceType)
        };

    protected override string[] DefaultFields { get; } = ["userCode", "username", "ipAddress", "loginTime"];
}

/// <summary>操作日志</summary>
public sealed class OperationLogQuery(IOperationLogRepository repository) : AggregateQueryBase<OperationLog>
{
    public override string Name => "operation_log";

    public override string Description =>
        "查询操作日志。字段：operationType/operationDesc/targetTable/targetRecordName/operatorName/requestMethod/requestUrl/responseCode/executionTime/ipAddress/createTime。" +
        "过滤：operationType、targetTable、operatorName、requestUrl（文本），createTime（From/To 后缀），responseCode（整数）。";

    protected override IQueryable<OperationLog> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<OperationLog, object?>> Projectors { get; } =
        new Dictionary<string, Func<OperationLog, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["operationType"] = x => x.OperationType,
            ["operationDesc"] = x => x.OperationDesc,
            ["targetTable"] = x => x.TargetTable,
            ["targetRecordName"] = x => x.TargetRecordName,
            ["operatorCode"] = x => x.OperatorCode,
            ["operatorName"] = x => x.OperatorName,
            ["requestMethod"] = x => x.RequestMethod,
            ["requestUrl"] = x => x.RequestUrl,
            ["responseCode"] = x => x.ResponseCode,
            ["executionTime"] = x => x.ExecutionTime,
            ["ipAddress"] = x => x.IpAddress,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<OperationLog, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<OperationLog, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["operationType"] = x => x.OperationType,
            ["targetTable"] = x => x.TargetTable,
            ["operatorCode"] = x => x.OperatorCode,
            ["operatorName"] = x => x.OperatorName,
            ["requestUrl"] = x => x.RequestUrl
        };

    protected override IReadOnlyDictionary<string, Expression<Func<OperationLog, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<OperationLog, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<OperationLog, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<OperationLog, int?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["responseCode"] = x => x.ResponseCode
        };

    protected override IReadOnlyDictionary<string, Func<OperationLog, double>> MetricFields { get; } =
        new Dictionary<string, Func<OperationLog, double>>(StringComparer.OrdinalIgnoreCase)
        {
            ["responseCode"] = x => x.ResponseCode ?? 0
        };

    protected override string[] DefaultFields { get; } = ["operationType", "targetTable", "operatorName", "requestUrl", "responseCode", "createTime"];
}

/// <summary>角色</summary>
public sealed class RoleQuery(IRoleRepository repository) : AggregateQueryBase<Role>
{
    public override string Name => "role";

    public override string Description =>
        "查询角色。字段：code/name/description/status/sort/homeMenuCode/createTime。" +
        "过滤：code、name（文本），sort（整数），status（布尔）。";

    protected override IQueryable<Role> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<Role, object?>> Projectors { get; } =
        new Dictionary<string, Func<Role, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["name"] = x => x.Name,
            ["description"] = x => x.Description,
            ["status"] = x => x.Status,
            ["sort"] = x => x.Sort,
            ["homeMenuCode"] = x => x.HomeMenuCode,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Role, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<Role, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["name"] = x => x.Name
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Role, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<Role, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Role, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<Role, int?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["sort"] = x => x.Sort
        };

    protected override IReadOnlyDictionary<string, IFieldFilter<Role>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<Role>>(StringComparer.OrdinalIgnoreCase)
        {
            ["status"] = new BoolFilter<Role>(x => x.Status)
        };

    protected override string[] DefaultFields { get; } = ["code", "name", "status", "sort"];
}

/// <summary>菜单</summary>
public sealed class MenuQuery(IMenuRepository repository) : AggregateQueryBase<Menu>
{
    public override string Name => "menu";

    public override string Description =>
        "查询菜单与权限码。字段：code/name/parentCode/menuType/sort/path/status/icon/permission/createTime。" +
        "过滤：code、name、path、permission（文本），sort（整数），menuType（枚举）、status（布尔）。";

    protected override IQueryable<Menu> Source() => repository.GetQueryable();

    protected override IReadOnlyDictionary<string, Func<Menu, object?>> Projectors { get; } =
        new Dictionary<string, Func<Menu, object?>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["name"] = x => x.Name,
            ["parentCode"] = x => x.ParentCode,
            ["menuType"] = x => x.MenuType.ToString(),
            ["sort"] = x => x.Sort,
            ["path"] = x => x.Path,
            ["status"] = x => x.Status,
            ["icon"] = x => x.Icon,
            ["permission"] = x => x.Permission,
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Menu, string?>>> TextFilters { get; } =
        new Dictionary<string, Expression<Func<Menu, string?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["code"] = x => x.Code,
            ["name"] = x => x.Name,
            ["path"] = x => x.Path,
            ["permission"] = x => x.Permission,
            ["parentCode"] = x => x.ParentCode
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Menu, DateTime?>>> DateFilters { get; } =
        new Dictionary<string, Expression<Func<Menu, DateTime?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["createTime"] = x => x.CreateTime
        };

    protected override IReadOnlyDictionary<string, Expression<Func<Menu, int?>>> NumberFilters { get; } =
        new Dictionary<string, Expression<Func<Menu, int?>>>(StringComparer.OrdinalIgnoreCase)
        {
            ["sort"] = x => x.Sort
        };

    protected override IReadOnlyDictionary<string, IFieldFilter<Menu>> FieldFilters { get; } =
        new Dictionary<string, IFieldFilter<Menu>>(StringComparer.OrdinalIgnoreCase)
        {
            ["menuType"] = new EnumFilter<Menu, Menu.MenuTypeEnum>(x => x.MenuType),
            ["status"] = new BoolFilter<Menu>(x => x.Status)
        };

    protected override string[] DefaultFields { get; } = ["code", "name", "menuType", "path", "permission"];
}
