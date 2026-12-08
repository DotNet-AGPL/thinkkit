using System.Security.Cryptography;
using System.Text;

namespace Application.Ai.Services;

/// <summary>
/// 当前 AI 请求的会话标识（供网关做路由与 prompt 缓存优化）。
/// <para>按用户稳定派生，而不是每个请求随机生成——否则每次都是"新会话"，反而更像异常流量。</para>
/// </summary>
public static class AiSessionContext
{
    private static readonly AsyncLocal<string?> CurrentSession = new();

    /// <summary>当前异步流的会话标识（未设置时为 null）</summary>
    public static string? Current => CurrentSession.Value;

    /// <summary>为当前异步流设置会话，Dispose 时恢复原值</summary>
    public static IDisposable Begin(string userCode, string? conversationId = null)
    {
        var previous = CurrentSession.Value;
        CurrentSession.Value = string.IsNullOrWhiteSpace(conversationId)
            ? Create(userCode)
            : conversationId.Trim();
        return new Scope(previous);
    }

    /// <summary>新建会话标识：<c>ses_</c> + 12 字节随机数的十六进制（24 位）</summary>
    public static string NewConversationId()
        => "ses_" + Convert.ToHexString(RandomNumberGenerator.GetBytes(12)).ToLowerInvariant();

    /// <summary>会话 ID：<c>ses_</c> + userCode 的 SHA256 前 24 位（同一用户始终一致）</summary>
    public static string Create(string userCode)
    {
        var hash = SHA256.HashData(Encoding.UTF8.GetBytes(userCode));
        return "ses_" + Convert.ToHexString(hash)[..24].ToLowerInvariant();
    }

    private sealed class Scope(string? previous) : IDisposable
    {
        public void Dispose() => CurrentSession.Value = previous;
    }
}
