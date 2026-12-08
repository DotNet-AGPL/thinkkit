package com.thinkkit.sysModule.sysDept.domain;

import com.thinkkit.common.repository.BaseRepository;

import java.util.List;

/**
 * 部门仓储（领域接口）
 */
public interface DepartmentRepository extends BaseRepository<Department> {

    List<Department> findByParentCode(String parentCode);

    List<Department> findAllEnabled();

    List<Department> findByOrgType(Integer orgType);

    Department findMasterOrg();

    List<Department> findMasterOrgs();

    List<Department> findByLeaderCode(String leaderCode);

    boolean existsByNameAndParentCode(String name, String parentCode, Long excludeId);

    boolean existsByCode(String code, Long excludeId);

    Integer maxSortByParentCode(String parentCode);

    List<Department> findChildrenByAncestors(String ancestors);

    List<Department> findByCodes(List<String> codes);

    List<Department> findByIds(List<Long> ids);

    List<Department> findByUserCode(String userCode);

    List<Department> findByOrgCode(String orgCode);

    int updateChildrenAncestors(String oldAncestorsPrefix, String newAncestorsPrefix);

    List<Department> findDepartmentTree();

    List<String> childDeptCodes(String deptCode);

    /**
     * 全部部门（按 sort、id 升序；树构建用）
     */
    List<Department> findAllOrdered();
}
