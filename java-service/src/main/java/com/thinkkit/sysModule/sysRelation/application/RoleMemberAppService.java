package com.thinkkit.sysModule.sysRelation.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysPost.domain.PostRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMember;
import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenu;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import com.thinkkit.sysModule.sysRole.dto.RoleManageDto;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import com.thinkkit.sysModule.sysRole.domain.RoleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 角色成员应用服务。
 * <p>负责任务编排与事务边界，持久化细节由 RoleMember/RoleMenu 仓储承担。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleMemberAppService {

    private final RoleMemberRepository roleMemberRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final RoleRepository roleRepository;
    private final DepartmentRepository departmentRepository;
    private final PostRepository postRepository;

    @Transactional
    public void removeUserFromRole(String roleCode, String userCode) {
        roleMemberRepository.deleteByRoleCodeAndMemberCode(roleCode, userCode, RoleMember.MemberTypeEnum.USER);
        log.info("从角色移除用户成功: code={}, userCode={}", roleCode, userCode);
    }

    public List<RoleManageVo.UserVo> getRoleUsers(String roleCode) {
        return roleMemberRepository.findUsersByRoleCode(roleCode);
    }

    @Transactional
    public void clearRoleMembers(String roleCode) {
        roleMemberRepository.deleteAllByRoleCode(roleCode);
        log.info("清空角色所有成员成功: code={}", roleCode);
    }

    @Transactional
    public void removeDepartmentFromRole(String roleCode, String deptCode) {
        var department = departmentRepository.findByCode(deptCode);
        if (department == null) {
            throw new BusinessException(4007, "部门不存在: " + deptCode);
        }
        roleMemberRepository.deleteByRoleCodeAndMemberCode(roleCode, department.getCode(),
                RoleMember.MemberTypeEnum.DEPARTMENT);
        log.info("从角色移除部门成功: code={}, deptCode={}", roleCode, deptCode);
    }

    public List<RoleManageVo.DepartmentVo> getRoleDepartments(String roleCode) {
        return roleMemberRepository.findDepartmentsByRoleCode(roleCode);
    }

    @Transactional
    public void removePostFromRole(String roleCode, String postCode) {
        var post = postRepository.findByCode(postCode);
        if (post == null) {
            throw new BusinessException(5005, "岗位不存在: " + postCode);
        }
        roleMemberRepository.deleteByRoleCodeAndMemberCode(roleCode, post.getCode(), RoleMember.MemberTypeEnum.POST);
        log.info("从角色移除岗位成功: code={}, postCode={}", roleCode, postCode);
    }

    public List<RoleManageVo.PostVo> getRolePosts(String roleCode) {
        return roleMemberRepository.findPostsByRoleCode(roleCode);
    }

    @Transactional
    public void syncRoleMembers(RoleManageDto.SyncMembersDto request) {
        if (request.getUserCodes() != null) {
            syncMemberType(request.getRoleCode(), request.getUserCodes(), RoleMember.MemberTypeEnum.USER);
        }
        if (request.getDeptCodes() != null) {
            syncMemberType(request.getRoleCode(), request.getDeptCodes(), RoleMember.MemberTypeEnum.DEPARTMENT);
        }
        if (request.getPostCodes() != null) {
            syncMemberType(request.getRoleCode(), request.getPostCodes(), RoleMember.MemberTypeEnum.POST);
        }
        log.info("同步角色成员成功: code={}", request.getRoleCode());
    }

    private void syncMemberType(String roleCode, RoleManageDto.CodeChangesDto changes,
                                RoleMember.MemberTypeEnum type) {
        for (var code : changes.getAdd()) {
            var relation = new RoleMember();
            relation.setRoleCode(roleCode);
            relation.setMemberCode(code);
            relation.setMemberType(type);
            relation.setCreateTime(LocalDateTime.now());
            roleMemberRepository.insert(relation);
        }
        for (var code : changes.getRemove()) {
            roleMemberRepository.deleteByRoleCodeAndMemberCode(roleCode, code, type);
        }
    }

    @Transactional
    public void assignMenusToRole(RoleManageDto.AssignMenusDto dto) {
        var role = roleRepository.findByCode(dto.getRoleCode());
        if (role == null) {
            throw new BusinessException(4003, "角色不存在");
        }

        roleMenuRepository.deleteByRoleCode(dto.getRoleCode());
        if (!CollectionUtils.isEmpty(dto.getMenuCodes())) {
            var addRoleMenus = dto.getMenuCodes().stream()
                    .map(menuCode -> {
                        var rm = new RoleMenu();
                        rm.setRoleCode(dto.getRoleCode());
                        rm.setMenuCode(menuCode);
                        rm.setCreateTime(LocalDateTime.now());
                        return rm;
                    })
                    .toList();
            roleMenuRepository.batchInsert(addRoleMenus);
        }
        log.info("为角色分配菜单成功: code={}, menuCount={}", dto.getRoleCode(),
                dto.getMenuCodes() != null ? dto.getMenuCodes().size() : 0);
    }

    public List<RoleManageVo.MenuVo> getRoleMenus(String roleCode) {
        return roleMenuRepository.findRoleMenuViewsByRoleCode(roleCode);
    }

    public List<String> getRoleMenuCodes(String roleCode) {
        return roleMenuRepository.findMenuCodesByRoleCode(roleCode);
    }

    @Transactional
    public void clearRoleMenus(String roleCode) {
        roleMenuRepository.deleteByRoleCode(roleCode);
    }
}
