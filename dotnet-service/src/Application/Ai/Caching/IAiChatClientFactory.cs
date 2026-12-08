using Microsoft.Extensions.AI;

namespace Application.Ai.Caching;

/// <summary>
/// 模型客户端工厂：由表现层实现（依赖 OpenAI SDK），应用层只依赖该抽象。
/// </summary>
public interface IAiChatClientFactory
{
    /// <summary>按配置创建客户端（每次调用独立实例，可安全缓存）</summary>
    IChatClient Create(AiProviderSnapshot provider);
}

/// <summary>通道失败类型（由表现层按异常分类；应用层据此决定冷却/失效/换通道）</summary>
public enum AiProviderFailure
{
    /// <summary>网络中断、网关 5xx、超时</summary>
    Transient,

    /// <summary>429 限流 / 额度耗尽</summary>
    Quota,

    /// <summary>401 / 403 凭据无效</summary>
    Unauthorized,

    /// <summary>400 / 404 该通道配置有误（模型名、缺少必需请求头等）</summary>
    Misconfigured,

    /// <summary>其它不可重试失败</summary>
    Fatal
}
