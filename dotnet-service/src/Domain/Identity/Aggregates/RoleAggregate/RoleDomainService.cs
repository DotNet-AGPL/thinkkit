using Domain.Common;
using Domain.Identity.Aggregates.MenuAggregate;

namespace Domain.Identity.Aggregates.RoleAggregate;

/// <summary>角色领域服务（首页菜单等跨对象规则）</summary>
[Scoped]
public class RoleDomainService
{
    private readonly IMenuRepository _menuRepository;

    public RoleDomainService(IMenuRepository menuRepository) => _menuRepository = menuRepository;

    /// <summary>校验：首页菜单存在，且为"菜单"类型</summary>
    public async Task EnsureHomeMenuEligibleAsync(string menuCode)
    {
        var menu = await _menuRepository.GetByCodeAsync(menuCode)
            ?? throw new BusinessException(404, "菜单不存在");

        menu.EnsureHomeEligible();
    }
}
