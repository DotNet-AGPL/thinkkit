package com.thinkkit.sysModule.sysRole.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysRelation.domain.RoleMember;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRole.domain.Role;
import org.apache.commons.lang3.StringUtils;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

/**
 * 角色数据访问层
 **/
@Mapper
public interface RoleMapper extends MPJBaseMapper<Role> {

    /**
     * 根据编码查询角色
     *
     * @param code 编码
     * @return 角色信息（可能为 null）
     */
    default Role selectByCode(String code) {
        if (code == null || code.isEmpty()) {
            return null;
        }
        
        return selectOne(new MPJLambdaWrapper<Role>()
                .eq(Role::getCode, code)
                .eq(Role::getDeleted, false));
    }

    /**
     * 查询所有启用的角色
     *
     * @return 角色列表
     */
    default List<Role> selectAllEnabledRoles() {
        return selectList(new LambdaUpdateWrapper<Role>()
                .eq(Role::getStatus, true)
                .eq(Role::getDeleted, false)
                .orderByAsc(Role::getSort)
                .orderByAsc(Role::getId));
    }

    /**
     * 检查编码是否已存在（排除指定ID）
     *
     * @param code 编码
     * @param excludeId 排除的角色ID
     * @return 是否存在
     */
    default Integer existsCode(String code, String excludeCode) {
        var wrapper = new MPJLambdaWrapper<Role>()
                .eq(Role::getCode, code)
                .eq(Role::getDeleted, false);
        if (excludeCode != null && !excludeCode.isEmpty()) {
            wrapper.ne(Role::getCode, excludeCode);
        }
        return Math.toIntExact(selectCount(wrapper));
    }

    /**
     * 分页查询角色列表
     *
     * @param page 分页参数
     * @param keyword 关键词（搜索编码、名称）
     * @param status 状态筛选
     * @return 分页结果
     */
    default Page<Role> selectRolePage(Page<Role> page, String keyword, Boolean status) {
        var wrapper = new MPJLambdaWrapper<Role>()
                .eq(Role::getDeleted, false);

        if (keyword != null && !keyword.isEmpty()) {
            wrapper.and(w -> w.like(Role::getCode, keyword)
                    .or().like(Role::getName, keyword));
        }
        if (status != null) {
            wrapper.eq(Role::getStatus, status);
        }

        wrapper.orderByAsc(Role::getSort, Role::getId);
        return selectPage(page, wrapper);
    }

    /**
     * 根据用户编码查询直接分配的角色
     *
     * @param userCode 用户编码
     * @return 角色列表
     */
    default List<Role> selectRolesByUserCode(String userCode) {
        var wrapper = new MPJLambdaWrapper<Role>()
            .selectAll(Role.class)
            .leftJoin(RoleMember.class, RoleMember::getRoleCode, Role::getCode)
            .eq(RoleMember::getMemberCode, userCode)
            .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.USER)
            .eq(Role::getStatus, true)
            .eq(Role::getDeleted, false)
            .eq(RoleMember::getDeleted, false)
            .orderByAsc(Role::getSort, Role::getId);
        
        return selectList(wrapper);
    }

    /**
     * 根据部门编码查询分配给该部门的角色
     *
     * @param deptCode 部门编码
     * @return 角色列表
     */
    default List<Role> selectRolesByDeptCode(String deptCode) {
        var wrapper = new MPJLambdaWrapper<Role>()
            .selectAll(Role.class)
            .leftJoin(RoleMember.class, RoleMember::getRoleCode, Role::getCode)
            .eq(RoleMember::getMemberCode, deptCode)
            .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.DEPARTMENT)
            .eq(Role::getStatus, true)
            .eq(Role::getDeleted, false)
            .eq(RoleMember::getDeleted, false)
            .orderByAsc(Role::getSort, Role::getId);
        
        return selectList(wrapper);
    }

    /**
     * 根据用户编码查询通过部门继承的所有角色
     *
     * @param userCode 用户编码
     * @return 角色列表
     */
    default List<Role> selectInheritedRolesByUserCode(String userCode) {
        var wrapper = new MPJLambdaWrapper<Role>()
            .selectAll(Role.class)
            .leftJoin(RoleMember.class, RoleMember::getRoleCode, Role::getCode)
            .leftJoin(UserDepartment.class, UserDepartment::getDeptCode, RoleMember::getMemberCode)
            .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.DEPARTMENT)
            .eq(UserDepartment::getUserCode, userCode)
            .eq(Role::getStatus, true)
            .eq(Role::getDeleted, false)
            .eq(RoleMember::getDeleted, false)
            .eq(UserDepartment::getDeleted, false)
            .orderByAsc(Role::getSort, Role::getId);
        
        return selectList(wrapper);
    }

    /**
     * 插入角色，如果编码已存在（包括已删除的），则恢复该角色并更新字段
     *
     * @param role 角色实体
     * @return 影响行数
     */
    default int insertOrRestore(Role role) {
        var existing = selectOne(new MPJLambdaWrapper<Role>()
                .eq(Role::getCode, role.getCode()));

        if (existing == null) {
            return insert(role);
        }

        return update(null, new LambdaUpdateWrapper<Role>()
                .eq(Role::getId, existing.getId())
                .set(Role::getName, role.getName())
                .set(Role::getDescription, role.getDescription())
                .set(Role::getStatus, role.getStatus())
                .set(Role::getSort, role.getSort())
                .set(Role::getHomeMenuCode, role.getHomeMenuCode())
                .set(Role::getDeleted, false)
                .set(Role::getUpdateTime, role.getUpdateTime())
                .set(Role::getUpdateByCode, role.getUpdateByCode()));
    }

    default int clearHomeMenuCodeByRoleCode(String roleCode) {
        return update(null, new LambdaUpdateWrapper<Role>()
                .eq(Role::getCode, roleCode)
                .eq(Role::getDeleted, false)
                .set(Role::getHomeMenuCode, StringUtils.EMPTY));
    }
}
