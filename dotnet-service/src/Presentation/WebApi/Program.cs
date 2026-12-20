using System.ComponentModel;
using System.Diagnostics;
using System.Diagnostics.CodeAnalysis;
using System.Reflection;
using System.Text;
using Application.Extensions;
using Application.Ai.Caching;
using Application.Ai.Options;
using Application.Ai.Services;
using Domain.Ai.Aggregates.AiProviderAggregate;
using WebApi.Ai;
using Infrastructure.Persistence;
using Infrastructure.Persistence.Extensions;
using Domain.Common;
using Domain.Extensions;
using Domain.Identity.Aggregates.DepartmentAggregate;
using Domain.Identity.Aggregates.MenuAggregate;
using Domain.Identity.Aggregates.RoleAggregate;
using Domain.Permission.Aggregates.EntityMetaAggregate;
using Infrastructure.Extensions;
using Infrastructure.Options;
using Infrastructure.Security;
using Microsoft.AspNetCore.Authentication.JwtBearer;
using Microsoft.AspNetCore.Authorization;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Options;
using Microsoft.IdentityModel.Tokens;
using Serilog;
using Serilog.Events;
using Presentation.Config;
using Presentation.Endpoints;
using Presentation.Middleware;
using Shared.Authorization;
using Shared.MemoryGuard;

Console.WriteLine(DateTime.Now);

var currentProcess = Process.GetCurrentProcess();
Process.GetProcesses()
    .Where(m => m.Id != currentProcess.Id && m.ProcessName == currentProcess.ProcessName).ToList()
    .ForEach(m => m.Kill());

Console.WriteLine(DateTime.Now);

// ContentRoot 固定为启动目录，避免相对 CWD 漂移（配置/内容根/wwwroot 均基于启动目录）
var builder = WebApplication.CreateBuilder(new WebApplicationOptions
{
    Args = args,
    ContentRootPath = AppContext.BaseDirectory
});

// 本地私密配置（appsettings.Local.json，不入库）：覆盖 AI Key 等敏感项
builder.Configuration.AddJsonFile("appsettings.Local.json", optional: true, reloadOnChange: false);

// ===== 全局日志：构建 Serilog 管道并注册（运行期落盘；控制台仅启动/关闭信息）=====
var serverFile = FileLoggingOptions.Resolve(builder.Configuration, "server");
var logger = new LoggerConfiguration()
    .MinimumLevel.Is(serverFile.MinimumLevel)
    // EF 日志走专用的 efcore-.log，避免重复进入 server
    .MinimumLevel.Override("Microsoft.EntityFrameworkCore", LogEventLevel.Fatal)
    // cgroup v2 无 cpu 控制器时，cpu.stat 缺少 nr_periods，ResourceMonitorService 会按采样间隔记录 Error 和堆栈；
    // 指标由 ResourceMetricsCollector 通过 Meter 采集，不依赖该日志，因此在这里静音。
    .MinimumLevel.Override("Microsoft.Extensions.Diagnostics.ResourceMonitoring", LogEventLevel.Fatal)
    // 内存守卫的降级/恢复是生产排障的关键事件，默认日志级别下也要可见。
    .MinimumLevel.Override("Shared.MemoryGuard", LogEventLevel.Information)
    .WriteTo.ConfigureFileSink(serverFile)
    .CreateLogger();

// 运行期日志走 Serilog 文件；控制台由内置 Console provider 按 appsettings 仅放行启动信息（Microsoft.Hosting.Lifetime）
builder.Logging.AddSerilog(logger, dispose: true);

// 内存守卫：只在内存紧张时限制并发防 OOM，正常态不限制、不排队
builder.Services.AddMemoryGuard(builder.Configuration);

// 大文件上传：关闭请求体数据速率限制，避免慢速链路上传大文件被掐断
builder.WebHost.ConfigureKestrel(o => o.Limits.MinRequestBodyDataRate = null);

// 配置选项（强类型绑定）
builder.Services.AddOptionsConfig(builder.Configuration);

// DI（领域 + 应用层 + 数据层 + 基础设施，由组合根统一装配）
builder.Services.AddDomainServices();
builder.Services.AddAppServices();
builder.Services.AddDataServices(builder.Configuration);
builder.Services.AddInfrastructureServices();
builder.Services.AddHttpContextAccessor();

// AI 助手：行为参数绑定；模型通道（Key/端点/并发）由 sys_ai_provider 维护
builder.Services.Configure<AiOptions>(builder.Configuration.GetSection(AiOptions.SectionName));
builder.Services.AddSingleton<IAiChatClientFactory, AiChatClientFactory>();
builder.Services.AddSingleton<IChatClient, PooledChatClient>();

// 数据保护：固定密钥目录 + 固定单 key（禁用自动生成）
builder.Services.AddDataProtectionConfig();

// JWT 认证
var jwtOptions = builder.Configuration.GetSection(JwtOptions.SectionName).Get<JwtOptions>() ?? new JwtOptions();
var jwtSecret = string.IsNullOrEmpty(jwtOptions.Secret)
    ? throw new InvalidOperationException("JWT Secret is not configured")
    : jwtOptions.Secret;
builder.Services.AddAuthentication(JwtBearerDefaults.AuthenticationScheme)
    .AddJwtBearer(options =>
    {
        options.TokenValidationParameters = new TokenValidationParameters
        {
            ValidateIssuerSigningKey = true,
            IssuerSigningKey = new SymmetricSecurityKey(Encoding.UTF8.GetBytes(jwtSecret)),
            ValidateIssuer = false,
            ValidateAudience = false,
            ClockSkew = TimeSpan.Zero
        };

        options.Events = new JwtBearerEvents
        {
            OnTokenValidated = async context =>
            {
                var tokenBlacklist = context.HttpContext.RequestServices.GetRequiredService<TokenBlacklistService>();
                var tokenId = context.Principal?.FindFirst("tokenId")?.Value;
                if (tokenId != null && tokenBlacklist.IsBlacklisted(tokenId))
                {
                    context.Fail("Token 已失效，请重新登录");
                    return;
                }
            },
            OnChallenge = async context =>
            {
                var endpoint = context.HttpContext.GetEndpoint();
                if (endpoint == null || endpoint.Metadata.GetMetadata<AllowAnonymousAttribute>() != null)
                {
                    context.HandleResponse();
                    return;
                }

                context.HandleResponse();
                context.Response.StatusCode = StatusCodes.Status401Unauthorized;
                context.Response.ContentType = "application/json";
                var message = context.ErrorDescription ?? "未授权访问，请先登录";
                await context.Response.WriteAsync(
                    $"{{\"code\":401,\"message\":\"{message}\",\"data\":null}}");
            }
        };
    });

// 全局授权兜底策略：所有端点默认要求认证，公开端点用 [AllowAnonymous] 显式豁免
builder.Services.AddAuthorization(options =>
{
    options.FallbackPolicy = new AuthorizationPolicyBuilder()
        .RequireAuthenticatedUser()
        .Build();

    // 管理员策略：JWT 中 isAdmin=true
    options.AddPolicy("Admin", policy => policy.RequireClaim("isAdmin", "true"));

    // 功能权限策略：所需的权限码由端点元数据声明（见 RequirePermission）
    options.AddPermissionPolicy();
});

// Mediator
builder.Services.AddMediator(options => options.ServiceLifetime = ServiceLifetime.Scoped);

// 服务注册
builder.Services.AddJsonConfig();
builder.Services.AddCorsConfig();
builder.Services.AddOpenApiConfig();
builder.Services.AddPermissionAuthorization();

var app = builder.Build();

// 应用级配置
var appOptions = app.Services.GetRequiredService<IOptions<AppOptions>>().Value;

// 数据库初始化：仅同步建表，保证监听前表结构就绪
using (var scope = app.Services.CreateScope())
{
    var dbContext = scope.ServiceProvider.GetRequiredService<AppDbContext>();

    // 确保数据库已创建（本项目不支持原地升级：结构变更 = 删库后重建）
    dbContext.Database.EnsureCreated();
}

// 配置中间件管道
app.UseMiddleware<ExceptionHandlingMiddleware>();

// 多级部署前缀（支持 /a/b 这类多级路径）
var pathBase = appOptions.PathBase ?? string.Empty;
var normalizedBase = string.IsNullOrWhiteSpace(pathBase) || pathBase == "/"
    ? string.Empty
    : "/" + pathBase.Trim().Trim('/');

// 前缀根路径（/a/b、/a/b/）→ 前端入口 /a/b/static/
// 必须在 UsePathBase 之前拦截：剥离前缀后请求只剩 "/"，无法再拼回部署前缀
if (normalizedBase.Length > 0)
{
    app.Use((context, next) =>
    {
        if ((HttpMethods.IsGet(context.Request.Method) || HttpMethods.IsHead(context.Request.Method))
            && string.Equals((context.Request.Path.Value ?? "/").TrimEnd('/'), normalizedBase, StringComparison.OrdinalIgnoreCase))
        {
            context.Response.Redirect($"{normalizedBase}/static/");
            return Task.CompletedTask;
        }

        return next(context);
    });

    app.UsePathBase(normalizedBase);
}

// 显式 UseRouting：确保路由在 UsePathBase 剥离前缀之后执行
app.UseRouting();

// CORS
app.UseCors();

// 内存守卫放在路由之后、认证/业务之前，尽量在进入数据库和业务逻辑前快速拒绝
app.UseMemoryGuard();

// 使用Vue静态制品及文件存储
var storageOptions = app.Services.GetRequiredService<IOptions<StorageOptions>>().Value;
app.UseStaticVue().UseStaticStorage(storageOptions.ResolveBasePath());

app.UseAuthentication();
app.UseAuthorization();
app.UseOpenApiConfig();

app.MapApiEndpoints();

// 启动期兜底审计已下沉到 tests/IntegrationTest（端点访问规则 + AI 工具面），
// 由测试门禁把关，避免生产启动时重复扫描。

// 根路径直达前端：避免"必须知道 /static"才能打开应用（多级前缀下前面已拦截）
var spaRoot = $"{normalizedBase}/static/";
app.MapGet("/", () => Results.Redirect(spaRoot, permanent: false)).AllowAnonymous();
app.MapGet("/index.html", () => Results.Redirect(spaRoot, permanent: false)).AllowAnonymous();

app.MapFallback(async context =>
{
    context.Response.StatusCode = 404;
    context.Response.ContentType = "application/json";
    await context.Response.WriteAsync($"{{\"code\":404,\"message\":\"接口不存在\",\"data\":null}}");
}).AllowAnonymous();

// 启动后异步执行种子数据：fire-and-forget，失败仅记日志，不阻塞/不中断服务
app.Lifetime.ApplicationStarted.Register(() => _ = Task.Run(async () =>
{
    // 集成测试（WebApplicationFactory）不灌种子数据，避免污染临时库与拖慢测试
    if (app.Environment.IsEnvironment("Testing"))
        return;

    Console.WriteLine(DateTime.Now);

    try
    {
        using var scope = app.Services.CreateScope();
        await SeedData.Run(scope.ServiceProvider);
        app.Logger.LogInformation("种子数据初始化完成");
    }
    catch (Exception ex)
    {
        app.Logger.LogError(ex, "种子数据后台初始化失败");

        Console.WriteLine(DateTime.Now + "：种子数据后台初始化失败");
    }

    Console.WriteLine(DateTime.Now);
}));

app.Run();

Console.WriteLine(DateTime.Now);

/// <summary>
/// 种子数据
/// </summary>
static class SeedData
{
    public static async Task Run(IServiceProvider serviceProvider) 
    {
        var dbContext = serviceProvider.GetService<AppDbContext>();
        var userManager = serviceProvider.GetService<Microsoft.AspNetCore.Identity.UserManager<Domain.Identity.Aggregates.UserAggregate.User>>();

        await SeedDataAsync(userManager);
        await SeedMenusAsync(dbContext);
        await NormalizeMenuPathsAsync(dbContext);
        await SyncMenuPermissionsAsync(dbContext);
        await SeedEntityMetaAsync(dbContext);
    }

    static async Task SeedDataAsync(Microsoft.AspNetCore.Identity.UserManager<Domain.Identity.Aggregates.UserAggregate.User>? userManager)
    {
        if (userManager == default) 
        {
            return;
        }

        // 检查是否已有管理员用户
        var adminUser = await userManager.FindByNameAsync("admin");
        if (adminUser == null)
        {
            adminUser = new Domain.Identity.Aggregates.UserAggregate.User
            {
                UserName = "admin",
                Code = "ADMIN001",
                Nickname = "系统管理员",
                Email = "admin@com",
                PhoneNumber = "13800138000",
                Gender = Domain.Identity.Aggregates.UserAggregate.User.GenderEnum.MALE,
                Status = Domain.Identity.Aggregates.UserAggregate.User.StatusEnum.ENABLED,
                IsAdmin = true,
                IsInitPwd = false
            };

            var result = await userManager.CreateAsync(adminUser, "123456");
            if (result.Succeeded)
            {
                Console.WriteLine("管理员用户创建成功 (admin/123456)");
            }
        }
    }

    /// <summary>种子菜单数据（按前端路由构建，slim 前端无 addRoute，菜单必须与路由一一对应）</summary>
    static async Task SeedMenusAsync(AppDbContext? dbContext)
    {
        if (dbContext == default)
        {
            return;
        }

        if (await dbContext.Set<Menu>().Current().AnyAsync())
            return;

        var now = DateTime.Now;

        // 根菜单（parent_code 为空）
        var roots = new List<Menu>
    {
        new Menu { Code = "HOME", Name = "首页", ParentCode = "", MenuType = Menu.MenuTypeEnum.MENU, Path = "home", Icon = "HomeFilled", Sort = 0, Status = true },
        new Menu { Code = "SYSTEM", Name = "系统管理", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "Setting", Sort = 1, Status = true },
        new Menu { Code = "LOG_AUDIT", Name = "日志审计", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "Document", Sort = 2, Status = true },
        new Menu { Code = "CONFIG", Name = "配置管理", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "Setting", Sort = 3, Status = true },
        new Menu { Code = "BI_REPORT", Name = "BI报表", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "DataAnalysis", Sort = 4, Status = true },
        new Menu { Code = "FILE", Name = "文件管理", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "Folder", Sort = 8, Status = true },
        new Menu { Code = "AI_CENTER", Name = "智能中心", ParentCode = "", MenuType = Menu.MenuTypeEnum.DIRECTORY, Path = "", Icon = "MagicStick", Sort = 9, Status = true }
    };

        // 子菜单
        var children = new List<Menu>
    {
        // 系统管理
        new Menu { Code = "SYS_USER_MANAGE", Name = "用户管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/SysUserManagement", Icon = "UserFilled", Sort = 1, Status = true },
        new Menu { Code = "SYS_DEPT_MANAGE", Name = "部门管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/DepartmentManage", Icon = "OfficeBuilding", Sort = 2, Status = true },
        new Menu { Code = "SYS_PERM_MANAGE", Name = "权限管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/PermissionManage", Icon = "Lock", Sort = 3, Status = true },
        new Menu { Code = "SYS_MENU_MANAGE", Name = "菜单管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/MenuManage", Icon = "Menu", Sort = 4, Status = true },
        new Menu { Code = "SYS_NOTICE", Name = "系统公告", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/NoticeManage", Icon = "Bell", Sort = 5, Status = true },
        new Menu { Code = "SYS_DATA_MANAGE", Name = "数据管理", ParentCode = "SYSTEM", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/DataManage", Icon = "Coin", Sort = 6, Status = true },

        // 日志审计
        new Menu { Code = "LOG_LOGIN", Name = "登录日志", ParentCode = "LOG_AUDIT", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/LoginHistoryManage", Icon = "Clock", Sort = 1, Status = true },
        new Menu { Code = "LOG_OPERATION", Name = "操作记录查询", ParentCode = "LOG_AUDIT", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/OperationLogManage", Icon = "Document", Sort = 2, Status = true },
        new Menu { Code = "LOG_ONLINE", Name = "在线用户", ParentCode = "LOG_AUDIT", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/OnlineUserManage", Icon = "User", Sort = 3, Status = true },

        // 配置管理
        new Menu { Code = "CFG_ENTITY_META", Name = "实体元数据", ParentCode = "CONFIG", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/EntityMetaManage", Icon = "Document", Sort = 1, Status = true },
        new Menu { Code = "CFG_OPERATION", Name = "操作记录配置", ParentCode = "CONFIG", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/OperationConfigManage", Icon = "Lock", Sort = 2, Status = true },

        // BI报表
        new Menu { Code = "BI_CONFIG", Name = "BI报表配置", ParentCode = "BI_REPORT", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/BiReportManage", Icon = "DataAnalysis", Sort = 1, Status = true },
        new Menu { Code = "BI_VIEW", Name = "BI报表查看", ParentCode = "BI_REPORT", MenuType = Menu.MenuTypeEnum.MENU, Path = "sys/BiReportView", Icon = "DataAnalysis", Sort = 2, Status = true },

        // 文件管理
        new Menu { Code = "FILE_BUSINESS", Name = "业务文件", ParentCode = "FILE", MenuType = Menu.MenuTypeEnum.MENU, Path = "file/BusinessFileManage", Icon = "Document", Sort = 1, Status = true },
        new Menu { Code = "FILE_PERSONAL", Name = "个人文件", ParentCode = "FILE", MenuType = Menu.MenuTypeEnum.MENU, Path = "file/PersonalFileManage", Icon = "FolderOpened", Sort = 2, Status = true },

        // 智能中心
        new Menu { Code = "AI_ASSISTANT", Name = "智能助手", ParentCode = "AI_CENTER", MenuType = Menu.MenuTypeEnum.MENU, Path = "ai/AiAssistant", Icon = "ChatDotRound", Sort = 1, Status = true },
        new Menu { Code = "AI_OPS", Name = "AI 运维", ParentCode = "AI_CENTER", MenuType = Menu.MenuTypeEnum.MENU, Path = "ai/AiOps", Icon = "Monitor", Sort = 2, Status = true },
        new Menu { Code = "AI_PROVIDER", Name = "AI 模型配置", ParentCode = "AI_CENTER", MenuType = Menu.MenuTypeEnum.MENU, Path = "ai/AiProvider", Icon = "Key", Sort = 3, Status = true }
    };

        var menus = roots.Concat(children).Concat(MenuButtons).ToList();
        foreach (var menu in menus)
        {
            menu.CreateTime = now;
            menu.UpdateTime = now;
            if (MenuPermissions.TryGetValue(menu.Code, out var permission))
                menu.Permission = permission;
        }

        dbContext.Set<Menu>().AddRange(menus);
        await dbContext.SaveChangesAsync();

        Console.WriteLine($"菜单种子数据创建成功（{menus.Count} 条）");
    }

    /// <summary>
    /// 菜单 → 功能权限码映射。未列出的菜单（首页、目录、只读共享页）不授予任何功能权限。
    /// 与 <see cref="Shared.Authorization.PermissionCodes"/> 保持一致。
    /// </summary>
    static readonly Dictionary<string, string> MenuPermissions = new(StringComparer.Ordinal)
    {
        ["SYS_USER_MANAGE"] = PermissionCodes.User,
        ["SYS_DEPT_MANAGE"] = PermissionCodes.Department,
        ["SYS_PERM_MANAGE"] = PermissionCodes.Permission,
        ["SYS_MENU_MANAGE"] = PermissionCodes.Menu,
        ["SYS_NOTICE"] = PermissionCodes.Notice,
        ["SYS_DATA_MANAGE"] = PermissionCodes.Data,
        ["LOG_LOGIN"] = PermissionCodes.LogLogin,
        ["LOG_OPERATION"] = PermissionCodes.LogOperation,
        ["LOG_ONLINE"] = PermissionCodes.LogOnline,
        ["CFG_ENTITY_META"] = PermissionCodes.EntityMeta,
        ["CFG_OPERATION"] = PermissionCodes.OperationConfig,
        ["BI_CONFIG"] = PermissionCodes.BiReportConfig,
        ["BI_VIEW"] = PermissionCodes.BiReportView,
        ["FILE_BUSINESS"] = PermissionCodes.FileBusiness,
        ["FILE_PERSONAL"] = PermissionCodes.FilePersonal,
        ["AI_ASSISTANT"] = PermissionCodes.AiAssistant,
        ["AI_OPS"] = PermissionCodes.AiOps,
        ["AI_PROVIDER"] = PermissionCodes.AiProvider
    };

    /// <summary>危险操作的按钮级菜单（可单独授权给角色）</summary>
    static readonly List<Menu> MenuButtons =
    [
        new Menu { Code = "SYS_USER_RESET_PWD", Name = "重置密码", ParentCode = "SYS_USER_MANAGE", MenuType = Menu.MenuTypeEnum.BUTTON, Sort = 1, Status = true, Permission = PermissionCodes.UserResetPassword },
        new Menu { Code = "SYS_USER_DELETE", Name = "删除用户", ParentCode = "SYS_USER_MANAGE", MenuType = Menu.MenuTypeEnum.BUTTON, Sort = 2, Status = true, Permission = PermissionCodes.UserDelete },
        new Menu { Code = "SYS_PERM_ASSIGN", Name = "分配权限", ParentCode = "SYS_PERM_MANAGE", MenuType = Menu.MenuTypeEnum.BUTTON, Sort = 1, Status = true, Permission = PermissionCodes.PermissionAssign },
        new Menu { Code = "LOG_FORCE_LOGOUT", Name = "强制下线", ParentCode = "LOG_LOGIN", MenuType = Menu.MenuTypeEnum.BUTTON, Sort = 1, Status = true, Permission = PermissionCodes.ForceLogout },
        new Menu { Code = "SYS_DATA_WRITE", Name = "执行写操作", ParentCode = "SYS_DATA_MANAGE", MenuType = Menu.MenuTypeEnum.BUTTON, Sort = 1, Status = true, Permission = PermissionCodes.DataWrite }
    ];

    /// <summary>
    /// 补齐已有库的菜单权限码与按钮菜单（幂等）。
    /// 已手工配置过 Permission 的菜单不覆盖，只补空值。
    /// </summary>
    static async Task SyncMenuPermissionsAsync(AppDbContext? dbContext)
    {
        if (dbContext == default)
        {
            return;
        }

        var now = DateTime.Now;
        var existingCodes = await dbContext.Set<Menu>().Current()
            .IgnoreQueryFilters()
            .Select(m => m.Code)
            .ToListAsync();

        var added = 0;
        foreach (var button in MenuButtons.Where(b => !existingCodes.Contains(b.Code)))
        {
            button.CreateTime = now;
            button.UpdateTime = now;
            dbContext.Set<Menu>().Add(button);
            added++;
        }

        var menus = await dbContext.Set<Menu>().Current().ToListAsync();
        var changed = 0;
        foreach (var menu in menus)
        {
            if (string.IsNullOrEmpty(menu.Code) || !MenuPermissions.TryGetValue(menu.Code, out var permission))
                continue;

            if (!string.IsNullOrEmpty(menu.Permission) || menu.Permission == permission)
                continue;

            menu.Permission = permission;
            menu.UpdateTime = now;
            changed++;
        }

        if (added + changed == 0)
            return;

        await dbContext.SaveChangesAsync();
        Console.WriteLine($"菜单权限同步完成（新增按钮菜单 {added} 条，补权限码 {changed} 条）");
    }

    /// <summary>规范化菜单路径：去除前导斜杠，使前端 extractPaths 生成的路由路径与 to.path 一致</summary>
    static async Task NormalizeMenuPathsAsync(AppDbContext? dbContext)
    {
        if (dbContext == default)
        {
            return;
        }

        var menus = await dbContext.Set<Menu>().Current()
            .IgnoreQueryFilters()
            .Where(m => m.Path != null && m.Path.StartsWith("/"))
            .ToListAsync();

        if (menus.Count == 0)
            return;

        var now = DateTime.Now;
        foreach (var menu in menus)
        {
            menu.Path = menu.Path!.TrimStart('/');
            menu.UpdateTime = now;
        }

        await dbContext.SaveChangesAsync();
        Console.WriteLine($"菜单路径规范化完成（{menus.Count} 条）");
    }

    /// <summary>
    /// 读取 [Description]（中文名）。所有特性反射集中在这里，便于将来替换为编译期元数据。
    /// <para>AOT/裁剪：实体类型来自 EF 模型（<see cref="Type"/> 无法携带 DAM 注解）；
    /// 正式启用 NativeAOT 前应改为源生成的描述表，届时只改这一个方法。</para>
    /// </summary>
    [UnconditionalSuppressMessage("Trimming", "IL2075",
        Justification = "DescriptionAttribute 是静态引用类型，实体类型由 EF 模型持有；启用 NativeAOT 前改为编译期元数据。")]
    static string? GetDescription(MemberInfo? member)
        => member?.GetCustomAttribute<DescriptionAttribute>()?.Description;

    /// <summary>实体元数据同步（反射 EF 模型）</summary>
    static async Task SeedEntityMetaAsync(AppDbContext? dbContext)
    {
        if (dbContext == default)
        {
            return;
        }

        var entityTypes = dbContext.Model.GetEntityTypes()
            .Where(t => typeof(IBaseEntity).IsAssignableFrom(t.ClrType)
                        && t.ClrType != typeof(BaseEntity)
                        && !t.ClrType.IsAbstract)
            .ToList();

        // 构建期望元数据（tableName + columnName 唯一）
        var expected = new Dictionary<(string? TableName, string? ColumnName), EntityMeta>();
        foreach (var entityType in entityTypes)
        {
            var tableName = entityType.GetTableName();
            if (string.IsNullOrEmpty(tableName))
                continue;

            foreach (var property in entityType.GetProperties())
            {
                // 跳过 shadow 属性（仅反射真实字段）
                if (property.IsShadowProperty())
                    continue;

                var columnName = property.GetColumnName();
                if (string.IsNullOrEmpty(columnName))
                    continue;

                var meta = new EntityMeta
                {
                    EntityClass = entityType.ClrType.FullName,
                    EntityName = entityType.ClrType.Name,
                    TableName = tableName,
                    ColumnName = columnName,
                    FieldName = property.Name,
                    FieldType = property.ClrType.Name,
                    IsPrimaryKey = property.IsPrimaryKey(),
                    IsLogicDelete = property.Name == "Deleted",
                    // 纯派生字段：当前没有派生规则，固定为 null
                    FillStrategy = null,
                    EntityDesc = GetDescription(entityType.ClrType),
                    FieldDesc = GetDescription(property.PropertyInfo)
                };

                if (!expected.TryAdd((tableName, columnName), meta))
                {
                    Console.WriteLine(
                        $"实体元数据键重复：{tableName}.{columnName}，已忽略 {entityType.ClrType.FullName}");
                }
            }
        }

        // 当前行用于更新/删除；已软删行用于恢复，避免列重新出现时重复新增
        var currentRows = await dbContext.Set<EntityMeta>().Current()
            .IgnoreQueryFilters()
            .ToListAsync();
        var deletedRows = await dbContext.Set<EntityMeta>()
            .IgnoreQueryFilters()
            .Where(m => m.ValidTo == null && m.Deleted)
            .ToListAsync();

        // 防御历史重复当前行：同表同列保留最新一条，其余软删（唯一索引生效前可能已有脏数据）
        var duplicateCurrentRows = currentRows
            .GroupBy(m => (m.TableName, m.ColumnName))
            .SelectMany(g => g
                .OrderByDescending(m => m.UpdateTime)
                .ThenByDescending(m => m.Id)
                .Skip(1))
            .ToList();

        var currentMap = currentRows
            .GroupBy(m => (m.TableName, m.ColumnName))
            .ToDictionary(
                g => g.Key,
                g => g.OrderByDescending(m => m.UpdateTime).ThenByDescending(m => m.Id).First());

        var deletedMap = deletedRows
            .GroupBy(m => (m.TableName, m.ColumnName))
            .ToDictionary(
                g => g.Key,
                g => g.OrderByDescending(m => m.UpdateTime).ThenByDescending(m => m.Id).First());

        var now = DateTime.Now;
        var added = 0;
        var updated = 0;
        var restored = 0;
        var removed = 0;
        var deduped = duplicateCurrentRows.Count;

        foreach (var duplicate in duplicateCurrentRows)
        {
            duplicate.Deleted = true;
            duplicate.UpdateTime = now;
        }

        foreach (var kv in expected)
        {
            if (!currentMap.TryGetValue(kv.Key, out var ex))
            {
                // 同键存在已软删行：恢复原行，保留 Code/Uid/Remark
                if (deletedMap.TryGetValue(kv.Key, out var restore))
                {
                    ApplyDerivedFields(restore, kv.Value);
                    restore.Deleted = false;
                    restore.UpdateTime = now;
                    restored++;
                    continue;
                }

                var e = kv.Value;
                e.Code = e.GenerateCode();
                e.CreateTime = now;
                e.UpdateTime = now;
                e.ValidFrom = now;
                dbContext.Set<EntityMeta>().Add(e);
                added++;
            }
            else if (IsEntityMetaChanged(kv.Value, ex))
            {
                ApplyDerivedFields(ex, kv.Value);
                ex.UpdateTime = now;
                updated++;
            }
        }

        foreach (var ex in currentMap.Values)
        {
            if (!expected.ContainsKey((ex.TableName, ex.ColumnName)))
            {
                ex.Deleted = true;
                ex.UpdateTime = now;
                removed++;
            }
        }

        if (added > 0 || updated > 0 || restored > 0 || removed > 0 || deduped > 0)
            await dbContext.SaveChangesAsync();

        Console.WriteLine(
            $"实体元数据同步完成：新增 {added} 条，更新 {updated} 条，恢复 {restored} 条，删除 {removed} 条，去重 {deduped} 条（共 {expected.Count} 字段）");
    }

    /// <summary>派生字段统一赋值，保证比较与更新范围一致</summary>
    static void ApplyDerivedFields(EntityMeta target, EntityMeta source)
    {
        target.EntityClass = source.EntityClass;
        target.EntityName = source.EntityName;
        target.EntityDesc = source.EntityDesc;
        target.FieldName = source.FieldName;
        target.FieldDesc = source.FieldDesc;
        target.FieldType = source.FieldType;
        target.IsPrimaryKey = source.IsPrimaryKey;
        target.IsLogicDelete = source.IsLogicDelete;
        // 纯派生字段：当前没有派生规则，固定为 null
        target.FillStrategy = source.FillStrategy;
    }

    static bool IsEntityMetaChanged(EntityMeta expected, EntityMeta existing)
    {
        return expected.EntityClass != existing.EntityClass
            || expected.EntityName != existing.EntityName
            || expected.EntityDesc != existing.EntityDesc
            || expected.FieldName != existing.FieldName
            || expected.FieldDesc != existing.FieldDesc
            || expected.FieldType != existing.FieldType
            || expected.IsPrimaryKey != existing.IsPrimaryKey
            || expected.IsLogicDelete != existing.IsLogicDelete
            || expected.FillStrategy != existing.FillStrategy;
    }
}

/// <summary>供集成测试（WebApplicationFactory&lt;Program&gt;）定位入口程序集</summary>
public partial class Program { }
