package com.thinkkit.sysModule.sysMenu.infrastructure.mapper;

import com.baomidou.mybatisplus.extension.plugins.pagination.*;
import com.github.yulichang.base.MPJBaseMapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import org.apache.commons.collections4.*;
import org.apache.ibatis.annotations.Mapper;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 菜单Mapper接口
 * 提供菜单数据的CRUD操作及树形结构查询
 */
@Mapper
public interface MenuMapper extends MPJBaseMapper<Menu> {

    /**
     * 根据父菜单编码查询子菜单列表
     *
     * @param parentCode 父菜单编码
     * @return 子菜单列表
     */
    default List<Menu> selectByParentCode(String parentCode) {
        var wrapper = new MPJLambdaWrapper<Menu>().orderByAsc(Menu::getSort);
        if (!StringUtils.isNotBlank(parentCode)) {
            wrapper.and(w -> w.isNull(Menu::getParentCode).or().eq(Menu::getParentCode, ""));
        } else {
            wrapper.eq(Menu::getParentCode, parentCode);
        }
        return selectList(wrapper);
    }

    /**
     * 根据菜单编码查询菜单
     *
     * @param code 菜单编码
     * @return 菜单信息
     */
    default Menu selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getCode, code));
    }

    /**
     * 查询所有启用的菜单（按排序号升序）
     *
     * @return 菜单列表
     */
    default List<Menu> selectAllEnabledMenus() {
        return selectList(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getStatus, true)
                .orderByAsc(Menu::getSort));
    }

    /**
     * 查询所有启用的菜单（排除按钮类型，用于首页导航）
     *
     * @return 菜单列表
     */
    default List<Menu> selectAllEnabledMenusExcludeButton() {
        return selectList(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getStatus, true)
                .ne(Menu::getMenuType, MenuTypeEnum.BUTTON)
                .orderByAsc(Menu::getSort));
    }

    /**
     * 根据菜单类型查询菜单列表
     *
     * @param menuType 菜单类型
     * @return 菜单列表
     */
    default List<Menu> selectByMenuType(MenuTypeEnum menuType) {
        return selectList(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getMenuType, menuType)
                .orderByAsc(Menu::getSort));
    }

    /**
     * 根据权限标识查询菜单
     *
     * @param permission 权限标识
     * @return 菜单信息
     */
    default Menu selectByPermission(String permission) {
        return selectOne(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getPermission, permission));
    }

    /**
     * 检查菜单名称是否已存在（同一父菜单下）
     *
     * @param name       菜单名称
     * @param parentCode 父菜单编码
     * @param excludeId  排除的菜单ID（用于更新时）
     * @return 存在返回true
     */
    default boolean existsByNameAndParentCode(String name,
                                              String parentCode,
                                              Long excludeId) {
        var wrapper = new MPJLambdaWrapper<Menu>().eq(Menu::getName, name);
        if (!StringUtils.isNotBlank(parentCode)) {
            wrapper.and(w -> w.isNull(Menu::getParentCode).or().eq(Menu::getParentCode, ""));
        } else {
            wrapper.eq(Menu::getParentCode, parentCode);
        }
        if (excludeId != null) {
            wrapper.ne(Menu::getId, excludeId);
        }
        return selectCount(wrapper) > 0;
    }

    /**
     * 查询菜单的最大排序号（用于新增时自动计算）
     *
     * @param parentCode 父菜单编码
     * @return 最大排序号
     */
    default Integer selectMaxSortByParentCode(String parentCode) {
        var wrapper = new MPJLambdaWrapper<Menu>()
                .selectAs(Menu::getSort, "sort")
                .orderByDesc(Menu::getSort);
        if (!StringUtils.isNotBlank(parentCode)) {
            wrapper.and(w -> w.isNull(Menu::getParentCode).or().eq(Menu::getParentCode, ""));
        } else {
            wrapper.eq(Menu::getParentCode, parentCode);
        }

        return selectMapsPage(new Page<>(1, 1), wrapper).getRecords().stream()
                .map(m -> MapUtils.getInteger(m, "sort"))
                .findFirst().orElse(0);
    }

    /**
     * 查询所有权限标识
     *
     * @return 权限标识列表
     */
    default List<String> selectAllPermissions() {
        return selectObjs(new MPJLambdaWrapper<Menu>()
                .select(Menu::getPermission)
                .isNotNull(Menu::getPermission)
                .ne(Menu::getPermission, ""));
    }

    /**
     * 获取子菜单编码列表（迭代法 BFS）
     *
     * @param menuCode 菜单编码
     * @return 子菜单编码列表（不含 menuCode 本身）
     */
    default List<String> getChildMenuCodes(String menuCode) {
        if (menuCode == null || menuCode.isEmpty()) {
            return Collections.emptyList();
        }

        var menuList = selectList(new MPJLambdaWrapper<Menu>()
                .select(Menu::getCode, Menu::getParentCode));

        var parentChildrenMap = menuList.stream()
                .filter(menu -> menu.getParentCode() != null && !menu.getParentCode().isEmpty())
                .collect(Collectors.groupingBy(
                        Menu::getParentCode,
                        Collectors.mapping(Menu::getCode, Collectors.toList())));

        var result = new ArrayList<String>();
        var queue = new ArrayDeque<String>();
        queue.offer(menuCode);

        while (!queue.isEmpty()) {
            var currentCode = queue.poll();
            var children = parentChildrenMap.get(currentCode);
            if (children != null && !children.isEmpty()) {
                result.addAll(children);
                queue.addAll(children);
            }
        }

        return result;
    }

    /**
     * 查询菜单列表
     *
     * @param ids ID列表
     * @return 菜单列表
     */
    default List<Menu> selectMenusByIds(List<Long> ids) {
        if (CollectionUtils.isEmpty(ids)) {
            return Collections.emptyList();
        }
        return selectList(new MPJLambdaWrapper<Menu>().in(Menu::getId, ids));
    }

    /**
     * 根据菜单编码列表查询菜单
     *
     * @param codes 菜单编码列表
     * @return 菜单列表
     */
    default List<Menu> selectMenusByCodes(List<String> codes) {
        if (CollectionUtils.isEmpty(codes)) {
            return Collections.emptyList();
        }
        return selectList(new MPJLambdaWrapper<Menu>().in(Menu::getCode, codes));
    }

    /**
     * 批量更新子菜单的祖级路径
     *
     * @param oldPrefix 原祖级路径前缀（如：ROOT,MENU_SYSTEM）
     * @param newPrefix 新祖级路径前缀（如：ROOT,MENU_ORG）
     * @return 影响行数
     */
    @org.apache.ibatis.annotations.Update("UPDATE sys_menus SET ancestors = CONCAT(#{newPrefix}, SUBSTRING(ancestors, LENGTH(#{oldPrefix}) + 1)) WHERE ancestors LIKE CONCAT(#{oldPrefix}, '%') AND deleted = 0")
    default int updateChildrenAncestors(String oldPrefix, String newPrefix) {
        return 0;
    }
}
