package com.thinkkit.sysModule.sysRelation.domain;

import com.thinkkit.common.repository.BaseRepository;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;

import java.util.List;

/**
 * 角色成员关系仓储（领域接口）。
 */
public interface RoleMemberRepository extends BaseRepository<RoleMember> {

    /**
     * 删除角色-成员关联（逻辑删除）
     */
    Integer deleteByRoleCodeAndMemberCode(String roleCode, String memberCode, RoleMember.MemberTypeEnum memberType);

    /**
     * 清空角色所有成员
     */
    int deleteAllByRoleCode(String roleCode);

    /**
     * 批量插入
     */
    Integer batchInsert(List<RoleMember> roleMembers);

    /**
     * 按成员编码集合 + 类型查询角色编码
     */
    List<String> findRoleCodesByMemberCodesAndType(List<String> memberCodes, RoleMember.MemberTypeEnum memberType);

    /**
     * 用户直接关联的角色编码
     */
    List<String> findRoleCodesByUserCode(String userCode);

    /**
     * 部门关联的角色编码
     */
    List<String> findRoleCodesByDeptCodes(List<String> deptCodes);

    /**
     * 岗位关联的角色编码
     */
    List<String> findRoleCodesByPostCodes(List<String> postCodes);

    /**
     * 角色下的用户列表
     */
    List<RoleManageVo.UserVo> findUsersByRoleCode(String roleCode);

    /**
     * 角色下的部门列表
     */
    List<RoleManageVo.DepartmentVo> findDepartmentsByRoleCode(String roleCode);

    /**
     * 角色下的岗位列表
     */
    List<RoleManageVo.PostVo> findPostsByRoleCode(String roleCode);

    /**
     * 角色用户数量
     */
    Integer countUsersByRoleCode(String roleCode);

    /**
     * 角色部门数量
     */
    Integer countDepartmentsByRoleCode(String roleCode);
}
