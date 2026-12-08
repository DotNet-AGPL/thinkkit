using Domain.Identity.Aggregates.RoleAggregate;
using Application.Identity.Menus.Dto;
using Application.Identity.Menus.Vo;
using Application.Identity.Roles.Services;
using Domain.Common;
using Domain.Identity.Aggregates.MenuAggregate;

using Microsoft.AspNetCore.Http;
namespace Application.Identity.Menus.Services;

/// <summary>菜单服务</summary>
[Scoped]
public class MenuAppService
{
    private readonly IMenuRepository _menuRepository;
    private readonly MenuDomainService _menuDomainService;
    private readonly UserMenuGrantDomainService _userMenuGrant;
    private readonly IUnitOfWork _unitOfWork;

    public MenuAppService(
        IMenuRepository menuRepository,
        MenuDomainService menuDomainService,
        UserMenuGrantDomainService userMenuGrant,
        IUnitOfWork unitOfWork)
    {
        _menuRepository = menuRepository;
        _menuDomainService = menuDomainService;
        _userMenuGrant = userMenuGrant;
        _unitOfWork = unitOfWork;
    }

    /// <summary>获取当前用户导航菜单树（基于权限）</summary>
    public async Task<List<MenuManageVo.NavVo>> GetCurrentUserNavAsync(string userCode)
    {
        var userMenus = await _userMenuGrant.GetUserMenusAsync(userCode);
        return MenuManageVo.NavVo.BuildTree(userMenus);
    }

    /// <summary>获取菜单树（仅启用）</summary>
    public async Task<List<MenuManageVo.MenuVo>> GetTreeAsync()
    {
        var menus = await _menuRepository.GetTreeAsync();
        return MenuManageVo.MenuVo.BuildTree(menus);
    }

    /// <summary>获取完整菜单树（含禁用）</summary>
    public async Task<List<MenuManageVo.MenuVo>> GetTreeAllAsync()
    {
        var menus = await _menuRepository.GetTreeAllAsync();
        return MenuManageVo.MenuVo.BuildTree(menus);
    }

    /// <summary>获取指定用户的菜单树（基于权限）</summary>
    public async Task<List<MenuManageVo.MenuVo>> GetUserMenuTreeAsync(string userCode)
    {
        var menus = await _userMenuGrant.GetUserMenusAsync(userCode);
        return MenuManageVo.MenuVo.BuildTree(menus);
    }

    /// <summary>创建菜单</summary>
    public async Task<MenuManageVo.ListVo> CreateAsync(MenuManageDto.SaveDto dto)
    {
        var menu = dto.ToEntity();

        _menuRepository.Add(menu);
        await _unitOfWork.CommitAsync();
        return MenuManageVo.ListVo.From(menu);
    }

    /// <summary>更新菜单</summary>
    public async Task UpdateAsync(string code, MenuManageDto.SaveDto dto)
    {
        var menu = await _menuRepository.GetByCodeAsync(code);
        if (menu == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "菜单不存在");

        var next = menu.Copy();
        dto.ApplyTo(next);

        _menuRepository.Update(menu, next);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>删除菜单</summary>
    public async Task DeleteAsync(string code)
    {
        var menu = await _menuRepository.GetByCodeAsync(code);
        if (menu == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "菜单不存在");

        // C：存在子菜单时禁止删除
        await _menuDomainService.EnsureDeletableAsync(menu);

        _menuRepository.Delete(menu);
        await _unitOfWork.CommitAsync();
    }

    /// <summary>切换菜单状态</summary>
    public async Task ToggleStatusAsync(string code, bool status)
    {
        var menu = await _menuRepository.GetByCodeAsync(code);
        if (menu == null)
            throw new BusinessException(StatusCodes.Status404NotFound, "菜单不存在");

        var next = menu.Copy();
        next.Status = status;
        _menuRepository.Update(menu, next);
        await _unitOfWork.CommitAsync();
    }

}