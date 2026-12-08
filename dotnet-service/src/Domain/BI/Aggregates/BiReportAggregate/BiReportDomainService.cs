using Domain.Common;

namespace Domain.BI.Aggregates.BiReportAggregate;

/// <summary>BI 报表领域服务（报表编码唯一性）</summary>
[Scoped]
public class BiReportDomainService
{
    private readonly IBiReportRepository _repository;

    public BiReportDomainService(IBiReportRepository repository) => _repository = repository;

    /// <summary>校验：报表编码唯一</summary>
    public async Task EnsureCodeUniqueAsync(string code, string? excludeCode = null)
    {
        if (await _repository.ExistsByCodeAsync(code, excludeCode))
            throw new BusinessException(400, $"报表编码已存在: {code}");
    }
}
