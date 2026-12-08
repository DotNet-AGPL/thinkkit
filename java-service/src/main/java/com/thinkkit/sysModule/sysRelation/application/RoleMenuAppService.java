package com.thinkkit.sysModule.sysRelation.application;

import com.thinkkit.sysModule.sysMenu.domain.MenuRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 角色-菜单关系应用服务。
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleMenuAppService {

    private final RoleMenuRepository roleMenuRepository;
    private final MenuRepository menuRepository;

    /**
     * 从角色中移除单个菜单权限（级联删除子菜单）
     *
     * @param roleCode 角色编码
     * @param menuCode 菜单编码
     * @return 删除的菜单数量（包含子菜单）
     */
    @Transactional
    public int removeMenuFromRole(String roleCode, String menuCode) {
        if (roleCode == null || roleCode.isEmpty() || menuCode == null || menuCode.isEmpty()) {
            return 0;
        }

        var allMenuCodes = getAllChildMenuCodes(menuCode);
        return roleMenuRepository.deleteByRoleCodeAndMenuCodes(roleCode, allMenuCodes);
    }

    /**
     * 批量从角色中移除菜单权限
     *
     * @param roleCode  角色编码
     * @param menuCodes 菜单编码列表
     * @return 删除的菜单数量
     */
    @Transactional
    public int removeMenusFromRole(String roleCode, List<String> menuCodes) {
        if (roleCode == null || roleCode.isEmpty() || CollectionUtils.isEmpty(menuCodes)) {
            return 0;
        }

        var totalDeleted = 0;
        for (var menuCode : menuCodes) {
            totalDeleted += removeMenuFromRole(roleCode, menuCode);
        }

        return totalDeleted;
    }

    /**
     * 获取菜单的所有子菜单编码（包括后代）
     *
     * @param menuCode 菜单编码
     * @return 子菜单编码列表
     */
    public List<String> getAllChildMenuCodes(String menuCode) {
        if (menuCode == null || menuCode.isEmpty()) {
            return new ArrayList<>();
        }

        var result = new ArrayList<String>();
        result.add(menuCode);

        var childMenus = menuRepository.findByAncestorsContaining(menuCode);

        if (CollectionUtils.isNotEmpty(childMenus)) {
            var childCodes = childMenus.stream()
                    .map(com.thinkkit.sysModule.sysMenu.domain.Menu::getCode)
                    .collect(Collectors.toList());
            result.addAll(childCodes);
        }

        return result;
    }
}
