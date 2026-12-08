package com.thinkkit.sysModule.sysRelation.infrastructure.persistence;

import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenu;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import com.thinkkit.sysModule.sysRelation.infrastructure.mapper.RoleMenuMapper;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色-菜单关系仓储实现（MyBatis-Plus）。
 */
@Repository
public class RoleMenuRepositoryImpl extends BaseRepositoryImpl<RoleMenu, RoleMenuMapper>
        implements RoleMenuRepository {

    public RoleMenuRepositoryImpl(RoleMenuMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<String> findMenuCodesByRoleCode(String roleCode) {
        return mapper.selectMenuCodesByRoleCode(roleCode);
    }

    @Override
    public List<String> findMenuCodesByRoleCodes(List<String> roleCodes) {
        return mapper.selectMenuCodesByRoleCodes(roleCodes);
    }

    @Override
    public List<String> findRoleCodesByMenuCode(String menuCode) {
        return mapper.selectRoleCodesByMenuCode(menuCode);
    }

    @Override
    public Long countByRoleCodeAndMenuCode(String roleCode, String menuCode) {
        return mapper.countByRoleCodeAndMenuCode(roleCode, menuCode);
    }

    @Override
    public int deleteByRoleCodeAndMenuCode(String roleCode, String menuCode) {
        return mapper.deleteByRoleCodeAndMenuCode(roleCode, menuCode);
    }

    @Override
    public int deleteByRoleCodeAndMenuCodes(String roleCode, List<String> menuCodes) {
        return mapper.deleteByRoleCodeAndMenuCodes(roleCode, menuCodes);
    }

    @Override
    public int deleteByRoleCode(String roleCode) {
        return mapper.deleteByRoleCode(roleCode);
    }

    @Override
    public List<RoleManageVo.MenuVo> findRoleMenuViewsByRoleCode(String roleCode) {
        return mapper.selectRoleMenuVosByRoleCode(roleCode);
    }

    @Override
    public List<Menu> findMenusByRoleCodes(List<String> roleCodes) {
        return mapper.selectMenusByRoleCodes(roleCodes);
    }

    @Override
    public List<String> findPermissionsByRoleCodes(List<String> roleCodes) {
        return mapper.selectPermissionsByRoleCodes(roleCodes);
    }

    @Override
    public Integer batchInsert(List<RoleMenu> roleMenus) {
        return mapper.batchInsert(roleMenus);
    }
}
