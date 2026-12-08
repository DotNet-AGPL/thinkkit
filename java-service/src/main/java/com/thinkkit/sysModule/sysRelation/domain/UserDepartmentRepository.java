package com.thinkkit.sysModule.sysRelation.domain;

import com.thinkkit.common.repository.BaseRepository;

import java.util.List;

/**
 * 用户部门关系仓储（领域接口）。
 */
public interface UserDepartmentRepository extends BaseRepository<UserDepartment> {

    List<UserDepartment> findByUserCode(String userCode);

    List<UserDepartment> findByDeptCode(String deptCode);

    UserDepartment findMainByUserCode(String userCode);

    List<UserDepartment> findMainByUserCodes(List<String> userCodes);

    List<UserDepartment> findAllByUserCode(String userCode);

    UserDepartment findByUserCodeAndDeptCode(String userCode, String deptCode);

    int clearMainByUserCode(String userCode);

    int countByUserCodeAndDeptCode(String userCode, String deptCode);

    int countByUserCode(String userCode);

    int countByDeptCode(String deptCode);

    List<String> findDeptCodesByUserCode(String userCode);

    List<UserDepartment> findByDeptCodes(List<String> deptCodes);

    int countByUserCodeAndDeptCodeExcludeId(String userCode, String deptCode, Long excludeId);

    int batchInsert(List<UserDepartment> relations);

    int batchUpdate(List<UserDepartment> relations);

    int deleteByUserCode(String userCode);

    int physicalDeleteByUserCode(String userCode);

    /**
     * 按主键集合批量逻辑删除
     */
    int deleteByIds(List<Long> ids);
}
