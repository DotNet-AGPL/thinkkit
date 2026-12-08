package com.thinkkit.sysModule.sysMenu.domain;

import com.thinkkit.common.repository.BaseRepository;

import java.util.List;

/**
 * 菜单仓储（领域接口）。
 */
public interface MenuRepository extends BaseRepository<Menu> {

    List<Menu> findByParentCode(String parentCode);

    List<Menu> findAllEnabled();

    List<Menu> findAllEnabledExcludeButton();

    List<Menu> findByMenuType(Menu.MenuTypeEnum menuType);

    Menu findByPermission(String permission);

    boolean existsByNameAndParentCode(String name, String parentCode, Long excludeId);

    Integer maxSortByParentCode(String parentCode);

    List<String> findAllPermissions();

    List<String> childMenuCodes(String menuCode);

    List<Menu> findByIds(List<Long> ids);

    List<Menu> findByCodes(List<String> codes);

    /**
     * 祖先路径包含指定菜单编码的菜单（启用、未删除）
     */
    List<Menu> findByAncestorsContaining(String menuCode);

    int updateChildrenAncestors(String oldPrefix, String newPrefix);

    /**
     * 全部未删除菜单（按 sort/id 升序）
     */
    List<Menu> findAllOrdered();
}
