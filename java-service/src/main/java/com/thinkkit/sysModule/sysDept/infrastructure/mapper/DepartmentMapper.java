package com.thinkkit.sysModule.sysDept.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import org.apache.ibatis.annotations.Mapper;

import java.util.ArrayList;
import java.util.ArrayDeque;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 部门Mapper接口
 * 提供部门数据的CRUD操作及树形结构查询
 */
@Mapper
public interface DepartmentMapper extends MPJBaseMapper<Department> {

    /**
     * 根据父部门编码查询子部门列表
     *
     * @param parentCode 父部门编码
     * @return 子部门列表
     */
    default List<Department> selectByParentCode(String parentCode) {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getParentCode, parentCode)
                .orderByAsc(Department::getSort));
    }

    /**
     * 查询所有启用的部门（按排序号升序）
     *
     * @return 部门列表
     */
    default List<Department> selectAllEnabledDepartments() {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getStatus, Department.Status.ENABLED)
                .orderByAsc(Department::getSort));
    }

    /**
     * 根据组织类型查询部门列表
     *
     * @param orgType 组织类型
     * @return 部门列表
     */
    default List<Department> selectByOrgType(Integer orgType) {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getOrgType, orgType)
                .orderByAsc(Department::getSort));
    }

    /**
     * 查询主组织
     *
     * @return 主组织信息
     */
    default Department selectMasterOrg() {
        var wrapper = new MPJLambdaWrapper<Department>()
                .eq(Department::getIsMasterOrg, true)
                .eq(Department::getStatus, Department.Status.ENABLED)
                .orderByAsc(Department::getSort);

        return selectPage(new Page<>(1, 1, false), wrapper).getRecords().stream().findFirst().orElse(null);
    }

    /**
     * 查询所有主组织列表
     *
     * @return 主组织列表
     */
    default List<Department> selectAllMasterOrgs() {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getIsMasterOrg, true)
                .eq(Department::getStatus, Department.Status.ENABLED)
                .orderByAsc(Department::getSort));
    }

    /**
     * 根据部门编码查询部门
     *
     * @param code 部门编码
     * @return 部门信息
     */
    default Department selectByCode(String code) {
        return selectOne(new MPJLambdaWrapper<Department>()
                .eq(Department::getCode, code));
    }

    /**
     * 根据负责人编码查询部门列表
     *
     * @param leaderCode 负责人编码
     * @return 部门列表
     */
    default List<Department> selectByLeaderCode(String leaderCode) {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getLeaderCode, leaderCode));
    }

    /**
     * 检查部门名称是否已存在（同一父部门下）
     *
     * @param name       部门名称
     * @param parentCode 父部门编码
     * @param excludeId  排除的部门ID（用于更新时）
     * @return 存在返回true
     */
    default boolean existsByNameAndParentCode(String name,
                                              String parentCode,
                                              Long excludeId) {
        var wrapper = new MPJLambdaWrapper<Department>()
                .eq(Department::getName, name)
                .eq(Department::getParentCode, parentCode);
        if (excludeId != null) {
            wrapper.ne(Department::getId, excludeId);
        }
        return selectCount(wrapper) > 0;
    }

    /**
     * 检查部门编码是否已存在
     *
     * @param code      部门编码
     * @param excludeId 排除的部门ID（用于更新时）
     * @return 存在返回true
     */
    default boolean existsByCode(String code, Long excludeId) {
        var wrapper = new MPJLambdaWrapper<Department>()
                .eq(Department::getCode, code);
        if (excludeId != null) {
            wrapper.ne(Department::getId, excludeId);
        }
        return selectCount(wrapper) > 0;
    }

    /**
     * 查询部门的最大排序号（用于新增时自动计算）
     *
     * @param parentCode 父部门编码
     * @return 最大排序号
     */
    default Integer selectMaxSortByParentCode(String parentCode) {
        var wrapper = new MPJLambdaWrapper<Department>()
                .eq(Department::getParentCode, parentCode)
                .orderByDesc(Department::getSort);

        return selectPage(new Page<>(1, 1, false), wrapper).getRecords().stream().map(Department::getSort).findFirst().orElse(0);
    }

    /**
     * 查询指定部门的所有子部门（包括间接子部门）
     *
     * @param ancestors 祖级路径前缀
     * @return 子部门列表
     */
    default List<Department> selectChildrenByAncestors(String ancestors) {
        return selectList(new MPJLambdaWrapper<Department>()
                .likeRight(Department::getAncestors, ancestors));
    }

    /**
     * 根据编码列表查询部门列表
     *
     * @param codes 部门编码列表
     * @return 部门列表
     */
    default List<Department> selectByCodes(List<String> codes) {
        return selectList(new MPJLambdaWrapper<Department>()
                .in(Department::getCode, codes));
    }

    /**
     * 根据ID列表查询部门
     *
     * @param ids ID列表
     * @return 部门列表
     */
    default List<Department> selectByIds(List<Long> ids) {
        return selectList(new MPJLambdaWrapper<Department>()
                .in(Department::getId, ids));
    }

    /**
     * 根据用户编码查询部门列表（通过 sys_user_department 关联）
     *
     * @param userCode 用户编码
     * @return 部门列表
     */
    default List<Department> selectByUserCode(String userCode) {
        return selectList(new MPJLambdaWrapper<Department>()
                .selectAll(Department.class)
                .leftJoin(UserDepartment.class, UserDepartment::getDeptCode, Department::getCode)
                .eq(UserDepartment::getUserCode, userCode)
                .eq(Department::getDeleted, false)
                .eq(UserDepartment::getDeleted, false));
    }

    /**
     * 根据组织编码查询该组织下的所有部门（包含子部门）
     *
     * @param orgCode 组织编码
     * @return 部门列表
     */
    default List<Department> selectByOrgCode(String orgCode) {
        var org = selectByCode(orgCode);
        if (org == null) {
            return List.of();
        }
        var prefix = org.getAncestors().isEmpty() ? org.getCode() : org.getAncestors() + "," + org.getCode();
        return selectList(new MPJLambdaWrapper<Department>()
                .likeRight(Department::getAncestors, prefix)
                .or()
                .eq(Department::getCode, orgCode));
    }

    /**
     * 批量更新子部门的祖级路径
     *
     * @param oldAncestorsPrefix 原祖级路径前缀
     * @param newAncestorsPrefix 新祖级路径前缀
     * @return 影响行数
     */
    default int updateChildrenAncestors(String oldAncestorsPrefix,
                                       String newAncestorsPrefix) {
        var children = selectList(new MPJLambdaWrapper<Department>()
                .likeRight(Department::getAncestors, oldAncestorsPrefix)
                .eq(Department::getDeleted, false));

        if (children.isEmpty()) {
            return 0;
        }

        var count = 0;
        for (var child : children) {
            var oldAncestors = child.getAncestors();
            var newAncestors = newAncestorsPrefix + oldAncestors.substring(oldAncestorsPrefix.length());
            update(null, new LambdaUpdateWrapper<Department>()
                    .eq(Department::getId, child.getId())
                    .set(Department::getAncestors, newAncestors));
            count++;
        }
        return count;
    }

    /**
     * 查询部门树（递归查询所有层级）
     *
     * @return 部门列表
     */
    default List<Department> selectDepartmentTree() {
        return selectList(new MPJLambdaWrapper<Department>()
                .eq(Department::getDeleted, false)
                .orderByAsc(Department::getSort)
                .orderByAsc(Department::getId));
    }

    /**
     * 获取子部门编码列表（迭代法）
     * @param deptCode 部门编码
     * @return 子部门编码列表（不含deptCode本身）
     */
    default List<String> getChildDeptCodes(String deptCode) {
        if (deptCode == null || deptCode.isEmpty()) {
            return Collections.emptyList();
        }

        // 获取部门数据
        var deptList = selectList(new MPJLambdaWrapper<Department>()
            .select(Department::getCode, Department::getParentCode)
            .eq(Department::getDeleted, Boolean.FALSE));

        // 部门数据转字典格式
        var parentChildrenMap = deptList.stream()
            .filter(dept -> dept.getParentCode() != null && !dept.getParentCode().isEmpty())
            .collect(Collectors.groupingBy(
                Department::getParentCode,
                Collectors.mapping(Department::getCode, Collectors.toList())
            ));

        // 使用迭代法获取子部门编码列表
        var result = new ArrayList<String>();
        var queue = new ArrayDeque<String>();
        queue.offer(deptCode);
        
        while (!queue.isEmpty()) {
            var currentCode = queue.poll();
            var children = parentChildrenMap.get(currentCode);
            if (children != null && !children.isEmpty()) {
                result.addAll(children);
                queue.addAll(children);
            }
        }
        
        return result;
    }
}
