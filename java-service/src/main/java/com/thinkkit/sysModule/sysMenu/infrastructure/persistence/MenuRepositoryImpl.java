package com.thinkkit.sysModule.sysMenu.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.MenuRepository;
import com.thinkkit.sysModule.sysMenu.infrastructure.mapper.MenuMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 菜单仓储实现（MyBatis-Plus）。
 */
@Repository
public class MenuRepositoryImpl extends BaseRepositoryImpl<Menu, MenuMapper> implements MenuRepository {

    public MenuRepositoryImpl(MenuMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<Menu> findByParentCode(String parentCode) {
        return mapper.selectByParentCode(parentCode);
    }

    @Override
    public List<Menu> findAllEnabled() {
        return mapper.selectAllEnabledMenus();
    }

    @Override
    public List<Menu> findAllEnabledExcludeButton() {
        return mapper.selectAllEnabledMenusExcludeButton();
    }

    @Override
    public List<Menu> findByMenuType(Menu.MenuTypeEnum menuType) {
        return mapper.selectByMenuType(menuType);
    }

    @Override
    public Menu findByPermission(String permission) {
        return mapper.selectByPermission(permission);
    }

    @Override
    public boolean existsByNameAndParentCode(String name, String parentCode, Long excludeId) {
        return mapper.existsByNameAndParentCode(name, parentCode, excludeId);
    }

    @Override
    public Integer maxSortByParentCode(String parentCode) {
        return mapper.selectMaxSortByParentCode(parentCode);
    }

    @Override
    public List<String> findAllPermissions() {
        return mapper.selectAllPermissions();
    }

    @Override
    public List<String> childMenuCodes(String menuCode) {
        return mapper.getChildMenuCodes(menuCode);
    }

    @Override
    public List<Menu> findByIds(List<Long> ids) {
        return mapper.selectMenusByIds(ids);
    }

    @Override
    public List<Menu> findByCodes(List<String> codes) {
        return mapper.selectMenusByCodes(codes);
    }

    @Override
    public List<Menu> findByAncestorsContaining(String menuCode) {
        return mapper.selectList(new MPJLambdaWrapper<Menu>()
                .like(Menu::getAncestors, menuCode)
                .eq(Menu::getDeleted, false)
                .eq(Menu::getStatus, true));
    }

    @Override
    public int updateChildrenAncestors(String oldPrefix, String newPrefix) {
        return mapper.updateChildrenAncestors(oldPrefix, newPrefix);
    }

    @Override
    public List<Menu> findAllOrdered() {
        return mapper.selectList(new MPJLambdaWrapper<Menu>()
                .eq(Menu::getDeleted, false)
                .orderByAsc(Menu::getSort)
                .orderByAsc(Menu::getId));
    }
}
