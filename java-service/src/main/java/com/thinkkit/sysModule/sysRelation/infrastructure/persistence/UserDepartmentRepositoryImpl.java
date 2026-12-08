package com.thinkkit.sysModule.sysRelation.infrastructure.persistence;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartmentRepository;
import com.thinkkit.sysModule.sysRelation.infrastructure.mapper.UserDepartmentMapper;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 用户部门关系仓储实现（MyBatis-Plus）。
 */
@Repository
public class UserDepartmentRepositoryImpl extends BaseRepositoryImpl<UserDepartment, UserDepartmentMapper>
        implements UserDepartmentRepository {

    public UserDepartmentRepositoryImpl(UserDepartmentMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public List<UserDepartment> findByUserCode(String userCode) {
        return mapper.selectByUserCode(userCode);
    }

    @Override
    public List<UserDepartment> findByDeptCode(String deptCode) {
        return mapper.selectByDeptCode(deptCode);
    }

    @Override
    public UserDepartment findMainByUserCode(String userCode) {
        return mapper.selectMainDepartmentByUserCode(userCode);
    }

    @Override
    public List<UserDepartment> findMainByUserCodes(List<String> userCodes) {
        return mapper.selectMainDepartmentByUserCodes(userCodes);
    }

    @Override
    public List<UserDepartment> findAllByUserCode(String userCode) {
        return mapper.selectAllUserDeptByUserCode(userCode);
    }

    @Override
    public UserDepartment findByUserCodeAndDeptCode(String userCode, String deptCode) {
        return mapper.selectByUserCodeAndDeptCode(userCode, deptCode);
    }

    @Override
    public int clearMainByUserCode(String userCode) {
        return mapper.clearMainDepartmentByUserCode(userCode);
    }

    @Override
    public int countByUserCodeAndDeptCode(String userCode, String deptCode) {
        return mapper.countByUserCodeAndDeptCode(userCode, deptCode);
    }

    @Override
    public int countByUserCode(String userCode) {
        return mapper.countByUserCode(userCode);
    }

    @Override
    public int countByDeptCode(String deptCode) {
        return mapper.countByDeptCode(deptCode);
    }

    @Override
    public List<String> findDeptCodesByUserCode(String userCode) {
        return mapper.selectDeptCodesByUserCode(userCode);
    }

    @Override
    public List<UserDepartment> findByDeptCodes(List<String> deptCodes) {
        return mapper.selectByDeptCodes(deptCodes);
    }

    @Override
    public int countByUserCodeAndDeptCodeExcludeId(String userCode, String deptCode, Long excludeId) {
        return mapper.countByUserCodeAndDeptCodeExcludeId(userCode, deptCode, excludeId);
    }

    @Override
    public int batchInsert(List<UserDepartment> relations) {
        return mapper.batchInsert(relations);
    }

    @Override
    public int batchUpdate(List<UserDepartment> relations) {
        return mapper.batchUpdate(relations);
    }

    @Override
    public int deleteByUserCode(String userCode) {
        return mapper.deleteByUserCode(userCode);
    }

    @Override
    public int physicalDeleteByUserCode(String userCode) {
        return mapper.physicalDeleteByUserCode(userCode);
    }

    @Override
    public int deleteByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return 0;
        }
        return mapper.update(null, new LambdaUpdateWrapper<UserDepartment>()
                .in(UserDepartment::getId, ids)
                .set(UserDepartment::getDeleted, true));
    }
}
