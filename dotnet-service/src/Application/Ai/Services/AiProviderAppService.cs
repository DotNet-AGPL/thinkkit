using System.Diagnostics;
using System.Text.Json;
using Application.Ai.Caching;
using Application.Ai.Dto;
using Application.Ai.Events;
using Application.Ai.Options;
using Application.Ai.Vo;
using Domain.Ai.Aggregates.AiProviderAggregate;
using Domain.Common;
using Mediator;
using Microsoft.AspNetCore.Http;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Logging;

namespace Application.Ai.Services;

/// <summary>AI 模型通道管理（管理员维护：Key、并发、命中权重、启停、连通性测试）</summary>
[Scoped]
public class AiProviderAppService
{
    private readonly IAiProviderRepository _repository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly IMediator _mediator;
    private readonly AiProviderPool _pool;
    private readonly IAiChatClientFactory _clientFactory;
    private readonly ILogger<AiProviderAppService> _logger;

    /// <summary>构造函数</summary>
    public AiProviderAppService(
        IAiProviderRepository repository,
        IUnitOfWork unitOfWork,
        IMediator mediator,
        AiProviderPool pool,
        IAiChatClientFactory clientFactory,
        ILogger<AiProviderAppService> logger)
    {
        _repository = repository;
        _unitOfWork = unitOfWork;
        _mediator = mediator;
        _pool = pool;
        _clientFactory = clientFactory;
        _logger = logger;
    }

    /// <summary>通道列表（配置直查库 + 运行态取自池快照）</summary>
    public async Task<List<AiProviderVo.ProviderVo>> GetListAsync(CancellationToken cancellationToken = default)
    {
        var rows = await _repository.GetQueryable()
            .Current()
            .OrderBy(x => x.Code)
            .ToListAsync(cancellationToken);

        var runtime = _pool.Snapshot().ToDictionary(x => x.Config.Code, StringComparer.Ordinal);

        return rows.Select(row => ToVo(row, runtime.GetValueOrDefault(row.Code))).ToList();
    }

    /// <summary>新增通道</summary>
    public async Task<string> CreateAsync(
        AiProviderDto.SaveDto dto,
        string? userCode,
        CancellationToken cancellationToken = default)
    {
        var entity = new AiProvider();
        Apply(dto, entity);
        Validate(entity);

        entity.CreateByCode = userCode;
        entity.UpdateByCode = userCode;
        _repository.Add(entity);
        await _unitOfWork.CommitAsync();

        await NotifyAsync(entity.Code, AiProviderChangeAction.Created, cancellationToken);
        return entity.Code;
    }

    /// <summary>编辑通道（版本化：关旧开新）</summary>
    public async Task UpdateAsync(
        string code,
        AiProviderDto.SaveDto dto,
        string? userCode,
        CancellationToken cancellationToken = default)
    {
        var current = await GetCurrentAsync(code, cancellationToken);

        var next = current.Copy();
        Apply(dto, next);
        Validate(next);
        next.UpdateByCode = userCode;

        _repository.Update(current, next);
        await _unitOfWork.CommitAsync();

        await NotifyAsync(code, AiProviderChangeAction.Updated, cancellationToken);
    }

    /// <summary>启用 / 停用</summary>
    public async Task ToggleAsync(
        string code,
        bool enabled,
        string? userCode,
        CancellationToken cancellationToken = default)
    {
        var current = await GetCurrentAsync(code, cancellationToken);
        if (current.Enabled == enabled)
            return;

        var next = current.Copy();
        next.Enabled = enabled;
        next.UpdateByCode = userCode;

        _repository.Update(current, next);
        await _unitOfWork.CommitAsync();

        await NotifyAsync(code, AiProviderChangeAction.Updated, cancellationToken);
    }

    /// <summary>
    /// 连通性测试：用该通道自己的客户端发一条最小请求。
    /// <para>只验证能否通、耗时多少，不计入对话日志；停用的通道同样可测（便于先测后启用）。</para>
    /// </summary>
    public async Task<AiProviderVo.TestVo> TestAsync(string code, CancellationToken cancellationToken = default)
    {
        var current = await GetCurrentAsync(code, cancellationToken);
        var snapshot = AiProviderLoader.ToSnapshot(current);

        if (!snapshot.IsReady)
            return new AiProviderVo.TestVo { Ok = false, Error = "配置不完整（端点 / 模型 / Key 不能为空）" };

        var stopwatch = Stopwatch.StartNew();

        try
        {
            using var cts = CancellationTokenSource.CreateLinkedTokenSource(cancellationToken);
            cts.CancelAfter(TimeSpan.FromSeconds(20));

            // 与真实对话保持一致的会话头（OpenCode Go 缺 x-opencode-session 直接 400）
            using var session = AiSessionContext.Begin("ai-provider-test");

            var client = _clientFactory.Create(snapshot);
            var response = await client.GetResponseAsync(
                [new ChatMessage(ChatRole.User, "ping")],
                new ChatOptions { Temperature = 0f, MaxOutputTokens = AiConstants.MinOutputTokens },
                cts.Token);

            stopwatch.Stop();

            var text = response.Text ?? string.Empty;
            return new AiProviderVo.TestVo
            {
                Ok = true,
                DurationMs = stopwatch.ElapsedMilliseconds,
                Error = string.IsNullOrWhiteSpace(text) ? "通道可用，但未返回文本（可能是推理模型 token 预算偏小）" : null
            };
        }
        catch (Exception ex)
        {
            stopwatch.Stop();
            _logger.LogWarning(ex, "AI 通道连通性测试失败 code={Code}", code);

            return new AiProviderVo.TestVo
            {
                Ok = false,
                DurationMs = stopwatch.ElapsedMilliseconds,
                Error = Truncate(ex.Message, 300)
            };
        }
    }

    /// <summary>手动刷新缓存（绕过改库不生效的场景）</summary>
    public async Task ReloadAsync(CancellationToken cancellationToken = default)
    {
        await _mediator.Publish(new AiProviderChangedNotification(string.Empty, AiProviderChangeAction.ReloadRequested), cancellationToken);
    }

    // ==================== 内部 ====================

    private async Task<AiProvider> GetCurrentAsync(string code, CancellationToken cancellationToken)
    {
        var entity = await _repository.GetQueryable()
            .Current()
            .FirstOrDefaultAsync(x => x.Code == code, cancellationToken);

        return entity ?? throw new BusinessException(StatusCodes.Status404NotFound, "通道不存在");
    }

    /// <summary>事务提交后发布通知刷新缓存（顺序不能颠倒：缓存要读到已提交的数据）</summary>
    private async Task NotifyAsync(string code, AiProviderChangeAction action, CancellationToken cancellationToken)
    {
        await _mediator.Publish(new AiProviderChangedNotification(code, action), cancellationToken);

        // 配置（并发/Key/端点）变了，运行态按版本戳自动重建；这里顺带清掉该通道的会话粘性
        if (action == AiProviderChangeAction.Updated)
            _pool.ForgetSticky(code);
    }

    private static void Apply(AiProviderDto.SaveDto dto, AiProvider entity)
    {
        entity.Name = Trim(dto.Name);
        entity.SessionHeader = Trim(dto.SessionHeader);
        entity.BaseUrl = Trim(dto.BaseUrl);
        entity.Model = Trim(dto.Model);
        entity.ApiKey = Trim(dto.ApiKey);

        entity.MaxConcurrency = Math.Clamp(
            dto.MaxConcurrency,
            AiConstants.MinConcurrency,
            AiConstants.MaxConcurrency);

        entity.HitRate = Math.Clamp(dto.HitRate, AiConstants.MinHitRate, AiConstants.MaxHitRate);

        // 推理模型的思考 token 也计入输出预算，低于下限会返回空内容 → 保存时就抬到下限
        entity.MaxOutputTokens = dto.MaxOutputTokens is > 0
            ? Math.Max(dto.MaxOutputTokens.Value, AiConstants.MinOutputTokens)
            : null;

        entity.CooldownSeconds = dto.CooldownSeconds is > 0 ? dto.CooldownSeconds : null;
        entity.ExtraHeaders = Trim(dto.ExtraHeaders);
        entity.Enabled = dto.Enabled;
        entity.Remark = Trim(dto.Remark);
    }

    private static void Validate(AiProvider entity)
    {
        if (string.IsNullOrWhiteSpace(entity.BaseUrl))
            throw new BusinessException(StatusCodes.Status400BadRequest, "端点不能为空");

        if (!Uri.TryCreate(entity.BaseUrl, UriKind.Absolute, out var uri)
            || (uri.Scheme != Uri.UriSchemeHttp && uri.Scheme != Uri.UriSchemeHttps))
            throw new BusinessException(StatusCodes.Status400BadRequest, "端点必须是 http/https 绝对地址");

        if (string.IsNullOrWhiteSpace(entity.Model))
            throw new BusinessException(StatusCodes.Status400BadRequest, "模型标识不能为空");

        if (string.IsNullOrWhiteSpace(entity.ApiKey))
            throw new BusinessException(StatusCodes.Status400BadRequest, "API Key 不能为空");

        if (string.IsNullOrWhiteSpace(entity.ExtraHeaders))
            return;

        try
        {
            using var document = JsonDocument.Parse(entity.ExtraHeaders);
            if (document.RootElement.ValueKind != JsonValueKind.Object)
                throw new BusinessException(StatusCodes.Status400BadRequest, "额外请求头必须是 JSON 对象");
        }
        catch (JsonException)
        {
            throw new BusinessException(StatusCodes.Status400BadRequest, "额外请求头不是合法的 JSON");
        }
    }

    private static AiProviderVo.ProviderVo ToVo(AiProvider entity, AiProviderRuntime? runtime)
    {
        var status = !entity.Enabled
            ? "DISABLED"
            : runtime is null
                ? "OK"
                : runtime.Invalid
                    ? "INVALID"
                    : runtime.CoolingUntil is { } until && until > DateTime.Now
                        ? "COOLING"
                        : "OK";

        return new AiProviderVo.ProviderVo
        {
            Code = entity.Code,
            Name = entity.Name,
            SessionHeader = entity.SessionHeader,
            BaseUrl = entity.BaseUrl,
            Model = entity.Model,
            ApiKey = entity.ApiKey,
            MaxConcurrency = entity.MaxConcurrency,
            HitRate = entity.HitRate,
            MaxOutputTokens = entity.MaxOutputTokens,
            CooldownSeconds = entity.CooldownSeconds,
            ExtraHeaders = entity.ExtraHeaders,
            Enabled = entity.Enabled,
            Remark = entity.Remark,
            CreateTime = entity.CreateTime,
            Inflight = runtime?.Inflight ?? 0,
            Status = status,
            CoolingUntil = runtime?.CoolingUntil,
            LastUsedTime = runtime?.LastUsed,
            LastError = runtime?.LastError
        };
    }

    private static string? Trim(string? value)
        => string.IsNullOrWhiteSpace(value) ? null : value.Trim();

    private static string? Truncate(string? value, int max)
        => string.IsNullOrEmpty(value) || value.Length <= max ? value : value[..max];
}
