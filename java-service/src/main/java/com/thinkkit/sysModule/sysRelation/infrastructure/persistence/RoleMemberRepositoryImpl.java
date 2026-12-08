package com.thinkkit.sysModule.sysRelation.infrastructure.persistence;

import com.thinkkit.common.repository.BaseRepositoryImpl;
import com.thinkkit.common.scd2.Scd2Template;
import com.thinkkit.sysModule.sysRelation.domain.RoleMember;
import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.infrastructure.mapper.RoleMemberMapper;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 角色成员关系仓储实现（MyBatis-Plus）。
 */
@Repository
public class RoleMemberRepositoryImpl extends BaseRepositoryImpl<RoleMember, RoleMemberMapper>
        implements RoleMemberRepository {

    public RoleMemberRepositoryImpl(RoleMemberMapper mapper, Scd2Template scd2) {
        super(mapper, scd2);
    }

    @Override
    public Integer deleteByRoleCodeAndMemberCode(String roleCode, String memberCode,
                                                 RoleMember.MemberTypeEnum memberType) {
        return mapper.deleteByRoleCodeAndMemberCode(roleCode, memberCode, memberType);
    }

    @Override
    public int deleteAllByRoleCode(String roleCode) {
        return mapper.deleteAllByRoleCode(roleCode);
    }

    @Override
    public Integer batchInsert(List<RoleMember> roleMembers) {
        return mapper.batchInsert(roleMembers);
    }

    @Override
    public List<String> findRoleCodesByMemberCodesAndType(List<String> memberCodes,
                                                         RoleMember.MemberTypeEnum memberType) {
        return mapper.selectRoleCodesByMemberCodesAndType(memberCodes, memberType);
    }

    @Override
    public List<String> findRoleCodesByUserCode(String userCode) {
        return mapper.selectRoleCodesByUserCode(userCode);
    }

    @Override
    public List<String> findRoleCodesByDeptCodes(List<String> deptCodes) {
        return mapper.selectRoleCodesByDeptMemberCodes(deptCodes);
    }

    @Override
    public List<String> findRoleCodesByPostCodes(List<String> postCodes) {
        return mapper.selectRoleCodesByPostCodes(postCodes);
    }

    @Override
    public List<RoleManageVo.UserVo> findUsersByRoleCode(String roleCode) {
        return mapper.selectUsersByRoleCode(roleCode);
    }

    @Override
    public List<RoleManageVo.DepartmentVo> findDepartmentsByRoleCode(String roleCode) {
        return mapper.selectDepartmentsByRoleCode(roleCode);
    }

    @Override
    public List<RoleManageVo.PostVo> findPostsByRoleCode(String roleCode) {
        return mapper.selectPostsByRoleCode(roleCode);
    }

    @Override
    public Integer countUsersByRoleCode(String roleCode) {
        return mapper.selectUserCountByRoleCode(roleCode);
    }

    @Override
    public Integer countDepartmentsByRoleCode(String roleCode) {
        return mapper.selectDepartmentCountByRoleCode(roleCode);
    }
}
