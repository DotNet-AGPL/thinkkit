using Domain.Ai.Aggregates.AiConversationAggregate;
using Domain.Common;
using Microsoft.EntityFrameworkCore;
using Microsoft.Extensions.AI;
using Microsoft.Extensions.Logging;
using Microsoft.Extensions.Options;
using Application.Ai.Options;

namespace Application.Ai.Services;

/// <summary>
/// 会话自动标题：把首问浓缩成短标题，供历史会话列表使用。
/// <para>后台执行、失败静默（标题为空时列表回落到首问），不阻塞对话。</para>
/// </summary>
[Scoped]
public class AiTitleGenerator
{
    private const int MaxTitleLength = 20;

    private const string TitlePrompt =
        "把用户的第一句提问浓缩成不超过 12 个汉字的中文短语，不要标点、不要引号，只输出短语本身。";

    private readonly IChatClient _client;
    private readonly IAiConversationRepository _conversationRepository;
    private readonly IUnitOfWork _unitOfWork;
    private readonly AiOptions _options;
    private readonly ILogger<AiTitleGenerator> _logger;

    /// <summary>构造函数</summary>
    public AiTitleGenerator(
        IChatClient client,
        IAiConversationRepository conversationRepository,
        IUnitOfWork unitOfWork,
        IOptions<AiOptions> options,
        ILogger<AiTitleGenerator> logger)
    {
        _client = client;
        _conversationRepository = conversationRepository;
        _unitOfWork = unitOfWork;
        _options = options.Value;
        _logger = logger;
    }

    /// <summary>为指定会话生成标题（已有自定义标题则跳过）</summary>
    public async Task GenerateAsync(string userCode, string sessionId, string question, CancellationToken cancellationToken)
    {
        if (!_options.Enabled || string.IsNullOrWhiteSpace(question))
            return;

        var conversation = await _conversationRepository.GetQueryable()
            .Current()
            .FirstOrDefaultAsync(x => x.SessionId == sessionId && x.UserCode == userCode, cancellationToken);

        if (conversation is null || !string.IsNullOrWhiteSpace(conversation.Title))
            return;

        var response = await _client.GetResponseAsync(
            [
                new ChatMessage(ChatRole.System, TitlePrompt),
                new ChatMessage(ChatRole.User, question)
            ],
            new ChatOptions { Temperature = AiConstants.ChatTemperature, MaxOutputTokens = AiConstants.TitleMaxOutputTokens },
            cancellationToken);

        var title = Clean(response.Text);
        if (string.IsNullOrEmpty(title))
        {
            _logger.LogWarning(
                "会话标题为空（模型未返回可用内容） session={SessionId} 原始长度={Length}",
                sessionId,
                response.Text?.Length ?? 0);
            return;
        }

        var next = conversation.Copy();
        next.Title = title;
        _conversationRepository.Update(conversation, next);
        await _unitOfWork.CommitAsync();

        _logger.LogDebug("会话标题已生成 session={SessionId} title={Title}", sessionId, title);
    }

    private static string? Clean(string? text)
    {
        if (string.IsNullOrWhiteSpace(text))
            return null;

        var title = text.Trim().Trim('"', '“', '”', '\'', '。', '，', '.', '？', '?', '！', '!', '：', ':');
        if (title.Length == 0)
            return null;

        return title.Length <= MaxTitleLength ? title : title[..MaxTitleLength];
    }
}
