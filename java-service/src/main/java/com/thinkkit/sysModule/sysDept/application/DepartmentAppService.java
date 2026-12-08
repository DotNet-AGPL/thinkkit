package com.thinkkit.sysModule.sysDept.application;

import com.thinkkit.common.scd2.Scd2Template;
import com.github.yulichang.base.MPJBaseServiceImpl;
import com.thinkkit.sysModule.sysDept.domain.Department.Status;
import com.thinkkit.sysModule.sysDept.domain.Department.OrgType;
import com.thinkkit.sysModule.sysDept.dto.DepartmentManageDto;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysDept.vo.DepartmentManageVo;
import com.thinkkit.sysModule.sysPost.domain.Post;
import com.thinkkit.sysModule.sysPost.domain.PostRepository;
import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 部门服务类
 * 提供部门的CRUD操作及树形结构管理
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DepartmentAppService {

    private final Scd2Template scd2;

    private final DepartmentRepository departmentRepository;
    private final PostRepository postRepository;
    private final UserRepository userRepository;

    /** 祖级路径分隔符 */
    private static final String ANCESTORS_SEPARATOR = ",";

    /**
     * 创建部门
     *
     * @param departmentDTO 部门DTO
     * @return 创建的部门
     */
    @Transactional
    public DepartmentManageVo.ListVo createDepartment(DepartmentManageDto.SaveDto departmentDTO) {
        var parentCode = departmentDTO.getParentCode() != null ? departmentDTO.getParentCode() : "";

        // 校验部门名称是否重复（同一父部门下）
        if (departmentRepository.existsByNameAndParentCode(
                departmentDTO.getName(), parentCode, null)) {
            throw new BusinessException(4001, "同一父部门下部门名称已存在");
        }

        // 校验父部门是否存在
        var ancestors = (String)null;
        if (StringUtils.isNotBlank(parentCode)) {
            var parentDept = departmentRepository.findByCode(parentCode);
            if (parentDept == null) {
                throw new BusinessException(4003, "父部门不存在");
            }
            // 构建祖级路径
            ancestors = parentDept.getAncestors() + ANCESTORS_SEPARATOR + parentDept.getCode();
        } else {
            ancestors = "";
        }

        // 自动设置排序号
        if (departmentDTO.getSort() == null) {
            var maxSort = departmentRepository.maxSortByParentCode(parentCode);
            departmentDTO.setSort(maxSort != null ? maxSort + 1 : 1);
        }

        // 设置默认值
        if (departmentDTO.getStatus() == null) {
            departmentDTO.setStatus(Status.ENABLED);
        }
        if (departmentDTO.getOrgType() == null) {
            departmentDTO.setOrgType(OrgType.DEPARTMENT);
        }
        if (departmentDTO.getIsMasterOrg() == null) {
            departmentDTO.setIsMasterOrg(false);
        }

        var department = departmentDTO.toEntity();

        // 编码处理：手工输入或自动生成
        if (StringUtils.isNotBlank(departmentDTO.getCode())) {
            if (departmentRepository.existsByCode(departmentDTO.getCode(), null)) {
                throw new BusinessException(4002, "部门编码已存在");
            }
            department.setCode(departmentDTO.getCode());
        } else {
            department.setCode(department.generateCode());
        }

        department.setAncestors(ancestors);

        departmentRepository.insert(department);
        log.info("部门创建成功: {}", department.getName());

        // 保存岗位子表
        savePosts(department.getCode(), departmentDTO.getPosts());

        return convertToListVO(department);
    }

    /**
     * 更新部门
     *
     * @param departmentDTO 部门DTO
     * @return 更新后的部门
     */
    @Transactional
    public DepartmentManageVo.ListVo updateDepartment(DepartmentManageDto.SaveDto departmentDTO) {
        if (departmentDTO.getId() == null) {
            throw new BusinessException(4005, "部门ID不能为空");
        }

        var existingDept = departmentRepository.findById(departmentDTO.getId());
        if (existingDept == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        var parentCode = departmentDTO.getParentCode() != null ? departmentDTO.getParentCode() : "";

        // 校验部门名称是否重复
        if (!existingDept.getName().equals(departmentDTO.getName()) &&
            departmentRepository.existsByNameAndParentCode(
                    departmentDTO.getName(), parentCode, departmentDTO.getId())) {
            throw new BusinessException(4001, "同一父部门下部门名称已存在");
        }

        // 校验父部门是否存在（不能设自身/子孙由 changeParent 校验）
        Department parentDept = null;
        if (StringUtils.isNotBlank(parentCode)) {
            parentDept = departmentRepository.findByCode(parentCode);
            if (parentDept == null) {
                throw new BusinessException(4003, "父部门不存在");
            }
        }

        // 改副本：父级由领域方法处理（派生 ancestors），普通字段走 DTO 映射
        var department = existingDept.copy();
        department.changeParent(parentDept);

        // 祖级路径变化时同步子部门
        var oldAncestors = existingDept.getAncestors() == null ? "" : existingDept.getAncestors();
        var newAncestors = department.getAncestors() == null ? "" : department.getAncestors();
        if (!oldAncestors.equals(newAncestors)) {
            var oldAncestorsPrefix = oldAncestors + ANCESTORS_SEPARATOR + existingDept.getCode();
            var newAncestorsPrefix = newAncestors + ANCESTORS_SEPARATOR + existingDept.getCode();
            departmentRepository.updateChildrenAncestors(oldAncestorsPrefix, newAncestorsPrefix);
        }

        departmentDTO.applyTo(department);

        scd2.update(existingDept, department);
        log.info("部门更新成功: {}", department.getName());

        // 保存岗位子表
        savePosts(existingDept.getCode(), departmentDTO.getPosts());

        return convertToListVO(department);
    }

    /**
     * 获取所有岗位分类（聚合 PostMapper 数据）
     */
    public List<String> getPostCategories() {
        return postRepository.allCategories();
    }

    /**
     * 获取所有岗位等级（聚合 PostMapper 数据）
     */
    public List<DepartmentManageVo.PostLevelVo> getPostLevels() {
        var levels = new ArrayList<DepartmentManageVo.PostLevelVo>();
        for (var level : Post.Level.values()) {
            var vo = new DepartmentManageVo.PostLevelVo();
            vo.setLevel(level.getValue());
            vo.setName(level.getDesc());
            levels.add(vo);
        }
        return levels;
    }

    /**
     * 获取用户选项列表（供部门管理页选择负责人使用）
     */
    public List<DepartmentManageVo.UserOptionVo> getUserOptions() {
        var users = userRepository.findEnabledOptions();

        return users.stream().map(user -> {
            var vo = new DepartmentManageVo.UserOptionVo();
            vo.setCode(user.getCode());
            vo.setUsername(user.getCode());
            vo.setName(user.getUsername());
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 删除部门（逻辑删除）
     *
     * @param departmentId 部门ID
     */
    @Transactional
    public void deleteDepartment(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        // 检查是否有子部门
        var children = departmentRepository.findByParentCode(department.getCode());
        if (!CollectionUtils.isEmpty(children)) {
            throw new BusinessException(4009, "该部门下存在子部门，请先删除子部门");
        }

        // 检查是否为主组织
        if (department.getIsMasterOrg()) {
            throw new BusinessException(4010, "主组织不能删除");
        }

        // 用解析后的当前版本行删除（旧 id 会经 uid 回退，不能用入参 id 直接删）
        departmentRepository.deleteById(department.getId());
        log.info("部门删除成功: {}", department.getName());
    }

    /**
     * 批量删除部门
     *
     * @param departmentIds 部门ID列表
     */
    @Transactional
    public void deleteDepartments(List<Long> departmentIds) {
        for (var departmentId : departmentIds) {
            deleteDepartment(departmentId);
        }
    }

    /**
     * 根据ID查询部门
     *
     * @param departmentId 部门ID
     * @return 部门VO
     */
    public DepartmentManageVo.ListVo getDepartmentById(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }
        var vo = convertToListVO(department);
        // 加载岗位列表
        var posts = postRepository.findByDepartmentCode(department.getCode());
        if (!CollectionUtils.isEmpty(posts)) {
            vo.setPosts(posts.stream().map(this::convertPostToVO).collect(Collectors.toList()));
        }
        return vo;
    }

    /**
     * 保存岗位子表（差异对比）
     * 对比前端提交的岗位列表与数据库已有数据，仅对差异项执行增删改操作
     * null → 跳过不处理，[] → 删除所有已有岗位
     */
    @Transactional
    public void savePosts(String deptCode, List<DepartmentManageDto.PostDto> postDTOs) {
        if (postDTOs == null) {
            return;
        }

        // 1. 查询数据库已有岗位
        var existingPosts = postRepository.findByDepartmentCode(deptCode);
        var existingMap = new HashMap<Long, Post>();
        for (var post : existingPosts) {
            existingMap.put(post.getId(), post);
        }

        if (CollectionUtils.isEmpty(postDTOs)) {
            // 前端传空数组 → 删除所有已有岗位
            for (var entry : existingMap.entrySet()) {
                postRepository.deleteById(entry.getKey());
            }
            return;
        }

        // 2. 将前端数据转换为 Map
        var requestMap = new HashMap<Long, DepartmentManageDto.PostDto>();
        var newPosts = new ArrayList<DepartmentManageDto.PostDto>();
        for (var dto : postDTOs) {
            if (dto.getId() != null) {
                requestMap.put(dto.getId(), dto);
            } else {
                newPosts.add(dto);
            }
        }

        // 3. 删除：数据库有但前端没有的（物理删除）
        for (var entry : existingMap.entrySet()) {
            if (!requestMap.containsKey(entry.getKey())) {
                postRepository.deleteById(entry.getKey());
            }
        }

        // 4. 新增：前端有但数据库没有的
        for (var newPostDTO : newPosts) {
            var post = newPostDTO.toEntity();
            post.setDeptCode(deptCode);
            if (StringUtils.isNotBlank(newPostDTO.getCode())) {
                post.setCode(newPostDTO.getCode());
            } else {
                post.setCode(post.generateCode());
            }
            if (newPostDTO.getLevel() != null) {
                post.setLevel(Post.Level.getByValue(newPostDTO.getLevel()));
            }
            if (newPostDTO.getStatus() != null) {
                post.setStatus(Post.Status.getByValue(newPostDTO.getStatus()));
            }
            if (post.getSort() == null) {
                var maxSort = postRepository.maxSortByDepartmentCode(deptCode);
                post.setSort(maxSort != null ? maxSort + 1 : 1);
            }
            postRepository.insert(post);
        }

        // 5. 更新：两者都有且值变化的（改副本）
        for (var entry : requestMap.entrySet()) {
            var existing = existingMap.get(entry.getKey());
            if (existing != null) {
                var dto = entry.getValue();
                var next = existing.copy();
                var changed = false;

                if (!Objects.equals(next.getName(), dto.getName())) {
                    next.setName(dto.getName());
                    changed = true;
                }
                if (!Objects.equals(next.getCategory(), dto.getCategory())) {
                    next.setCategory(dto.getCategory());
                    changed = true;
                }
                if (dto.getLevel() != null) {
                    var level = Post.Level.getByValue(dto.getLevel());
                    if (!Objects.equals(next.getLevel(), level)) {
                        next.setLevel(level);
                        changed = true;
                    }
                }
                if (!Objects.equals(next.getSort(), dto.getSort())) {
                    next.setSort(dto.getSort());
                    changed = true;
                }
                if (dto.getStatus() != null) {
                    var status = Post.Status.getByValue(dto.getStatus());
                    if (!Objects.equals(next.getStatus(), status)) {
                        next.setStatus(status);
                        changed = true;
                    }
                }
                if (!Objects.equals(next.getRemark(), dto.getRemark())) {
                    next.setRemark(dto.getRemark());
                    changed = true;
                }

                if (changed) {
                    scd2.update(existing, next);
                }
            }
        }
    }

    /**
     * 将Post实体转换为DepartmentManageVo.PostVo
     */
    private DepartmentManageVo.PostVo convertPostToVO(Post post) {
        var vo = DepartmentManageVo.PostVo.from(post);
        if (post.getLevel() != null) {
            vo.setLevel(post.getLevel().getValue());
        }
        if (post.getStatus() != null) {
            vo.setStatus(post.getStatus().getValue());
        }
        return vo;
    }

    /**
     * 根据部门编码查询部门
     *
     * @param code 部门编码
     * @return 部门VO
     */
    /**
     * 按编码获取部门实体
     */
    public com.thinkkit.sysModule.sysDept.domain.Department getEntityByCode(String code) {
        return departmentRepository.findByCode(code);
    }

    public DepartmentManageVo.ListVo getDepartmentByCode(String code) {
        var department = departmentRepository.findByCode(code);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }
        return convertToListVO(department);
    }

    /**
     * 获取部门树形结构（完整树）
     *
     * @return 部门树列表
     */
    public List<DepartmentManageVo.DetailVo> getDepartmentTree() {
        var allDepartments = departmentRepository.findAllEnabled();
        return buildDepartmentTree(allDepartments, "");
    }

    /**
     * 获取部门树形结构（包含禁用部门，用于管理后台）
     *
     * @return 部门树列表
     */
    public List<DepartmentManageVo.DetailVo> getAllDepartmentTree() {
        var allDepartments = departmentRepository.findAllOrdered();

        return buildDepartmentTree(allDepartments, "");
    }

    /**
     * 获取简化版部门树（用于前端选择器等场景）
     *
     * @return 简化部门树列表
     */
    public List<DepartmentManageVo.TreeVo> getSimpleDepartmentTree() {
        var allDepartments = departmentRepository.findAllEnabled();
        return buildSimpleDepartmentTree(allDepartments, "");
    }

    /**
     * 根据父部门编码获取子部门
     *
     * @param parentCode 父部门编码
     * @return 子部门列表
     */
    public List<DepartmentManageVo.ListVo> getChildrenByParentCode(String parentCode) {
        var children = departmentRepository.findByParentCode(parentCode);
        return children.stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());
    }

    /**
     * 根据组织类型获取部门列表
     *
     * @param orgType 组织类型
     * @return 部门列表
     */
    public List<DepartmentManageVo.ListVo> getDepartmentsByType(Integer orgType) {
        var departments = departmentRepository.findByOrgType(orgType);
        return departments.stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取主组织
     *
     * @return 主组织信息
     */
    public DepartmentManageVo.ListVo getMasterOrg() {
        var masterOrg = departmentRepository.findMasterOrg();
        if (masterOrg == null) {
            return null;
        }
        return convertToListVO(masterOrg);
    }

    /**
     * 获取所有主组织列表
     *
     * @return 主组织列表
     */
    public List<DepartmentManageVo.ListVo> getAllMasterOrgs() {
        var masterOrgs = departmentRepository.findMasterOrgs();
        return masterOrgs.stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());
    }

    /**
     * 根据组织编码获取该组织下的部门树
     *
     * @param orgCode 组织编码
     * @return 部门树列表
     */
    public List<DepartmentManageVo.DetailVo> getDepartmentTreeByOrgCode(String orgCode) {
        // 查询该组织下的所有部门（包含组织本身及其所有子部门）
        var departments = departmentRepository.findByOrgCode(orgCode);
        if (CollectionUtils.isEmpty(departments)) {
            return new ArrayList<>();
        }
        // 查找组织自身的编码作为树根
        var org = departmentRepository.findByCode(orgCode);
        if (org == null) {
            return new ArrayList<>();
        }
        // 构建以该组织为根的部门树
        return buildDepartmentTree(departments, org.getCode());
    }

    /**
     * 根据负责人编码获取部门列表
     *
     * @param leaderCode 负责人编码
     * @return 部门列表
     */
    public List<DepartmentManageVo.ListVo> getDepartmentsByLeaderCode(String leaderCode) {
        var departments = departmentRepository.findByLeaderCode(leaderCode);
        return departments.stream()
                .map(this::convertToListVO)
                .collect(Collectors.toList());
    }

    /**
     * 更新部门状态
     *
     * @param departmentId 部门ID
     * @param status       状态：DISABLED-禁用，ENABLED-启用
     */
    @Transactional
    public void updateDepartmentStatus(Long departmentId, Status status) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        // 主组织不能禁用（校验在领域方法内）
        var next = department.copy();
        next.changeStatus(status);
        scd2.update(department, next);
        log.info("部门状态更新成功: {}, status: {}", department.getName(), status);
    }

    /**
     * 更新部门排序
     *
     * @param departmentId 部门ID
     * @param sort         排序号
     */
    @Transactional
    public void updateDepartmentSort(Long departmentId, Integer sort) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        var next = department.copy();
        next.setSort(sort);
        scd2.update(department, next);
        log.info("部门排序更新成功: {}, sort: {}", department.getName(), sort);
    }

    /**
     * 设置部门负责人
     *
     * @param departmentId 部门ID
     * @param leaderCode   负责人编码
     * @param leaderName   负责人姓名
     */
    @Transactional
    public void setDepartmentLeader(Long departmentId, String leaderCode, String leaderName) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        var next = department.copy();
        next.setLeaderCode(leaderCode);
        next.setLeaderName(leaderName);
        scd2.update(department, next);
        log.info("部门负责人设置成功: {}, leader: {}", department.getName(), leaderName);
    }

    /**
     * 设置主组织
     * 将指定部门设置为主组织，允许多个部门同时为主组织
     *
     * @param departmentId 部门ID
     */
    @Transactional
    public void setMasterOrg(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        // 如果该部门已经是主组织，无需处理
        if (department.getIsMasterOrg()) {
            return;
        }

        // 设置为主组织（不清除其他部门的主组织标记）
        var next = department.copy();
        next.markMasterOrg(true);
        scd2.update(department, next);
        log.info("设置部门为主组织: {}", department.getName());
    }

    /**
     * 取消主组织
     * 取消指定部门的主组织标识
     *
     * @param departmentId 部门ID
     */
    @Transactional
    public void unsetMasterOrg(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(4006, "部门不存在");
        }

        // 如果该部门不是主组织，无需处理
        if (!department.getIsMasterOrg()) {
            return;
        }

        // 取消主组织标记
        var next = department.copy();
        next.markMasterOrg(false);
        scd2.update(department, next);
        log.info("取消部门主组织标识: {}", department.getName());
    }

    /**
     * 获取组织类型名称
     *
     * @param orgType 组织类型代码
     * @return 组织类型名称
     */
    public String getOrgTypeName(OrgType orgType) {
        return orgType != null ? orgType.getDesc() : "未知";
    }

    /**
     * 构建部门树形结构
     *
     * @param departments 所有部门列表
     * @param parentCode  父部门编码
     * @return 树形结构部门列表
     */
    private List<DepartmentManageVo.DetailVo> buildDepartmentTree(List<Department> departments, String parentCode) {
        if (CollectionUtils.isEmpty(departments)) {
            return Collections.emptyList();
        }

        var childrenMap = departments.stream()
                .collect(Collectors.groupingBy(d -> d.getParentCode() == null ? "" : d.getParentCode(),
                        Collectors.mapping(this::convertToVO, Collectors.toList())));

        var roots = childrenMap.getOrDefault(parentCode, Collections.emptyList());

        var stack = new ArrayDeque<DepartmentManageVo.DetailVo>(roots);
        while (!stack.isEmpty()) {
            var node = stack.pop();
            var children = childrenMap.getOrDefault(node.getCode(), Collections.emptyList());
            node.setChildren(children);
            node.setHasChildren(!CollectionUtils.isEmpty(children));
            stack.addAll(children);
        }

        return roots;
    }

    /**
     * 构建简化版部门树
     *
     * @param departments 所有部门列表
     * @param parentCode  父部门编码
     * @return 简化树形结构部门列表
     */
    private List<DepartmentManageVo.TreeVo> buildSimpleDepartmentTree(List<Department> departments, String parentCode) {
        if (CollectionUtils.isEmpty(departments)) {
            return Collections.emptyList();
        }

        var childrenMap = departments.stream()
                .collect(Collectors.groupingBy(d -> d.getParentCode() == null ? "" : d.getParentCode(),
                        Collectors.mapping(this::convertToSimpleVO, Collectors.toList())));

        var roots = childrenMap.getOrDefault(parentCode, Collections.emptyList());

        var stack = new ArrayDeque<DepartmentManageVo.TreeVo>(roots);
        while (!stack.isEmpty()) {
            var node = stack.pop();
            var children = childrenMap.getOrDefault(node.getCode(), Collections.emptyList());
            if (!CollectionUtils.isEmpty(children)) {
                node.setChildren(children);
                stack.addAll(children);
            }
        }

        return roots;
    }

    private DepartmentManageVo.TreeVo convertToSimpleVO(Department dept) {
        var vo = new DepartmentManageVo.TreeVo();
        vo.setName(dept.getName());
        vo.setCode(dept.getCode());
        vo.setParentCode(dept.getParentCode());
        vo.setIsMasterOrg(dept.getIsMasterOrg());
        vo.setOrgType(dept.getOrgType());
        vo.setLeaderName(dept.getLeaderName());
        vo.setStatus(dept.getStatus());
        vo.setSort(dept.getSort());
        return vo;
    }

    /**
     * 将Department实体转换为DepartmentManageVo.DetailVo
     *
     * @param department 部门实体
     * @return 部门VO
     */
    private DepartmentManageVo.DetailVo convertToVO(Department department) {
        var vo = DepartmentManageVo.DetailVo.from(department);
        //vo.setOrgTypeName(getOrgTypeName(department.getOrgType()));

        return vo;
    }

    /**
     * 将Department实体转换为DepartmentManageVo.ListVo
     *
     * @param department 部门实体
     * @return 部门列表VO
     */
    private DepartmentManageVo.ListVo convertToListVO(Department department) {
        var vo = DepartmentManageVo.ListVo.from(department);
        //vo.setOrgTypeName(getOrgTypeName(department.getOrgType()));
        return vo;
    }
}
