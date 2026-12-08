package com.thinkkit.sysModule.sysDept.infrastructure.persistence;

import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysDept.infrastructure.mapper.DepartmentMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 部门仓储实现（MyBatis-Plus，查询逻辑全部收敛在此）
 */
@Repository
public class DepartmentRepositoryImpl extends BaseRepositoryImpl<Department, DepartmentMapper>
        implements DepartmentRepository {

    public DepartmentRepositoryImpl(DepartmentMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<Department> findByParentCode(String parentCode) {
        return mapper.selectByParentCode(parentCode);
    }

    @Override
    public List<Department> findAllEnabled() {
        return mapper.selectAllEnabledDepartments();
    }

    @Override
    public List<Department> findByOrgType(Integer orgType) {
        return mapper.selectByOrgType(orgType);
    }

    @Override
    public Department findMasterOrg() {
        return mapper.selectMasterOrg();
    }

    @Override
    public List<Department> findMasterOrgs() {
        return mapper.selectAllMasterOrgs();
    }

    @Override
    public List<Department> findByLeaderCode(String leaderCode) {
        return mapper.selectByLeaderCode(leaderCode);
    }

    @Override
    public boolean existsByNameAndParentCode(String name, String parentCode, Long excludeId) {
        return mapper.existsByNameAndParentCode(name, parentCode, excludeId);
    }

    @Override
    public boolean existsByCode(String code, Long excludeId) {
        return mapper.existsByCode(code, excludeId);
    }

    @Override
    public Integer maxSortByParentCode(String parentCode) {
        return mapper.selectMaxSortByParentCode(parentCode);
    }

    @Override
    public List<Department> findChildrenByAncestors(String ancestors) {
        return mapper.selectChildrenByAncestors(ancestors);
    }

    @Override
    public List<Department> findByCodes(List<String> codes) {
        return mapper.selectByCodes(codes);
    }

    @Override
    public List<Department> findByIds(List<Long> ids) {
        return mapper.selectByIds(ids);
    }

    @Override
    public List<Department> findByUserCode(String userCode) {
        return mapper.selectByUserCode(userCode);
    }

    @Override
    public List<Department> findByOrgCode(String orgCode) {
        return mapper.selectByOrgCode(orgCode);
    }

    @Override
    public int updateChildrenAncestors(String oldAncestorsPrefix, String newAncestorsPrefix) {
        return mapper.updateChildrenAncestors(oldAncestorsPrefix, newAncestorsPrefix);
    }

    @Override
    public List<Department> findDepartmentTree() {
        return mapper.selectDepartmentTree();
    }

    @Override
    public List<String> childDeptCodes(String deptCode) {
        return mapper.getChildDeptCodes(deptCode);
    }

    @Override
    public List<Department> findAllOrdered() {
        return mapper.selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getDeleted, false)
                .orderByAsc(Department::getSort)
                .orderByAsc(Department::getId));
    }
}
