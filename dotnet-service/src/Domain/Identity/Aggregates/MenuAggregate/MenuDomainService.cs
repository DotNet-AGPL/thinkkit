using Domain.Common;

namespace Domain.Identity.Aggregates.MenuAggregate;

/// <summary>菜单领域服务（跨对象 / 需查库的规则；仅用领域语义仓储方法）</summary>
[Scoped]
public class MenuDomainService
{
    private readonly IMenuRepository _menuRepository;

    public MenuDomainService(IMenuRepository menuRepository)
    {
        _menuRepository = menuRepository;
    }

    /// <summary>校验：可删除（无子菜单）</summary>
    public async Task EnsureDeletableAsync(Menu menu)
    {
        var children = await _menuRepository.GetChildrenAsync(menu.Code);
        if (children.Count > 0)
            throw new BusinessException(400, $"该菜单下存在 {children.Count} 个子菜单，请先处理后再删除");
    }
}
