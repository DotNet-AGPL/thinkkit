package com.thinkkit.sysModule.sysRelation.application;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.MenuRepository;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.PostRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMember;
import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenu;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import com.thinkkit.sysModule.sysRole.domain.Role;
import com.thinkkit.sysModule.sysRole.domain.RoleRepository;
import com.thinkkit.sysModule.sysRole.dto.RoleManageDto;
import com.thinkkit.sysModule.sysRole.vo.RoleManageVo;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import com.thinkkit.sysModule.sysMenu.vo.MenuManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 角色应用服务。
 * <p>实现 RBAC 权限控制核心逻辑：</p>
 * <ul>
 *   <li>用户最终权限 = 直接分配的角色权限 + 部门继承的角色权限</li>
 *   <li>直接分配：通过 sys_role_member 表关联</li>
 *   <li>部门继承：用户所在部门通过 sys_role_member 关联的角色</li>
 *   <li>权限合并时自动去重</li>
 * </ul>
 * <p>持久化细节全部由各 Repository 承担。</p>
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class RoleAppService {

    private final RoleRepository roleRepository;
    private final UserRepository userRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final RoleMemberRepository roleMemberRepository;
    private final MenuRepository menuRepository;
    private final DepartmentRepository departmentRepository;
    private final PostRepository postRepository;

    // ==================== 角色基础管理 ====================

    @Transactional
    public Role createRole(RoleManageDto.CreateDto dto) {
        var role = dto.toEntity();
        role.setStatus(dto.getStatus() != null ? dto.getStatus() : true);
        role.setSort(dto.getSort() != null ? dto.getSort() : 0);
        role.setDeleted(Boolean.FALSE);

        roleRepository.insertOrRestore(role);
        log.info("创建角色成功: code={}, name={}", role.getCode(), role.getName());

        updateMenusForRole(role.getCode(), dto.getMenuCodes());

        return role;
    }

    @Transactional
    public Role updateRole(String code, RoleManageDto.CreateDto dto) {
        var existingRole = roleRepository.findByCode(code);
        if (existingRole == null) {
            throw new BusinessException(4003, "角色不存在");
        }

        if (!existingRole.getCode().equals(dto.getCode())) {
            if (roleRepository.existsByCode(dto.getCode(), code) > 0) {
                throw new BusinessException(4001, "编码已存在");
            }
        }

        var role = existingRole.copy();
        dto.applyTo(role);
        roleRepository.update(existingRole, role);
        log.info("更新角色成功: code={}", role.getCode());

        updateMenusForRole(role.getCode(), dto.getMenuCodes());

        return existingRole;
    }

    @Transactional
    public void deleteRole(String code) {
        var role = roleRepository.findByCode(code);
        if (role == null) {
            throw new BusinessException(4003, "角色不存在");
        }

        roleRepository.deleteById(role.getId());
        log.info("删除角色成功: code={}", code);
    }

    public Role getRoleByCode(String code) {
        return roleRepository.findByCode(code);
    }

    public Page<RoleManageVo.DetailVo> getRolePage(int page, int size, String keyword, Boolean status) {
        var rolePage = roleRepository.findPage(keyword, status, page, size);

        var voList = rolePage.records().stream()
                .map(this::convertToPageVO)
                .toList();

        var resultPage = new Page<RoleManageVo.DetailVo>(page, size, rolePage.total());
        resultPage.setRecords(voList);
        return resultPage;
    }

    public List<RoleManageVo.DetailVo> getAllEnabledRoles() {
        var roles = roleRepository.findAllEnabled();
        return roles.stream()
                .map(this::convertToPageVO)
                .toList();
    }

    @Transactional
    public void updateRoleStatus(String code, Boolean status) {
        var role = roleRepository.findByCode(code);
        if (role == null) {
            throw new BusinessException(4003, "角色不存在");
        }

        var next = role.copy();
        next.setStatus(status);
        roleRepository.update(role, next);
        log.info("更新角色状态成功: code={}, status={}", code, status);
    }

    private void updateMenusForRole(String roleCode, List<String> menuCodes) {
        if (roleCode == null || roleCode.isEmpty() || menuCodes == null) {
            return;
        }

        var dbMenuCodes = roleMenuRepository.findMenuCodesByRoleCode(roleCode);

        var addRoleMenus = menuCodes.stream().filter(m -> !dbMenuCodes.contains(m)).map(m -> {
            var item = new RoleMenu();
            item.setCode(item.generateCode());
            item.setRoleCode(roleCode);
            item.setMenuCode(m);
            item.setCreateTime(LocalDateTime.now());
            return item;
        }).collect(Collectors.toList());

        var delRoleMenuCodes = dbMenuCodes.stream().filter(m -> !menuCodes.contains(m)).toList();

        if (!addRoleMenus.isEmpty()) {
            roleMenuRepository.batchInsert(addRoleMenus);
        }

        if (!delRoleMenuCodes.isEmpty()) {
            roleMenuRepository.deleteByRoleCodeAndMenuCodes(roleCode, delRoleMenuCodes);
        }
    }

    // ==================== 用户权限计算（核心功能） ====================

    public List<Long> getUserAllRoleIds(Long userId) {
        var user = userRepository.findById(userId);
        var userCode = user != null ? user.getCode() : "";

        var directRoleCodes = roleMemberRepository.findRoleCodesByUserCode(userCode);

        var userDepts = departmentRepository.findByUserCode(userCode);
        var deptCodes = userDepts.stream().map(Department::getCode).toList();
        var inheritedRoleCodes = new ArrayList<String>();
        if (!deptCodes.isEmpty()) {
            var deptRoles = roleMemberRepository.findRoleCodesByDeptCodes(deptCodes);
            inheritedRoleCodes.addAll(deptRoles);
        }

        var userPosts = postRepository.findByUserCode(userCode);
        var postCodes = userPosts.stream().map(Post::getCode).toList();
        var postRoleCodes = new ArrayList<String>();
        if (!postCodes.isEmpty()) {
            var postRoles = roleMemberRepository.findRoleCodesByPostCodes(postCodes);
            postRoleCodes.addAll(postRoles);
        }

        var roleCodeSet = new HashSet<String>();
        roleCodeSet.addAll(directRoleCodes);
        roleCodeSet.addAll(inheritedRoleCodes);
        roleCodeSet.addAll(postRoleCodes);

        if (roleCodeSet.isEmpty()) {
            return new ArrayList<>();
        }

        var roles = roleRepository.findByCodes(roleCodeSet);
        return roles.stream().map(Role::getId).toList();
    }

    public List<MenuManageVo.MenuVo> getUserMenus(Long userId) {
        if (isSuperAdmin(userId)) {
            return menuRepository.findAllEnabled().stream()
                    .map(m -> MenuManageVo.MenuVo.from(m))
                    .collect(Collectors.toList());
        }

        var roleIds = getUserAllRoleIds(userId);
        if (roleIds.isEmpty()) {
            return new ArrayList<>();
        }

        return getUserMenusByRoleIds(roleIds);
    }

    private List<MenuManageVo.MenuVo> getUserMenusByRoleIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }

        var roles = roleRepository.findByIds(roleIds);
        var roleCodes = roles.stream().map(Role::getCode).collect(Collectors.toList());

        return roleMenuRepository.findMenusByRoleCodes(roleCodes).stream()
                .map(MenuManageVo.MenuVo::from)
                .collect(Collectors.toList());
    }

    public List<String> getUserPermissions(Long userId) {
        if (isSuperAdmin(userId)) {
            return menuRepository.findAllPermissions();
        }

        var roleIds = getUserAllRoleIds(userId);
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }

        return getUserPermissionsByRoleIds(roleIds);
    }

    private List<String> getUserPermissionsByRoleIds(List<Long> roleIds) {
        if (CollectionUtils.isEmpty(roleIds)) {
            return new ArrayList<>();
        }

        var roles = roleRepository.findByIds(roleIds);
        var roleCodes = roles.stream().map(Role::getCode).collect(Collectors.toList());

        return roleMenuRepository.findPermissionsByRoleCodes(roleCodes);
    }

    public boolean hasPermission(Long userId, String permission) {
        if (!StringUtils.isNotBlank(permission)) {
            return false;
        }

        if (isSuperAdmin(userId)) {
            return true;
        }

        var permissions = getUserPermissions(userId);
        return permissions.contains(permission);
    }

    public boolean isSuperAdmin(Long userId) {
        var user = userRepository.findById(userId);
        return user != null && user.isAdmin();
    }

    // ==================== 角色-主页菜单关联 ====================

    @Transactional
    public void setRoleHomeMenu(String code, String menuCode) {
        var role = roleRepository.findByCode(code);
        if (role == null) {
            throw new BusinessException(4003, "角色不存在");
        }

        if (menuCode == null) {
            roleRepository.clearHomeMenuCode(code);
            log.info("清空角色主页菜单成功: code={}", code);
            return;
        }

        var menu = menuRepository.findByCode(menuCode);
        if (menu == null) {
            throw new BusinessException(4008, "菜单不存在: " + menuCode);
        }
        if (menu.getMenuType() != Menu.MenuTypeEnum.MENU) {
            throw new BusinessException(4009, "主页菜单必须是菜单类型");
        }

        var next = role.copy();
        next.setHomeMenuCode(menuCode);
        roleRepository.update(role, next);
        log.info("设置角色主页菜单成功: code={}, menuCode={}", code, menuCode);
    }

    public String getRoleHomeMenuCode(String code) {
        var role = roleRepository.findByCode(code);
        if (role == null) {
            return null;
        }
        return role.getHomeMenuCode();
    }

    // ==================== 按用户编码查询（业务主键 code） ====================

    /** 按用户编码解析用户 ID */
    private Long userIdByCode(String userCode) {
        if (StringUtils.isBlank(userCode)) {
            return null;
        }
        var user = userRepository.findByCode(userCode);
        return user != null ? user.getId() : null;
    }

    public List<MenuManageVo.MenuVo> getUserMenusByCode(String userCode) {
        var userId = userIdByCode(userCode);
        return userId == null ? Collections.emptyList() : getUserMenus(userId);
    }

    public List<String> getUserPermissionsByCode(String userCode) {
        var userId = userIdByCode(userCode);
        return userId == null ? Collections.emptyList() : getUserPermissions(userId);
    }

    public boolean hasPermissionByCode(String userCode, String permission) {
        var userId = userIdByCode(userCode);
        return userId != null && hasPermission(userId, permission);
    }

    public MenuManageVo.MenuVo getUserHomeMenuByCode(String userCode) {
        var userId = userIdByCode(userCode);
        return userId == null ? null : getUserHomeMenu(userId);
    }

    public MenuManageVo.MenuVo getUserHomeMenu(Long userId) {
        var roleIds = getUserAllRoleIds(userId);
        if (CollectionUtils.isEmpty(roleIds)) {
            return null;
        }

        var roles = roleRepository.findByIds(roleIds);
        var menuCodes = roles.stream()
                .filter(r -> r != null && r.getHomeMenuCode() != null && Boolean.TRUE.equals(r.getStatus()))
                .map(Role::getHomeMenuCode)
                .distinct()
                .collect(Collectors.toList());
        if (menuCodes.isEmpty()) {
            return null;
        }

        var menus = menuRepository.findByCodes(menuCodes);
        var menuMap = menus.stream()
                .filter(m -> m.getStatus() == true)
                .collect(Collectors.toMap(Menu::getCode, m -> m));

        for (var role : roles) {
            if (role != null && role.getHomeMenuCode() != null && Boolean.TRUE.equals(role.getStatus())) {
                var menu = menuMap.get(role.getHomeMenuCode());
                if (menu != null) {
                    return MenuManageVo.MenuVo.from(menu);
                }
            }
        }

        return null;
    }

    private RoleManageVo.DetailVo convertToPageVO(Role role) {
        var vo = RoleManageVo.DetailVo.from(role);

        if (role.getStatus() != null) {
            vo.setStatusName(role.getStatus() ? "启用" : "禁用");
        }

        return vo;
    }

    private RoleManageVo.DetailVo convertToVO(Role role) {
        var vo = RoleManageVo.DetailVo.from(role);

        if (role.getStatus() != null) {
            vo.setStatusName(Boolean.TRUE.equals(role.getStatus()) ? "启用" : "禁用");
        }

        if (role.getHomeMenuCode() != null) {
            var homeMenu = menuRepository.findByCode(role.getHomeMenuCode());
            if (homeMenu != null) {
                vo.setHomeMenuName(homeMenu.getName());
            }
        }

        vo.setUserCount(roleMemberRepository.countUsersByRoleCode(role.getCode()));
        vo.setDepartmentCount(roleMemberRepository.countDepartmentsByRoleCode(role.getCode()));

        vo.setMenuCodes(roleMenuRepository.findMenuCodesByRoleCode(role.getCode()));

        return vo;
    }

    private Map<String, Menu> buildMenuMap(List<Role> roles) {
        var menuCodes = roles.stream()
                .map(Role::getHomeMenuCode)
                .filter(Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (menuCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        return menuRepository.findByCodes(menuCodes).stream()
                .collect(Collectors.toMap(Menu::getCode, m -> m));
    }
}
