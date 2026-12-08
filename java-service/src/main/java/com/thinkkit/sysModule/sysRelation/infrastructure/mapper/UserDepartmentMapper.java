package com.thinkkit.sysModule.sysRelation.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.*;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysRelation.domain.*;
import org.apache.ibatis.annotations.Mapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 用户部门关系Mapper接口
 **/
@Mapper
public interface UserDepartmentMapper extends MPJBaseMapper<UserDepartment> {

    /**
     * 根据用户编码查询部门关系列表
     *
     * @param userCode 用户编码
     * @return 部门关系列表
     */
    default List<UserDepartment> selectByUserCode(String userCode) {
        return selectList(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false)
                .orderByDesc(UserDepartment::getIsMain)
                .orderByAsc(UserDepartment::getSort)
                .orderByAsc(UserDepartment::getCreateTime));
    }

    /**
     * 根据部门编码查询用户关系列表
     *
     * @param deptCode 部门编码
     * @return 用户部门关系列表
     */
    default List<UserDepartment> selectByDeptCode(String deptCode) {
        return selectList(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getDeptCode, deptCode)
                .eq(UserDepartment::getDeleted, false)
                .orderByAsc(UserDepartment::getSort)
                .orderByAsc(UserDepartment::getCreateTime));
    }

    /**
     * 查询用户的主部门关系
     *
     * @param userId 用户ID
     * @return 主部门关系
     */
    default UserDepartment selectMainDepartmentByUserCode(String userCode) {
        var wrapper = new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getIsMain, true)
                .eq(UserDepartment::getDeleted, false);

        return selectPage(new Page<>(1,1), wrapper).getRecords().stream()
                .findFirst().orElse(null);
    }

    /**
     * 查询用户的主部门关系
     *
     * @param userIds 用户ID列表
     * @return 主部门关系
     */
    default List<UserDepartment> selectMainDepartmentByUserCodes(List<String> userCodes) {
        if (userCodes == null || userCodes.isEmpty()) {
            return new ArrayList<>();
        };

        var wrapper = new MPJLambdaWrapper<UserDepartment>()
                .in(UserDepartment::getUserCode, userCodes)
                .eq(UserDepartment::getIsMain, true)
                .eq(UserDepartment::getDeleted, false);

        return selectList(wrapper);
    }

    /**
     * 查询用户的所有部门关系
     *
     * @param userId 用户ID
     * @return 所有部门关系
     */
    default List<UserDepartment> selectAllUserDeptByUserCode(String userCode) {
        return selectList(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false));
    }

    /**
     * 查询用户在指定部门的关系
     *
     * @param userId 用户ID
     * @param departmentId 部门ID
     * @return 部门关系
     */
    default UserDepartment selectByUserCodeAndDeptCode(String userCode, String deptCode) {
        var wrapper = new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeptCode, deptCode)
                .eq(UserDepartment::getDeleted, false);

        return selectPage(new Page<>(1, 1, false), wrapper).getRecords().stream()
                .findFirst().orElse(null);
    }

    /**
     * 将用户的所有部门设为非主部门
     *
     * @param userId 用户ID
     * @return 更新记录数
     */
    default int clearMainDepartmentByUserCode(String userCode) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false)
                .set(UserDepartment::getIsMain, false)));
    }

    /**
     * 统计用户在指定部门的关系数量
     *
     * @param userId 用户ID
     * @param departmentId 部门ID
     * @return 数量
     */
    default int countByUserCodeAndDeptCode(String userCode, String deptCode) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeptCode, deptCode)
                .eq(UserDepartment::getDeleted, false)));
    }

    /**
     * 统计用户的部门数量
     *
     * @param userId 用户ID
     * @return 部门数量
     */
    default int countByUserCode(String userCode) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false)));
    }

    /**
     * 统计部门下的用户数量
     *
     * @param departmentId 部门ID
     * @return 用户数量
     */
    default int countByDeptCode(String deptCode) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getDeptCode, deptCode)
                .eq(UserDepartment::getDeleted, false)));
    }

    /**
     * 查询用户的所有部门编码列表
     *
     * @param userId 用户ID
     * @return 部门编码列表
     */
    default List<String> selectDeptCodesByUserCode(String userCode) {
        return selectObjs(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false)
                .select(UserDepartment::getDeptCode));
    }

    /**
     * 根据部门编码列表查询用户关系列表
     *
     * @param deptCodes 部门编码列表
     * @return 用户部门关系列表
     */
    default List<UserDepartment> selectByDeptCodes(List<String> deptCodes) {
        return selectList(new MPJLambdaWrapper<UserDepartment>()
                .in(UserDepartment::getDeptCode, deptCodes)
                .eq(UserDepartment::getDeleted, false));
    }

    /**
     * 统计用户在指定部门的关系数量（排除指定ID，用于更新时校验）
     *
     * @param userId 用户ID
     * @param departmentId 部门ID
     * @param excludeId 排除的关系ID
     * @return 数量
     */
    default int countByUserCodeAndDeptCodeExcludeId(String userCode, String deptCode, Long excludeId) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeptCode, deptCode)
                .eq(UserDepartment::getDeleted, false)
                .ne(UserDepartment::getId, excludeId)));
    }

    /**
     * 批量插入用户部门关系
     *
     * @param relations 关系列表
     * @return 插入记录数
     */
    default int batchInsert(List<UserDepartment> relations) {
        if (relations == null || relations.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var relation : relations) {
            insert(relation);
            count++;
        }
        return count;
    }

    /**
     * 批量更新用户部门关系
     *
     * @param relations 关系列表
     * @return 更新记录数
     */
    default int batchUpdate(List<UserDepartment> relations) {
        if (relations == null || relations.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var relation : relations) {
            var wrapper = new LambdaUpdateWrapper<UserDepartment>()
                    .eq(UserDepartment::getId, relation.getId())
                    .eq(UserDepartment::getDeleted, false);
            if (relation.getDeptCode() != null) {
                wrapper.set(UserDepartment::getDeptCode, relation.getDeptCode());
            }
            if (relation.getOrgCode() != null) {
                wrapper.set(UserDepartment::getOrgCode, relation.getOrgCode());
            }
            if (relation.getPostCode() != null) {
                wrapper.set(UserDepartment::getPostCode, relation.getPostCode());
            }
            wrapper.set(UserDepartment::getIsMain, relation.getIsMain());
            if (relation.getPostName() != null) {
                wrapper.set(UserDepartment::getPostName, relation.getPostName());
            }
            if (relation.getDirectSuperiorCode() != null) {
                wrapper.set(UserDepartment::getDirectSuperiorCode, relation.getDirectSuperiorCode());
            }
            if (relation.getSort() != null) {
                wrapper.set(UserDepartment::getSort, relation.getSort());
            }
            if (relation.getRemark() != null) {
                wrapper.set(UserDepartment::getRemark, relation.getRemark());
            }
            if (relation.getUpdateByCode() != null) {
                wrapper.set(UserDepartment::getUpdateByCode, relation.getUpdateByCode());
            }
            wrapper.set(UserDepartment::getUpdateTime, java.time.LocalDateTime.now());
            if (update(null, wrapper) > 0) {
                count++;
            }
        }
        return count;
    }

    /**
     * 根据用户ID删除所有部门关系（逻辑删除）
     *
     * @param userId 用户ID
     * @return 删除记录数
     */
    default int deleteByUserCode(String userCode) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)
                .eq(UserDepartment::getDeleted, false)
                .set(UserDepartment::getDeleted, true)));
    }

    /**
     * 根据用户ID物理删除所有部门关系（用于批量更新时避免唯一索引冲突）
     *
     * @param userId 用户ID
     * @return 删除记录数
     */
    default int physicalDeleteByUserCode(String userCode) {
        return Math.toIntExact(delete(new MPJLambdaWrapper<UserDepartment>()
                .eq(UserDepartment::getUserCode, userCode)));
    }

}
