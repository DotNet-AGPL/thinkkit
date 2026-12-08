using System.Security.Claims;
using Microsoft.AspNetCore.Authorization;
using Microsoft.AspNetCore.Http;
using Shared.Authorization;

namespace UnitTest;

/// <summary>
/// 功能权限处理器测试：验证「超管直通 / 显式仅登录 / 权限码命中 / 端点级覆盖组级」。
/// </summary>
public class PermissionAuthorizationTests
{
    private static readonly PermissionRequirement Requirement = PermissionRequirement.Instance;

    private static ClaimsPrincipal CreateUser(string? userCode = "U001", bool isAdmin = false)
    {
        var claims = new List<Claim>
        {
            new("isAdmin", isAdmin ? "true" : "false"),
            new("username", "tester")
        };
        if (userCode != null)
            claims.Add(new Claim("userCode", userCode));

        return new ClaimsPrincipal(new ClaimsIdentity(claims, "Test"));
    }

    private static async Task<bool> EvaluateAsync(
        ClaimsPrincipal user,
        IEnumerable<string>? granted,
        params object[] metadata)
    {
        var httpContext = new DefaultHttpContext { User = user };
        httpContext.SetEndpoint(new Endpoint(
            _ => Task.CompletedTask,
            new EndpointMetadataCollection(metadata),
            "test-endpoint"));

        var handler = new PermissionAuthorizationHandler(
            new HttpContextAccessor { HttpContext = httpContext },
            new FakePermissionProvider(granted ?? []));

        var context = new AuthorizationHandlerContext([Requirement], user, httpContext);
        await handler.HandleAsync(context);
        return context.HasSucceeded;
    }

    private static Task<bool> EvaluateWithRouteAsync(
        ClaimsPrincipal user,
        IEnumerable<string>? granted,
        string roleUserCode,
        params object[] metadata)
    {
        var httpContext = new DefaultHttpContext { User = user };
        httpContext.Request.RouteValues["userCode"] = roleUserCode;
        httpContext.SetEndpoint(new Endpoint(
            _ => Task.CompletedTask,
            new EndpointMetadataCollection(metadata),
            "test-endpoint"));

        var handler = new PermissionAuthorizationHandler(
            new HttpContextAccessor { HttpContext = httpContext },
            new FakePermissionProvider(granted ?? []));

        var context = new AuthorizationHandlerContext([Requirement], user, httpContext);
        return HandleAsync(handler, context);
    }

    private static async Task<bool> HandleAsync(PermissionAuthorizationHandler handler, AuthorizationHandlerContext context)
    {
        await handler.HandleAsync(context);
        return context.HasSucceeded;
    }

    [Fact]
    public async Task 未声明规则_放行()
    {
        Assert.True(await EvaluateAsync(CreateUser(), granted: null));
    }

    [Fact]
    public async Task 显式仅登录_无权限也放行()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [],
            AllowAnyAuthenticatedMetadata.Instance);

        Assert.True(result);
    }

    [Fact]
    public async Task 超管_无权限也放行()
    {
        var result = await EvaluateAsync(
            CreateUser(isAdmin: true),
            [],
            new RequiredPermissionMetadata(PermissionCodes.User));

        Assert.True(result);
    }

    [Fact]
    public async Task 命中权限码_放行()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [PermissionCodes.User],
            new RequiredPermissionMetadata(PermissionCodes.User));

        Assert.True(result);
    }

    [Fact]
    public async Task 未命中权限码_拒绝()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [PermissionCodes.BiReportConfig],
            new RequiredPermissionMetadata(PermissionCodes.User));

        Assert.False(result);
    }

    [Fact]
    public async Task 多个权限码_任意命中即放行()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [PermissionCodes.FileBusiness],
            new RequiredPermissionMetadata(PermissionCodes.User, PermissionCodes.FileBusiness));

        Assert.True(result);
    }

    [Fact]
    public async Task 缺少用户编码_拒绝()
    {
        var result = await EvaluateAsync(
            CreateUser(userCode: null),
            [PermissionCodes.User],
            new RequiredPermissionMetadata(PermissionCodes.User));

        Assert.False(result);
    }

    [Fact]
    public async Task 端点级规则覆盖组级_仅登录()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [],
            new RequiredPermissionMetadata(PermissionCodes.User),
            AllowAnyAuthenticatedMetadata.Instance);

        Assert.True(result);
    }

    [Fact]
    public async Task 端点级规则覆盖组级_需更高权限()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [PermissionCodes.User],
            new RequiredPermissionMetadata(PermissionCodes.User),
            new RequiredPermissionMetadata(PermissionCodes.UserResetPassword));

        Assert.False(result);
    }

    [Fact]
    public async Task 本人访问_self规则_放行()
    {
        var result = await EvaluateWithRouteAsync(
            CreateUser("U001"),
            [],
            roleUserCode: "U001",
            new SelfOrPermissionMetadata("userCode", PermissionCodes.Permission));

        Assert.True(result);
    }

    [Fact]
    public async Task 访问他人_self规则_有权限放行()
    {
        var result = await EvaluateWithRouteAsync(
            CreateUser("U001"),
            [PermissionCodes.Permission],
            roleUserCode: "U999",
            new SelfOrPermissionMetadata("userCode", PermissionCodes.Permission));

        Assert.True(result);
    }

    [Fact]
    public async Task 访问他人_self规则_无权限拒绝()
    {
        var result = await EvaluateWithRouteAsync(
            CreateUser("U001"),
            [],
            roleUserCode: "U999",
            new SelfOrPermissionMetadata("userCode", PermissionCodes.Permission));

        Assert.False(result);
    }

    [Fact]
    public async Task 仅超管规则_非超管有权限也拒绝()
    {
        var result = await EvaluateAsync(
            CreateUser(),
            [PermissionCodes.User, PermissionCodes.FileBusiness],
            AdminOnlyMetadata.Instance);

        Assert.False(result);
    }

    [Fact]
    public async Task 仅超管规则_超管放行()
    {
        var result = await EvaluateAsync(
            CreateUser(isAdmin: true),
            [],
            AdminOnlyMetadata.Instance);

        Assert.True(result);
    }

    [Fact]
    public void 权限码不重复()
    {
        var codes = typeof(PermissionCodes)
            .GetFields(System.Reflection.BindingFlags.Public | System.Reflection.BindingFlags.Static)
            .Where(f => f.IsLiteral)
            .Select(f => (string?)f.GetRawConstantValue())
            .ToList();

        Assert.Equal(codes.Count, codes.Distinct(StringComparer.Ordinal).Count());
        Assert.All(codes, code => Assert.False(string.IsNullOrWhiteSpace(code)));
    }

    private sealed class FakePermissionProvider(IEnumerable<string> codes) : IUserPermissionProvider
    {
        private readonly HashSet<string> _codes = new(codes, StringComparer.Ordinal);

        public Task<IReadOnlySet<string>> GetAsync(string userCode, CancellationToken cancellationToken)
            => Task.FromResult<IReadOnlySet<string>>(_codes);
    }
}
