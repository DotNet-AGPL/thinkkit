using Microsoft.Extensions.DependencyInjection;

namespace Application.Extensions;

public static class ApplicationServiceCollectionExtensions
{
    /// <summary>
    /// 注册应用层服务（仅应用层；数据层/基础设施由组合根按需注册）
    /// </summary>
    public static IServiceCollection AddAppServices(this IServiceCollection services)
    {
        // AutoWire服务注册
        services.AddApplicationAutoWireServices();

        return services;
    }
}
