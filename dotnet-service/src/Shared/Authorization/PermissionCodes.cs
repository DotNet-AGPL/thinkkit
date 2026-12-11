namespace Shared.Authorization;

/// <summary>
/// 功能权限码（RBAC 权限标识）。
/// 约定：页面级用 <c>模块:资源</c>，危险操作用 <c>模块:资源:动作</c>。
/// 与菜单 <c>Menu.Permission</c> 一一对应；角色通过「角色-菜单」授权获得这些码。
/// </summary>
public static class PermissionCodes
{
    // ==================== 页面级 ====================

    /// <summary>用户管理</summary>
    public const string User = "sys:user";

    /// <summary>部门管理</summary>
    public const string Department = "sys:dept";

    /// <summary>权限管理（角色、角色成员、数据权限）</summary>
    public const string Permission = "sys:permission";

    /// <summary>菜单管理</summary>
    public const string Menu = "sys:menu";

    /// <summary>系统公告</summary>
    public const string Notice = "sys:notice";

    /// <summary>登录日志</summary>
    public const string LogLogin = "log:login";

    /// <summary>操作记录查询</summary>
    public const string LogOperation = "log:operation";

    /// <summary>在线用户</summary>
    public const string LogOnline = "log:online";

    /// <summary>操作记录配置</summary>
    public const string OperationConfig = "cfg:operation";

    /// <summary>实体元数据（动态表单字段来源）</summary>
    public const string EntityMeta = "cfg:entity-meta";

    /// <summary>BI 报表配置</summary>
    public const string BiReportConfig = "bi:report:config";

    /// <summary>BI 报表查看</summary>
    public const string BiReportView = "bi:report:view";

    /// <summary>数据管理（表浏览 / SQL 查询）</summary>
    public const string Data = "sys:data";


    /// <summary>业务文件</summary>
    public const string FileBusiness = "file:business";

    /// <summary>个人文件</summary>
    public const string FilePersonal = "file:personal";

    /// <summary>智能助手</summary>
    public const string AiAssistant = "ai:assistant";

    /// <summary>AI 运维（对话记录 / 工具清单）</summary>
    public const string AiOps = "ai:ops";

    /// <summary>AI 模型配置（通道 / Key / 并发）</summary>
    public const string AiProvider = "ai:provider";

    // ==================== 危险操作（独立授权） ====================

    /// <summary>重置他人密码</summary>
    public const string UserResetPassword = "sys:user:reset-password";

    /// <summary>删除用户</summary>
    public const string UserDelete = "sys:user:delete";

    /// <summary>分配角色权限 / 角色成员</summary>
    public const string PermissionAssign = "sys:permission:assign";

    /// <summary>强制下线（登录日志 / 在线用户）</summary>
    public const string ForceLogout = "log:force-logout";

    /// <summary>数据管理 - 执行写操作（INSERT / UPDATE / DELETE，危险）</summary>
    public const string DataWrite = "sys:data:write";
}
