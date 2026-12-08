package com.thinkkit.sysModule.sysRelation.domain;

import com.thinkkit.common.repository.BaseRepository;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;

import java.util.List;

/**
 * 角色-菜单关系仓储（领域接口）。
 */
public interface RoleMenuRepository extends BaseRepository<RoleMenu> {

    /**
     * 角色关联的菜单编码（去重）
     */
    List<String> findMenuCodesByRoleCode(String roleCode);

    /**
     * 角色编码集合关联的菜单编码（去重）
     */
    List<String> findMenuCodesByRoleCodes(List<String> roleCodes);

    /**
     * 菜单关联的角色编码
     */
    List<String> findRoleCodesByMenuCode(String menuCode);

    /**
     * 角色是否已关联菜单
     */
    Long countByRoleCodeAndMenuCode(String roleCode, String menuCode);

    /**
     * 删除角色-菜单关联（逻辑删除）
     */
    int deleteByRoleCodeAndMenuCode(String roleCode, String menuCode);

    /**
     * 批量删除角色-菜单关联（逻辑删除）
     */
    int deleteByRoleCodeAndMenuCodes(String roleCode, List<String> menuCodes);

    /**
     * 删除角色所有菜单关联（逻辑删除）
     */
    int deleteByRoleCode(String roleCode);

    /**
     * 角色菜单列表（带菜单详细信息）
     */
    List<RoleManageVo.MenuVo> findRoleMenuViewsByRoleCode(String roleCode);

    /**
     * 角色编码集合关联的菜单（仅启用、未删除）
     */
    List<Menu> findMenusByRoleCodes(List<String> roleCodes);

    /**
     * 角色编码集合关联的权限标识（去重）
     */
    List<String> findPermissionsByRoleCodes(List<String> roleCodes);

    /**
     * 批量插入
     */
    Integer batchInsert(List<RoleMenu> roleMenus);
}
