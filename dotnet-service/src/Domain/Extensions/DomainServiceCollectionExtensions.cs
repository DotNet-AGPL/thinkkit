using Microsoft.Extensions.DependencyInjection;

namespace Domain.Extensions;

/// <summary>
/// 领域层服务注册入口（领域服务由 AutoWire 源生成器注册）。
/// 组合根调用 <see cref="AddDomainServices"/> 即可，无需直接依赖 AutoWire 命名空间。
/// </summary>
public static class DomainServiceCollectionExtensions
{
    public static IServiceCollection AddDomainServices(this IServiceCollection services)
    {
        // AutoWire：注册领域层 [Scoped] 服务（领域服务）
        services.AddDomainAutoWireServices();

        return services;
    }
}
