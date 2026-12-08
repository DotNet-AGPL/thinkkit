package com.thinkkit.sysModule.sysRelation.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysRelation.domain.RoleMember;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysUser.domain.User;
import org.apache.ibatis.annotations.Mapper;

import java.util.ArrayList;
import java.util.List;

/**
 * 角色成员关系数据访问层
 **/
@Mapper
public interface RoleMemberMapper extends MPJBaseMapper<RoleMember> {

    /**
     * 根据角色编码和成员编码删除关联
     *
     * @param roleCode   角色编码
     * @param memberCode   成员编码
     * @param memberType 成员类型
     * @return 影响行数
     */
    default Integer deleteByRoleCodeAndMemberCode(String roleCode, String memberCode, RoleMember.MemberTypeEnum memberType) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<RoleMember>()
                .eq(RoleMember::getRoleCode, roleCode)
                .eq(RoleMember::getMemberCode, memberCode)
                .eq(RoleMember::getMemberType, memberType)
                .set(RoleMember::getDeleted, true)));
    }

    /**
     * 清空角色的所有成员（USER + DEPARTMENT + POST）
     *
     * @param roleCode 角色编码
     * @return 影响行数
     */
    default int deleteAllByRoleCode(String roleCode) {
        return Math.toIntExact(update(null, new LambdaUpdateWrapper<RoleMember>()
                .eq(RoleMember::getRoleCode, roleCode)
                .set(RoleMember::getDeleted, true)));
    }

    /**
     * 批量插入角色-成员关系
     *
     * @param roleMembers 关系列表
     * @return 影响行数
     */
    default Integer batchInsert(List<RoleMember> roleMembers) {
        if (roleMembers == null || roleMembers.isEmpty()) {
            return 0;
        }
        var count = 0;
        for (var roleMember : roleMembers) {
            insert(roleMember);
            count++;
        }
        return count;
    }

    /**
     * 根据成员编码列表和成员类型查询角色编码列表
     *
     * @param memberCodes  成员编码列表
     * @param memberType 成员类型
     * @return 角色编码列表
     */
    default List<String> selectRoleCodesByMemberCodesAndType(List<String> memberCodes, RoleMember.MemberTypeEnum memberType) {
        if (memberCodes == null || memberCodes.isEmpty()) {
            return new ArrayList<>();
        }
        return selectObjs(new MPJLambdaWrapper<RoleMember>()
                .in(RoleMember::getMemberCode, memberCodes)
                .eq(RoleMember::getMemberType, memberType)
                .eq(RoleMember::getDeleted, false)
                .select(RoleMember::getRoleCode));
    }

    /**
     * 根据用户编码查询直接关联的角色编码列表
     *
     * @param userCode 用户编码
     * @return 角色编码列表
     */
    default List<String> selectRoleCodesByUserCode(String userCode) {
        return selectObjs(new MPJLambdaWrapper<RoleMember>()
                .eq(RoleMember::getMemberCode, userCode)
                .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.USER)
                .eq(RoleMember::getDeleted, false)
                .select(RoleMember::getRoleCode));
    }

    /**
     * 根据部门编码列表查询关联的角色编码列表
     *
     * @param deptCodes 部门编码列表
     * @return 角色编码列表
     */
    default List<String> selectRoleCodesByDeptMemberCodes(List<String> deptCodes) {
        return selectRoleCodesByMemberCodesAndType(deptCodes, RoleMember.MemberTypeEnum.DEPARTMENT);
    }

    /**
     * 根据岗位编码列表查询关联的角色编码列表
     *
     * @param postCodes 岗位编码列表
     * @return 角色编码列表
     */
    default List<String> selectRoleCodesByPostCodes(List<String> postCodes) {
        return selectRoleCodesByMemberCodesAndType(postCodes, RoleMember.MemberTypeEnum.POST);
    }

    /**
     * 根据角色编码查询用户列表（关联用户、部门信息）
     *
     * @param roleCode 角色编码
     * @return 用户列表
     */
    default List<RoleManageVo.UserVo> selectUsersByRoleCode(String roleCode) {
        var wrapper = new MPJLambdaWrapper<RoleMember>()
            .selectAs(RoleMember::getId, RoleManageVo.UserVo::getId)
            .selectAs(Role::getCode, RoleManageVo.UserVo::getCode)
            .selectAs(Role::getName, RoleManageVo.UserVo::getName)
            .selectAs(RoleMember::getMemberCode, RoleManageVo.UserVo::getUserCode)
            .selectAs(User::getCode, RoleManageVo.UserVo::getUserCode)
            .selectAs(User::getUsername, RoleManageVo.UserVo::getUsername)
            .selectAs(User::getNickname, RoleManageVo.UserVo::getNickname)
            .selectAs(Department::getName, RoleManageVo.UserVo::getDepartmentName)
            .selectAs(RoleMember::getCreateTime, RoleManageVo.UserVo::getCreateTime)
            .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
            .leftJoin(User.class, User::getCode, RoleMember::getMemberCode)
            .leftJoin(UserDepartment.class, UserDepartment::getUserCode, RoleMember::getMemberCode)
            .leftJoin(Department.class, Department::getId, UserDepartment::getDeptCode)
            .and(i -> i.eq(UserDepartment::getIsMain, true).or().isNull(UserDepartment::getId))
            .eq(RoleMember::getRoleCode, roleCode)
            .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.USER)
            .eq(RoleMember::getDeleted, false)
            .eq(Role::getDeleted, false)
            .eq(User::getDeleted, false)
            .orderByDesc(RoleMember::getCreateTime);

        return selectJoinList(RoleManageVo.UserVo.class, wrapper);
    }

    /**
     * 根据角色编码查询部门列表
     *
     * @param roleCode 角色编码
     * @return 部门列表
     */
    default List<RoleManageVo.DepartmentVo> selectDepartmentsByRoleCode(String roleCode) {
        var wrapper = new MPJLambdaWrapper<RoleMember>()
            .selectAs(RoleMember::getId, RoleManageVo.DepartmentVo::getId)
            .selectAs(Role::getCode, RoleManageVo.DepartmentVo::getCode)
            .selectAs(Role::getName, RoleManageVo.DepartmentVo::getName)
            .selectAs(RoleMember::getMemberCode, RoleManageVo.DepartmentVo::getDeptCode)
            .selectAs(Department::getName, RoleManageVo.DepartmentVo::getDepartmentName)
            .selectAs(Department::getCode, RoleManageVo.DepartmentVo::getDepartmentCode)
            .selectAs(Department::getParentCode, RoleManageVo.DepartmentVo::getParentCode)
            .selectAs(Department::getLeaderName, RoleManageVo.DepartmentVo::getLeaderName)
            .selectAs(RoleMember::getCreateTime, RoleManageVo.DepartmentVo::getCreateTime)
            .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
            .leftJoin(Department.class, Department::getCode, RoleMember::getMemberCode)
            .leftJoin(User.class, User::getCode, RoleMember::getCreateByCode)
            .eq(RoleMember::getRoleCode, roleCode)
            .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.DEPARTMENT)
            .eq(RoleMember::getDeleted, false)
            .eq(Role::getDeleted, false)
            .eq(Department::getDeleted, false)
            .orderByAsc(Department::getSort);

        return selectJoinList(RoleManageVo.DepartmentVo.class, wrapper);
    }

    /**
     * 根据角色编码查询岗位列表
     *
     * @param roleCode 角色编码
     * @return 岗位列表
     */
    default List<RoleManageVo.PostVo> selectPostsByRoleCode(String roleCode) {
        var wrapper = new MPJLambdaWrapper<RoleMember>()
                .selectAs(RoleMember::getId, RoleManageVo.PostVo::getId)
                .selectAs(Role::getCode, RoleManageVo.PostVo::getCode)
                .selectAs(RoleMember::getMemberCode, RoleManageVo.PostVo::getPostCode)
                .selectAs(Post::getCode, RoleManageVo.PostVo::getPostCode)
                .selectAs(Post::getName, RoleManageVo.PostVo::getPostName)
                .selectAs(Post::getCategory, RoleManageVo.PostVo::getPostCategory)
                .selectAs(Post::getLevel, RoleManageVo.PostVo::getPostLevel)
                .selectAs(Post::getDeptCode, RoleManageVo.PostVo::getDeptCode)
                .selectAs(Department::getName, RoleManageVo.PostVo::getDepartmentName)
                .selectAs(RoleMember::getCreateTime, RoleManageVo.PostVo::getCreateTime)
                .leftJoin(Role.class, Role::getCode, RoleMember::getRoleCode)
                .leftJoin(Post.class, Post::getCode, RoleMember::getMemberCode)
                .leftJoin(Department.class, Department::getCode, Post::getDeptCode)
                .eq(RoleMember::getRoleCode, roleCode)
                .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.POST)
                .eq(RoleMember::getDeleted, false)
                .eq(Post::getDeleted, false)
                .eq(Post::getStatus, Post.Status.ENABLED)
                .eq(Department::getDeleted, false)
                .orderByDesc(RoleMember::getCreateTime);

        return selectJoinList(RoleManageVo.PostVo.class, wrapper);
    }

    /**
     * 查询角色的用户数量
     *
     * @param roleCode 角色编码
     * @return 用户数量
     */
    default Integer selectUserCountByRoleCode(String roleCode) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<RoleMember>()
                .eq(RoleMember::getRoleCode, roleCode)
                .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.USER)
                .eq(RoleMember::getDeleted, false)));
    }

    /**
     * 查询角色的部门数量
     *
     * @param roleCode 角色编码
     * @return 部门数量
     */
    default Integer selectDepartmentCountByRoleCode(String roleCode) {
        return Math.toIntExact(selectCount(new MPJLambdaWrapper<RoleMember>()
                .eq(RoleMember::getRoleCode, roleCode)
                .eq(RoleMember::getMemberType, RoleMember.MemberTypeEnum.DEPARTMENT)
                .eq(RoleMember::getDeleted, false)));
    }
}
