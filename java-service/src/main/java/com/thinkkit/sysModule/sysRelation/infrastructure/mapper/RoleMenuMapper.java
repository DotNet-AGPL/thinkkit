package com.thinkkit.sysModule.sysRelation.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenu;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysUser.domain.User;
import org.apache.commons.collections4.*;
import org.apache.ibatis.annotations.Mapper;

import java.util.Collections;
import java.util.List;

/**
 * 角色-菜单关系数据访问层
 **/
@Mapper
public interface RoleMenuMapper extends MPJBaseMapper<RoleMenu> {

    /**
     * 根据角色编码查询关联的菜单编码列表
     *
     * @param roleCode 角色编码
     * @return 菜单编码列表
     */
    default List<String> selectMenuCodesByRoleCode(String roleCode) {
        if (roleCode == null || roleCode.isEmpty()) {
            return Collections.emptyList();
        }

        return selectObjs(new MPJLambdaWrapper<RoleMenu>()
                .select(RoleMenu::getMenuCode).distinct()
                .eq(RoleMenu::getRoleCode, roleCode)
                .eq(RoleMenu::getDeleted, false));
    }

    /**
     * 根据角色编码列表查询关联的菜单编码列表
     *
     * @param roleCodes 角色编码列表
     * @return 菜单编码列表
     */
    default List<String> selectMenuCodesByRoleCodes(List<String> roleCodes) {
        if (CollectionUtils.isEmpty(roleCodes)) {
            return Collections.emptyList();
        }

        return selectObjs(new MPJLambdaWrapper<RoleMenu>()
                .select(RoleMenu::getMenuCode).distinct()
                .in(RoleMenu::getRoleCode, roleCodes)
                .eq(RoleMenu::getDeleted, false));
    }

    /**
     * 根据菜单编码查询关联的角色编码列表
     *
     * @param menuCode 菜单编码
     * @return 角色编码列表
     */
    default List<String> selectRoleCodesByMenuCode(String menuCode) {
        return selectObjs(new MPJLambdaWrapper<RoleMenu>()
                .select(RoleMenu::getRoleCode)
                .eq(RoleMenu::getMenuCode, menuCode)
                .eq(RoleMenu::getDeleted, false));
    }

    /**
     * 检查菜单是否已分配给指定角色
     *
     * @param roleCode 角色编码
     * @param menuCode 菜单编码
     * @return 数量
     */
    default Long countByRoleCodeAndMenuCode(String roleCode, String menuCode) {
        return selectCount(new MPJLambdaWrapper<RoleMenu>()
                .eq(RoleMenu::getRoleCode, roleCode)
                .eq(RoleMenu::getMenuCode, menuCode)
                .eq(RoleMenu::getDeleted, false));
    }

    /**
     * 根据角色编码和菜单编码删除关联
     *
     * @param roleCode 角色编码
     * @param menuCode 菜单编码
     * @return 影响行数
     */
    default int deleteByRoleCodeAndMenuCode(String roleCode, String menuCode) {
        return update(null, new LambdaUpdateWrapper<RoleMenu>()
                .eq(RoleMenu::getRoleCode, roleCode)
                .eq(RoleMenu::getMenuCode, menuCode)
                .set(RoleMenu::getDeleted, true));
    }

    /**
     * 根据角色编码和菜单编码列表批量删除关联
     *
     * @param roleCode 角色编码
     * @param menuCodes 菜单编码列表
     * @return 影响行数
     */
    default int deleteByRoleCodeAndMenuCodes(String roleCode, List<String> menuCodes) {
        if (CollectionUtils.isEmpty(menuCodes)) {
            return 0;
        }

        return update(null, new LambdaUpdateWrapper<RoleMenu>()
                .eq(RoleMenu::getRoleCode, roleCode)
                .in(RoleMenu::getMenuCode, menuCodes)
                .set(RoleMenu::getDeleted, true));
    }

    /**
     * 根据角色编码删除所有菜单关联
     *
     * @param roleCode 角色编码
     * @return 影响行数
     */
    default int deleteByRoleCode(String roleCode) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<RoleMenu>()
                .eq(RoleMenu::getRoleCode, roleCode)
                .set(RoleMenu::getDeleted, true)));
    }

    /**
     * 根据角色编码查询关联的菜单列表
     *
     * @param roleCode 角色编码
     * @return 角色-菜单关系列表
     */
    default List<RoleManageVo.MenuVo> selectRoleMenuVosByRoleCode(String roleCode) {
        var wrapper = new MPJLambdaWrapper<RoleMenu>()
            .selectAs(RoleMenu::getId, RoleManageVo.MenuVo::getId)
            .selectAs(RoleMenu::getRoleCode, RoleManageVo.MenuVo::getRoleCode)
            .selectAs(RoleMenu::getMenuCode, RoleManageVo.MenuVo::getMenuCode)
            .selectAs(Menu::getName, RoleManageVo.MenuVo::getMenuName)
            .selectAs(Menu::getMenuType, RoleManageVo.MenuVo::getMenuType)
            .selectAs(Menu::getPath, RoleManageVo.MenuVo::getPath)
            .selectAs(Menu::getIcon, RoleManageVo.MenuVo::getIcon)
            .selectAs(Menu::getPermission, RoleManageVo.MenuVo::getPermission)
            .selectAs(Menu::getParentCode, RoleManageVo.MenuVo::getParentCode)
            .selectAs(Menu::getAncestors, RoleManageVo.MenuVo::getAncestors)
            .selectAs(RoleMenu::getCreateTime, RoleManageVo.MenuVo::getCreateTime)
            .leftJoin(Role.class, Role::getCode, RoleMenu::getRoleCode)
            .leftJoin(Menu.class, Menu::getCode, RoleMenu::getMenuCode)
            .eq(RoleMenu::getRoleCode, roleCode)
            .eq(RoleMenu::getDeleted, false)
            .eq(Role::getDeleted, false)
            .eq(Menu::getDeleted, false)
            .orderByAsc(Menu::getSort, Menu::getId);
        
        return selectJoinList(RoleManageVo.MenuVo.class, wrapper);
    }

    /**
     * 根据角色编码列表查询所有关联的菜单
     *
     * @param roleCodes 角色编码列表
     * @return 菜单列表
     */
    default List<Menu> selectMenusByRoleCodes(List<String> roleCodes) {
        var wrapper = new MPJLambdaWrapper<RoleMenu>()
            .selectAll(Menu.class)
            .leftJoin(Menu.class, Menu::getCode, RoleMenu::getMenuCode)
            .in(RoleMenu::getRoleCode, roleCodes)
            .eq(Menu::getStatus, true)
            .eq(Menu::getDeleted, false)
            .eq(RoleMenu::getDeleted, false)
            .orderByAsc(Menu::getSort, Menu::getId);
        
        return selectJoinList(Menu.class, wrapper);
    }

    /**
     * 根据角色编码列表查询所有关联的权限标识
     *
     * @param roleCodes 角色编码列表
     * @return 权限标识列表
     */
    default List<String> selectPermissionsByRoleCodes(List<String> roleCodes) {
        var wrapper = new MPJLambdaWrapper<RoleMenu>()
            .select(Menu::getPermission).distinct()
            .leftJoin(Menu.class, Menu::getCode, RoleMenu::getMenuCode)
            .in(RoleMenu::getRoleCode, roleCodes)
            .isNotNull(Menu::getPermission)
            .ne(Menu::getPermission, "")
            .eq(Menu::getStatus, true)
            .eq(Menu::getDeleted, false)
            .eq(RoleMenu::getDeleted, false);

        return selectObjs(wrapper);
    }

    /**
     * 批量插入角色-菜单关系
     *
     * @param roleMenus 关系列表
     * @return 影响行数
     */
    default Integer batchInsert(List<RoleMenu> roleMenus) {
        if (roleMenus == null || roleMenus.isEmpty()) {
            return 0;
        }

        for (var roleMenu : roleMenus) {
            insert(roleMenu);
        }

        return roleMenus.size();
    }
}
