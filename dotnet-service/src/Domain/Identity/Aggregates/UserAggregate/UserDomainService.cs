using Domain.Common;

namespace Domain.Identity.Aggregates.UserAggregate;

/// <summary>用户领域服务（用户名唯一性等需查库规则）</summary>
[Scoped]
public class UserDomainService
{
    private readonly IUserRepository _repository;

    public UserDomainService(IUserRepository repository) => _repository = repository;

    /// <summary>校验：用户名唯一</summary>
    public async Task EnsureUsernameUniqueAsync(string username)
    {
        if (await _repository.ExistsByUsernameAsync(username))
            throw new BusinessException(400, "用户名已存在");
    }
}
