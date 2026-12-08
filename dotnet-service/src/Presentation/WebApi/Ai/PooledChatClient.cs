using System.ClientModel;
using System.Runtime.CompilerServices;
using System.Runtime.ExceptionServices;
using Application.Ai.Caching;
using Application.Ai.Options;
using Application.Ai.Services;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Logging;

namespace WebApi.Ai;

/// <summary>
/// 通道池客户端：对外仍是一个 <see cref="IChatClient"/>，内部按通道并发上限取槽位，
/// 429 / 401 / 5xx 时自动换下一个通道重试（同一次调用最多切换 2 次）。
/// <para>流式只能在“首个增量之前”切换通道：一旦给用户吐了字，换通道会导致内容重复或跳变。</para>
/// </summary>
public sealed class PooledChatClient(AiProviderPool pool, ILogger<PooledChatClient> logger) : IChatClient
{
    /// <summary>单次调用最多切换通道次数</summary>
    private const int MaxKeySwitches = 2;

    /// <inheritdoc />
    public async Task<ChatResponse> GetResponseAsync(
        IEnumerable<ChatMessage> messages,
        ChatOptions? options = null,
        CancellationToken cancellationToken = default)
    {
        // 重试会多次枚举入参，先固化成列表
        var list = messages as IReadOnlyList<ChatMessage> ?? messages.ToList();
        var trace = AiCallContext.Current;
        var switches = 0;
        AiProviderLease? lease = null;

        try
        {
            while (true)
            {
                lease ??= await pool.AcquireAsync(trace?.SessionKey, cancellationToken);
                ApplyProviderOptions(options, lease.Provider);
                trace?.Use(lease.Provider);

                try
                {
                    var response = await lease.Client.GetResponseAsync(list, options, cancellationToken);
                    pool.ReportSuccess(lease);
                    return response;
                }
                catch (OperationCanceledException) when (cancellationToken.IsCancellationRequested)
                {
                    throw;
                }
                catch (Exception ex)
                {
                    var failure = Classify(ex);
                    var providerCode = lease.Provider.Code;

                    pool.ReportFailure(lease, failure, ex.Message);
                    lease.Dispose();
                    lease = null;

                    if (failure == AiProviderFailure.Fatal || switches >= MaxKeySwitches)
                        throw;

                    switches++;
                    logger.LogWarning(
                        "AI 通道失败，切换下一个 code={Code} kind={Kind} switch={Switch} message={Message}",
                        providerCode,
                        failure,
                        switches,
                        ex.Message);

                    await BackoffAsync(failure, switches, cancellationToken);
                }
            }
        }
        finally
        {
            lease?.Dispose();
        }
    }

    /// <inheritdoc />
    public async IAsyncEnumerable<ChatResponseUpdate> GetStreamingResponseAsync(
        IEnumerable<ChatMessage> messages,
        ChatOptions? options = null,
        [EnumeratorCancellation] CancellationToken cancellationToken = default)
    {
        var list = messages as IReadOnlyList<ChatMessage> ?? messages.ToList();
        var trace = AiCallContext.Current;
        var switches = 0;

        while (true)
        {
            var lease = await pool.AcquireAsync(trace?.SessionKey, cancellationToken);
            var emitted = false;
            Exception? failure = null;
            IAsyncEnumerator<ChatResponseUpdate>? enumerator = null;

            try
            {
                ApplyProviderOptions(options, lease.Provider);
                trace?.Use(lease.Provider);

                enumerator = lease.Client
                    .GetStreamingResponseAsync(list, options, cancellationToken)
                    .GetAsyncEnumerator(cancellationToken);

                while (true)
                {
                    bool moved;

                    try
                    {
                        moved = await enumerator.MoveNextAsync();
                    }
                    catch (OperationCanceledException) when (cancellationToken.IsCancellationRequested)
                    {
                        throw;
                    }
                    catch (Exception ex)
                    {
                        failure = ex;
                        break;
                    }

                    if (!moved)
                        break;

                    emitted = true;
                    yield return enumerator.Current;
                }
            }
            finally
            {
                if (enumerator is not null)
                    await enumerator.DisposeAsync();

                lease.Dispose();
            }

            if (failure is null)
            {
                pool.ReportSuccess(lease);
                yield break;
            }

            var kind = Classify(failure);
            var failedCode = lease.Provider.Code;
            pool.ReportFailure(lease, kind, failure.Message);

            if (emitted || kind == AiProviderFailure.Fatal || switches >= MaxKeySwitches)
                ExceptionDispatchInfo.Capture(failure).Throw();

            switches++;
            logger.LogWarning(
                "AI 流式通道失败，切换下一个 code={Code} kind={Kind} switch={Switch} message={Message}",
                failedCode,
                kind,
                switches,
                failure.Message);

            await BackoffAsync(kind, switches, cancellationToken);
        }
    }

    /// <inheritdoc />
    public object? GetService(Type serviceType, object? serviceKey = null)
        => serviceKey is null && serviceType.IsInstanceOfType(this) ? this : null;

    /// <inheritdoc />
    public void Dispose()
    {
        // 通道客户端由池持有，这里不负责释放
    }

    /// <summary>按通道覆盖输出预算（防御历史数据里小于下限的值）</summary>
    private static void ApplyProviderOptions(ChatOptions? options, AiProviderSnapshot provider)
    {
        if (options is null || provider.MaxOutputTokens is not { } budget)
            return;

        options.MaxOutputTokens = Math.Max(budget, AiConstants.MinOutputTokens);
    }

    /// <summary>异常分类（决定冷却、失效还是直接放弃）</summary>
    private static AiProviderFailure Classify(Exception ex) => ex switch
    {
        ClientResultException { Status: 429 } => AiProviderFailure.Quota,
        ClientResultException { Status: 401 or 403 } => AiProviderFailure.Unauthorized,
        ClientResultException { Status: 400 or 404 or 422 } => AiProviderFailure.Misconfigured,
        ClientResultException { Status: >= 500 } => AiProviderFailure.Transient,
        ClientResultException => AiProviderFailure.Fatal,
        HttpRequestException => AiProviderFailure.Transient,
        TimeoutException => AiProviderFailure.Transient,
        _ => AiProviderFailure.Fatal
    };

    /// <summary>切换通道前的退避（限流/凭据/配置问题直接换，其它类型短暂等待）</summary>
    private static Task BackoffAsync(AiProviderFailure failure, int switches, CancellationToken cancellationToken)
        => failure is AiProviderFailure.Transient
            ? Task.Delay(TimeSpan.FromMilliseconds(500 * switches), cancellationToken)
            : Task.CompletedTask;
}
