package com.thinkkit.sysModule.sysMenu.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysMenu.domain.Menu;
import com.thinkkit.sysModule.sysMenu.domain.Menu.MenuTypeEnum;
import com.thinkkit.sysModule.sysMenu.domain.MenuRepository;
import com.thinkkit.sysModule.sysMenu.dto.MenuManageDto;
import com.thinkkit.sysModule.sysMenu.vo.MenuManageVo;
import com.thinkkit.sysModule.sysRelation.domain.RoleMemberRepository;
import com.thinkkit.sysModule.sysRelation.domain.RoleMenuRepository;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartmentRepository;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 菜单应用服务。
 * <p>提供菜单的 CRUD 及树形结构管理；持久化细节由各 Repository 承担。</p>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MenuAppService {

    private final MenuRepository menuRepository;
    private final UserRepository userRepository;
    private final RoleMemberRepository roleMemberRepository;
    private final RoleMenuRepository roleMenuRepository;
    private final UserDepartmentRepository userDeptRepository;

    /** 顶级菜单父级编码（空字符串） */
    private static final String ROOT_PARENT_CODE = "";

    /** 判断是否为根节点标识 */
    private static boolean isRootCode(String parentCode) {
        return !StringUtils.isNotBlank(parentCode);
    }

    /**
     * 创建菜单
     *
     * @param menuDTO 菜单DTO
     * @return 创建的菜单
     */
    @Transactional
    public MenuManageVo.ListVo createMenu(MenuManageDto.SaveDto menuDTO) {
        // 校验菜单名称是否重复
        if (menuRepository.existsByNameAndParentCode(menuDTO.getName(), menuDTO.getParentCode(), null)) {
            throw new BusinessException(3001, "同一父菜单下菜单名称已存在");
        }

        // 校验父菜单是否存在
        var ancestors = (String) null;
        if (ROOT_PARENT_CODE.equals(menuDTO.getParentCode())) {
            ancestors = "";
        } else {
            var parentMenu = menuRepository.findByCode(menuDTO.getParentCode());
            if (parentMenu == null) {
                throw new BusinessException(3002, "父菜单不存在");
            }
            ancestors = parentMenu.getAncestors() == null || parentMenu.getAncestors().isEmpty()
                    ? parentMenu.getCode()
                    : parentMenu.getAncestors() + "," + parentMenu.getCode();
        }

        // 自动设置排序号
        if (menuDTO.getSort() == null) {
            var maxSort = menuRepository.maxSortByParentCode(menuDTO.getParentCode());
            menuDTO.setSort(maxSort + 1);
        }

        // 设置默认值
        if (menuDTO.getStatus() == null) {
            menuDTO.setStatus(true);
        }

        var menu = menuDTO.toEntity();
        menu.setAncestors(ancestors);

        // 生成 code（如果未提供）
        if (menu.getCode() == null || menu.getCode().isEmpty()) {
            var base = menu.generateCode();
            if (menuRepository.findByCode(base) == null) {
                menu.setCode(base);
            } else {
                // 冲突时追加序号
                var seq = 2;
                while (true) {
                    var code = base + "_" + seq;
                    if (menuRepository.findByCode(code) == null) {
                        menu.setCode(code);
                        break;
                    }
                    seq++;
                }
            }
        } else {
            // 校验 code 唯一性
            if (menuRepository.findByCode(menu.getCode()) != null) {
                throw new BusinessException(3009, "菜单编码已存在");
            }
        }

        menuRepository.insert(menu);

        log.info("菜单创建成功: {}", menu.getName());

        return convertToListVO(menu);
    }

    /**
     * 更新菜单
     *
     * @param menuDTO 菜单DTO
     * @return 更新后的菜单
     */
    @Transactional
    public MenuManageVo.ListVo updateMenu(MenuManageDto.SaveDto menuDTO) {
        if (menuDTO.getCode() == null || menuDTO.getCode().isEmpty()) {
            throw new BusinessException(3003, "菜单编码不能为空");
        }

        var existingMenu = menuRepository.findByCode(menuDTO.getCode());
        if (existingMenu == null) {
            throw new BusinessException(3004, "菜单不存在");
        }
        menuDTO.setId(existingMenu.getId());

        // 校验菜单名称是否重复
        if (!existingMenu.getName().equals(menuDTO.getName()) &&
                menuRepository.existsByNameAndParentCode(menuDTO.getName(), menuDTO.getParentCode(),
                        existingMenu.getId())) {
            throw new BusinessException(3001, "同一父菜单下菜单名称已存在");
        }

        // 校验父菜单是否存在，且不能将自己设为父菜单
        var newAncestors = (String) null;
        if (ROOT_PARENT_CODE.equals(menuDTO.getParentCode())) {
            newAncestors = "";
        } else {
            if (menuDTO.getParentCode().equals(existingMenu.getCode())) {
                throw new BusinessException(3005, "不能将自己设为父菜单");
            }
            // 检查是否将父菜单设置为自己的子菜单（循环引用）
            if (isChildMenu(existingMenu.getCode(), menuDTO.getParentCode())) {
                throw new BusinessException(3006, "不能将子菜单设为父菜单");
            }

            var parentMenu = menuRepository.findByCode(menuDTO.getParentCode());
            if (parentMenu == null) {
                throw new BusinessException(3002, "父菜单不存在");
            }
            newAncestors = parentMenu.getAncestors() == null || parentMenu.getAncestors().isEmpty()
                    ? parentMenu.getCode()
                    : parentMenu.getAncestors() + "," + parentMenu.getCode();
        }

        // 如果祖级路径发生变化，更新所有子菜单的 ancestors
        var oldAncestors = existingMenu.getAncestors();
        if (oldAncestors != null && !oldAncestors.equals(newAncestors)) {
            var oldPrefix = oldAncestors + "," + existingMenu.getCode();
            var newPrefix = newAncestors + "," + existingMenu.getCode();
            menuRepository.updateChildrenAncestors(oldPrefix, newPrefix);
        }

        var menu = existingMenu.copy();
        menuDTO.applyTo(menu);
        menu.setAncestors(newAncestors);

        menuRepository.update(existingMenu, menu);
        log.info("菜单更新成功: {}", menu.getName());

        return convertToListVO(menu);
    }

    /**
     * 删除菜单（逻辑删除）
     *
     * @param code 菜单编码
     */
    @Transactional
    public void deleteMenu(String code) {
        var menu = menuRepository.findByCode(code);
        if (menu == null) {
            throw new BusinessException(3004, "菜单不存在");
        }

        // 检查是否有子菜单
        var children = menuRepository.findByParentCode(menu.getCode());
        if (!CollectionUtils.isEmpty(children)) {
            throw new BusinessException(3007, "该菜单下存在子菜单，请先删除子菜单");
        }

        menuRepository.deleteById(menu.getId());
        log.info("菜单删除成功: {}", menu.getName());
    }

    /**
     * 批量删除菜单
     *
     * @param codes 菜单编码列表
     */
    @Transactional
    public void deleteMenus(List<String> codes) {
        for (var code : codes) {
            deleteMenu(code);
        }
    }

    /**
     * 根据编码查询菜单
     *
     * @param code 菜单编码
     * @return 菜单VO
     */
    public MenuManageVo.ListVo getMenuByCode(String code) {
        var menu = menuRepository.findByCode(code);
        if (menu == null) {
            throw new BusinessException(3004, "菜单不存在");
        }
        return convertToListVO(menu);
    }

    /**
     * 获取菜单树形结构（完整树）
     *
     * @return 菜单树列表
     */
    public List<MenuManageVo.MenuVo> getMenuTree() {
        var allMenus = menuRepository.findAllEnabled();
        return buildMenuTree(allMenus, null);
    }

    /**
     * 获取菜单树形结构（包含禁用菜单，用于管理后台）
     *
     * @return 菜单树列表
     */
    public List<MenuManageVo.MenuVo> getAllMenuTree() {
        var allMenus = menuRepository.findAllOrdered();
        return buildMenuTree(allMenus, null);
    }

    /**
     * 获取简化版菜单树（用于前端导航）
     *
     * @return 简化菜单树列表
     */
    public List<MenuManageVo.NavVo> getSimpleMenuTree() {
        var allMenus = menuRepository.findAllEnabledExcludeButton();
        return buildSimpleMenuTree(allMenus, null);
    }

    /**
     * 根据父菜单编码获取子菜单
     *
     * @param parentCode 父菜单编码
     * @return 子菜单列表
     */
    public List<MenuManageVo.ListVo> getChildrenByParentCode(String parentCode) {
        var children = menuRepository.findByParentCode(parentCode);
        var parentNameMap = buildParentNameMap(children);
        return children.stream()
                .map(menu -> convertToListVO(menu, parentNameMap))
                .collect(Collectors.toList());
    }

    /**
     * 根据菜单类型获取菜单列表
     *
     * @param menuType 菜单类型
     * @return 菜单列表
     */
    public List<MenuManageVo.ListVo> getMenusByType(MenuTypeEnum menuType) {
        var menus = menuRepository.findByMenuType(menuType);
        var parentNameMap = buildParentNameMap(menus);
        return menus.stream()
                .map(menu -> convertToListVO(menu, parentNameMap))
                .collect(Collectors.toList());
    }

    /**
     * 获取用户的菜单树（基于权限）
     *
     * @param userId 用户ID
     * @return 菜单树列表
     */
    public List<MenuManageVo.MenuVo> getUserMenuTree(Long userId) {
        // 检查用户是否为管理员
        var user = userRepository.findById(userId);
        if (user != null && user.isAdmin()) {
            return getMenuTree(); // 管理员返回所有菜单
        }
        var userMenus = selectMenusByUserId(userId);
        return buildMenuTree(userMenus, null);
    }

    /**
     * 获取当前登录用户的菜单树（基于权限）
     *
     * @return 菜单树列表
     */
    public List<MenuManageVo.MenuVo> getCurrentUserMenuTree() {
        var currentUser = getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException(3008, "用户未登录");
        }
        return getUserMenuTree(currentUser.getId());
    }

    /**
     * 获取当前登录用户的简化版菜单树（用于前端导航）
     *
     * @return 简化菜单树列表
     */
    public List<MenuManageVo.NavVo> getCurrentUserSimpleMenuTree() {
        var currentUser = getCurrentUser();
        if (currentUser == null) {
            throw new BusinessException(3008, "用户未登录");
        }
        // 管理员返回所有菜单
        if (currentUser.isAdmin()) {
            return getSimpleMenuTree();
        }
        var userMenus = selectMenusByUserId(currentUser.getId());
        return buildSimpleMenuTree(userMenus, null);
    }

    /**
     * 从 SecurityContext 获取当前登录用户
     *
     * @return 当前用户，未登录返回 null
     */
    private User getCurrentUser() {
        var authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof User) {
            return (User) authentication.getPrincipal();
        }
        return null;
    }

    /**
     * 更新菜单状态
     *
     * @param code   菜单编码
     * @param status 状态：false-禁用，true-启用
     */
    @Transactional
    public void updateMenuStatus(String code, Boolean status) {
        var menu = menuRepository.findByCode(code);
        if (menu == null) {
            throw new BusinessException(3004, "菜单不存在");
        }

        var next = menu.copy();
        next.setStatus(status);
        menuRepository.update(menu, next);
        log.info("菜单状态更新成功: {}, status: {}", menu.getName(), status);
    }

    /**
     * 更新菜单排序
     *
     * @param code 菜单编码
     * @param sort 排序号
     */
    @Transactional
    public void updateMenuSort(String code, Integer sort) {
        var menu = menuRepository.findByCode(code);
        if (menu == null) {
            throw new BusinessException(3004, "菜单不存在");
        }

        var next = menu.copy();
        next.setSort(sort);
        menuRepository.update(menu, next);
        log.info("菜单排序更新成功: {}, sort: {}", menu.getName(), sort);
    }

    /**
     * 检查目标菜单是否为源菜单的子菜单（迭代检查）
     *
     * @param sourceCode 源菜单编码
     * @param targetCode 目标菜单编码
     * @return true表示是子菜单
     */
    private boolean isChildMenu(String sourceCode, String targetCode) {
        var childCodes = menuRepository.childMenuCodes(sourceCode);
        return childCodes.contains(targetCode);
    }

    /**
     * 构建菜单树形结构（迭代）
     *
     * @param menus      所有菜单列表
     * @param parentCode 父菜单编码
     * @return 树形结构菜单列表
     */
    private List<MenuManageVo.MenuVo> buildMenuTree(List<Menu> menus, String parentCode) {
        if (CollectionUtils.isEmpty(menus)) {
            return Collections.emptyList();
        }

        // 预构建父菜单名称映射，避免 N+1 查询
        var parentNameMap = menus.stream()
                .collect(Collectors.toMap(Menu::getCode, Menu::getName));

        var childrenMap = menus.stream().sorted(Comparator.comparingInt(Menu::getSort))
                .collect(Collectors.groupingBy(Menu::getParentCode,
                        LinkedHashMap::new,
                        Collectors.mapping(menu -> convertToVO(menu, parentNameMap), Collectors.toList())));

        // 兼容 null、空字符串两种根节点场景
        var roots = (List<MenuManageVo.MenuVo>) null;
        if (isRootCode(parentCode)) {
            roots = new ArrayList<>();
            roots.addAll(childrenMap.getOrDefault(null, Collections.emptyList()));
            roots.addAll(childrenMap.getOrDefault("", Collections.emptyList()));
        } else {
            roots = childrenMap.getOrDefault(parentCode, Collections.emptyList());
        }

        var stack = new ArrayDeque<MenuManageVo.MenuVo>(roots);
        while (!stack.isEmpty()) {
            var node = stack.pop();
            var children = childrenMap.getOrDefault(node.getCode(), Collections.emptyList());
            node.setHasChildren(!CollectionUtils.isEmpty(children));
            node.setChildren(children);
            stack.addAll(children);
        }

        return roots;
    }

    /**
     * 构建简化版菜单树
     *
     * @param menus      所有菜单列表
     * @param parentCode 父菜单编码
     * @return 简化树形结构菜单列表
     */
    private List<MenuManageVo.NavVo> buildSimpleMenuTree(List<Menu> menus, String parentCode) {
        if (CollectionUtils.isEmpty(menus)) {
            return Collections.emptyList();
        }

        var childrenMap = menus.stream()
                .collect(Collectors.groupingBy(Menu::getParentCode,
                        Collectors.mapping(this::toSimpleMenuNavVo, Collectors.toList())));

        // 兼容 null、空字符串两种根节点场景
        var roots = (List<MenuManageVo.NavVo>) null;
        if (isRootCode(parentCode)) {
            roots = new ArrayList<>();
            roots.addAll(childrenMap.getOrDefault(null, Collections.emptyList()));
            roots.addAll(childrenMap.getOrDefault("", Collections.emptyList()));
        } else {
            roots = childrenMap.getOrDefault(parentCode, Collections.emptyList());
        }

        var stack = new ArrayDeque<MenuManageVo.NavVo>(roots);
        while (!stack.isEmpty()) {
            var node = stack.pop();
            var code = node.getCode();
            var children = childrenMap.getOrDefault(code, Collections.emptyList());
            if (!CollectionUtils.isEmpty(children)) {
                node.setChildren(children);
                stack.addAll(children);
            }
        }

        return roots;
    }

    private MenuManageVo.NavVo toSimpleMenuNavVo(Menu menu) {
        var vo = new MenuManageVo.NavVo();
        vo.setCode(menu.getCode());
        vo.setCode(menu.getCode());
        vo.setName(menu.getName());
        vo.setIcon(menu.getIcon());
        vo.setPath(menu.getPath());
        return vo;
    }

    /**
     * 将Menu实体转换为MenuManageVo.MenuVo
     *
     * @param menu          菜单实体
     * @param parentNameMap 父菜单编码 → 名称映射
     * @return 菜单VO
     */
    private MenuManageVo.MenuVo convertToVO(Menu menu, Map<String, String> parentNameMap) {
        var vo = MenuManageVo.MenuVo.from(menu);

        if (isRootCode(menu.getParentCode())) {
            vo.setParentName("根菜单");
        } else {
            vo.setParentName(parentNameMap.get(menu.getParentCode()));
        }

        return vo;
    }

    private MenuManageVo.ListVo convertToListVO(Menu menu, Map<String, String> parentNameMap) {
        var vo = MenuManageVo.ListVo.from(menu);
        if (menu.getParentCode() != null && !menu.getParentCode().isEmpty()) {
            vo.setParentName(parentNameMap.get(menu.getParentCode()));
        }
        return vo;
    }

    private MenuManageVo.ListVo convertToListVO(Menu menu) {
        var parentNameMap = Collections.<String, String>emptyMap();
        if (menu.getParentCode() != null && !menu.getParentCode().isEmpty() && !isRootCode(menu.getParentCode())) {
            var parent = menuRepository.findByCode(menu.getParentCode());
            if (parent != null) {
                parentNameMap = Map.of(menu.getParentCode(), parent.getName());
            }
        }
        return convertToListVO(menu, parentNameMap);
    }

    /**
     * 批量构建父菜单名称映射（批量查询父菜单，避免 N+1）
     */
    private Map<String, String> buildParentNameMap(List<Menu> menus) {
        if (CollectionUtils.isEmpty(menus)) {
            return Collections.emptyMap();
        }
        var parentCodes = menus.stream()
                .map(Menu::getParentCode)
                .filter(pc -> pc != null && !pc.isEmpty())
                .filter(pc -> !isRootCode(pc))
                .collect(Collectors.toSet());
        if (parentCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        var parents = menuRepository.findByCodes(new ArrayList<>(parentCodes));
        return parents.stream()
                .collect(Collectors.toMap(Menu::getCode, Menu::getName));
    }

    /**
     * 查询用户的菜单列表（基于角色权限）
     *
     * @param userId 用户ID
     * @return 菜单列表
     */
    private List<Menu> selectMenusByUserId(Long userId) {
        var user = userRepository.findById(userId);

        if (user == null) {
            return Collections.emptyList();
        }

        var userDeptList = userDeptRepository.findAllByUserCode(user.getCode());
        var userDeptCodes = userDeptList.stream().map(m -> m.getDeptCode()).collect(Collectors.toList());
        var userPostCodes = userDeptList.stream().map(m -> m.getPostCode()).collect(Collectors.toList());

        var deptRoleCodes = roleMemberRepository.findRoleCodesByDeptCodes(userDeptCodes);
        var postRoleCodes = roleMemberRepository.findRoleCodesByPostCodes(userPostCodes);
        var userRoleCodes = roleMemberRepository.findRoleCodesByUserCode(user.getCode());

        var roleCodes = Stream.of(deptRoleCodes, postRoleCodes, userRoleCodes)
                .flatMap(Collection::stream).distinct().collect(Collectors.toList());

        var menuCodes = roleMenuRepository.findMenuCodesByRoleCodes(roleCodes);

        return menuRepository.findByCodes(menuCodes).stream()
                .sorted(Comparator.comparingInt(Menu::getSort)).collect(Collectors.toList());
    }
}
