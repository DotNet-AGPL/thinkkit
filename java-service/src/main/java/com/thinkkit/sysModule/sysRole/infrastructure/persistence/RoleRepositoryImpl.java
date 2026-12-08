package com.thinkkit.sysModule.sysRole.infrastructure.persistence;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysRole.domain.RoleRepository;
import com.thinkkit.sysModule.sysRole.infrastructure.mapper.RoleMapper;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

/**
 * 角色仓储实现（MyBatis-Plus）。
 */
@Repository
public class RoleRepositoryImpl extends BaseRepositoryImpl<Role, RoleMapper> implements RoleRepository {

    public RoleRepositoryImpl(RoleMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<Role> findAllEnabled() {
        return mapper.selectAllEnabledRoles();
    }

    @Override
    public int existsByCode(String code, String excludeCode) {
        return mapper.existsCode(code, excludeCode);
    }

    @Override
    public Paged<Role> findPage(String keyword, Boolean status, int pageNo, int size) {
        var result = mapper.selectRolePage(new Page<>(pageNo, size), keyword, status);
        return Paged.of(result.getRecords(), result.getTotal());
    }

    @Override
    public List<Role> findByUserCode(String userCode) {
        return mapper.selectRolesByUserCode(userCode);
    }

    @Override
    public List<Role> findByDeptCode(String deptCode) {
        return mapper.selectRolesByDeptCode(deptCode);
    }

    @Override
    public List<Role> findInheritedByUserCode(String userCode) {
        return mapper.selectInheritedRolesByUserCode(userCode);
    }

    @Override
    public List<Role> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return mapper.selectBatchIds(ids);
    }

    @Override
    public List<Role> findByCodes(Collection<String> codes) {
        if (codes == null || codes.isEmpty()) {
            return List.of();
        }
        return mapper.selectList(new MPJLambdaWrapper<Role>()
                .in(Role::getCode, codes)
                .eq(Role::getDeleted, false));
    }

    @Override
    public int insertOrRestore(Role role) {
        return mapper.insertOrRestore(role);
    }

    @Override
    public int clearHomeMenuCode(String roleCode) {
        return mapper.clearHomeMenuCodeByRoleCode(roleCode);
    }
}
