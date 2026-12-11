package com.thinkkit.sysModule.sysUser.application;

import com.thinkkit.common.scd2.Scd2Template;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.thinkkit.sysModule.sysUser.domain.User.Status;
import com.thinkkit.sysModule.sysUser.domain.User.Gender;
import com.thinkkit.sysModule.sysUser.dto.UserManageDto;

import com.thinkkit.sysModule.sysUser.domain.User;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRelation.application.UserDepartmentAppService;
import com.thinkkit.exception.BusinessException;
import com.thinkkit.common.page.Paged;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import com.thinkkit.sysModule.sysUser.domain.UserQuery;
import com.thinkkit.sysModule.sysUser.vo.UserManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;
import org.apache.commons.lang3.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 用户服务类
 * 支持用户管理和多部门关联功能
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class UserAppService {

    private final Scd2Template scd2;

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserDepartmentAppService userDepartmentService;

    /**
     * 根据账号查询用户
     */
    public User findByCode(String code) {
        return userRepository.findByCode(code);
    }

    /**
     * 根据手机号查询用户
     */
    public User findByPhone(String phone) {
        return userRepository.findByPhone(phone);
    }

    /**
     * 检查账号是否存在（仅检查有效且未删除的用户）
     */
    public boolean isCodeExists(String code) {
        return userRepository.existsByCode(code);
    }

    /**
     * 检查邮箱是否已被使用（仅检查有效且未删除的用户）
     */
    public boolean isEmailExists(String email) {
        if (!StringUtils.isNotBlank(email)) {
            return false;
        }
        return userRepository.existsByEmail(email);
    }

    /**
     * 检查手机号是否已被使用（仅检查有效且未删除的用户）
     */
    public boolean isPhoneExists(String phone) {
        if (!StringUtils.isNotBlank(phone)) {
            return false;
        }
        return userRepository.existsByPhone(phone);
    }

    /**
     * 获取当前用户信息VO（用于 /api/user/me 接口）
     * 只返回前端需要的必要字段，不返回敏感信息
     */
    public UserManageVo.DetailVo getCurrentUser(String code) {
        var user = findByCode(code);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }
        
        var vo = new UserManageVo.DetailVo();
        vo.setId(user.getId());
        vo.setCode(user.getCode());
        vo.setUsername(user.getUsername());
        vo.setEmail(user.getEmail());
        vo.setPhone(user.getPhone());
        vo.setNickname(user.getNickname());
        vo.setGender(user.getGender());
        vo.setStatus(user.getStatus());
        vo.setIsAdmin(user.isAdmin());
        vo.setLastLoginIp(user.getLastLoginIp());
        vo.setLastLoginTime(user.getLastLoginTime());
        vo.setRemarks(user.getRemarks());
        vo.setCreateTime(user.getCreateTime());
        vo.setDepartments(userDepartmentService.getUserDepartments(user.getId()));
        
        return vo;
    }

    // ==================== 用户管理功能（支持多部门）====================

    /**
     * 创建用户（支持同时设置多个部门）
     * 
     * @param request 创建用户请求
     * @return 创建的用户
     */
    @Transactional
    public User createUser(UserManageDto.CreateDto request) {
        // 检查账号
        if (isCodeExists(request.getCode())) {
            throw new BusinessException(2002, "账号已存在");
        }

        // 检查邮箱
        if (StringUtils.isNotBlank(request.getEmail()) && isEmailExists(request.getEmail())) {
            throw new BusinessException(2004, "邮箱已被使用");
        }

        // 检查手机号
        if (isPhoneExists(request.getPhone())) {
            throw new BusinessException(2005, "手机号已被使用");
        }

        var user = request.toEntity();
        user.setPassword(passwordEncoder.encode(request.getPassword()));
        user.setNickname(StringUtils.isNotBlank(request.getNickname()) ? request.getNickname() : request.getUsername());
        user.setStatus(Status.ENABLED);
        user.setDeleted(Boolean.FALSE);
        user.setIsInitPwd(true);

        userRepository.insert(user);
        log.info("用户创建成功: {}", user.getCode());

        // 处理部门关系
        if (!CollectionUtils.isEmpty(request.getDepartments())) {
            var relations = request.getDepartments().stream()
                    // 与 .NET SyncDepartmentsAsync 一致：跳过未填部门编码的行
                    .filter(dept -> StringUtils.isNotBlank(dept.getDeptCode()))
                    .map(dept -> {
                        var relation = new UserDepartment();
                        relation.setUserCode(user.getCode());
                        relation.setDeptCode(dept.getDeptCode());
                        relation.setOrgCode(dept.getOrgCode());
                        relation.setPostCode(dept.getPostCode());
                        relation.setIsMain(dept.getIsMain());
                        relation.setPostName(dept.getPostName());
                        relation.setSort(dept.getSort() != null ? dept.getSort() : 0);
                        relation.setRemark(dept.getRemark());
                        return relation;
                    })
                    .toList();

            // 如果没有指定主部门，默认将第一个设为主部门
            var hasMain = relations.stream().anyMatch(UserDepartment::isMainDepartment);
            if (!hasMain && !relations.isEmpty()) {
                relations.get(0).setAsMainDepartment();
            }

            // 批量插入部门关系
            for (var relation : relations) {
                userDepartmentService.addUserDepartment(convertToDTO(relation));
            }

            log.info("为用户 {} 设置了 {} 个部门", user.getCode(), relations.size());
        }

        return user;
    }

    /**
     * 更新用户（支持同时更新部门关系）
     * 
     * @param request 更新用户请求
     * @return 更新后的用户
     */
    @Transactional
    public User updateUser(UserManageDto.UpdateDto request) {
        var existingUser = request.getId() != null
                ? userRepository.findById(request.getId())
                : findByCode(request.getCode());
        if (existingUser == null) {
            throw new BusinessException(2001, "用户不存在");
        }

        // 检查邮箱是否被其他用户使用
        if (StringUtils.isNotBlank(request.getEmail()) && !request.getEmail().equals(existingUser.getEmail())) {
            if (isEmailExists(request.getEmail())) {
                throw new BusinessException(2004, "邮箱已被使用");
            }
        }

        // 检查手机号是否被其他用户使用
        if (StringUtils.isNotBlank(request.getPhone()) && !request.getPhone().equals(existingUser.getPhone())) {
            if (isPhoneExists(request.getPhone())) {
                throw new BusinessException(2005, "手机号已被使用");
            }
        }

        // 复制非空属性（改副本，旧版本保持原样）
        var user = existingUser.copy();
        if (StringUtils.isNotBlank(request.getUsername())) {
            user.setUsername(request.getUsername());
        }
        if (StringUtils.isNotBlank(request.getPhone())) {
            user.setPhone(request.getPhone());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (StringUtils.isNotBlank(request.getNickname())) {
            user.setNickname(request.getNickname());
        }
        if (request.getGender() != null) {
            user.setGender(request.getGender());
        }
        if (request.getStatus() != null) {
            user.setStatus(request.getStatus());
        }
        if (request.getIsAdmin() != null) {
            user.setIsAdmin(request.getIsAdmin());
        }
        if (request.getRemarks() != null) {
            user.setRemarks(request.getRemarks());
        }

        scd2.update(existingUser, user);
        log.info("用户更新成功: {}", user.getCode());

        // 处理部门关系更新
        if (request.getDepartments() != null) {
            userDepartmentService.batchSetUserDepartments(request.getId(), request.getDepartments());
            log.info("为用户 {} 更新了部门关系", user.getCode());
        }

        return user;
    }

    /**
     * 删除用户（逻辑删除）
     * 
     * @param userId 用户ID
     */
    @Transactional
    public void deleteUser(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }

        // 删除用户的所有部门关系
        userDepartmentService.removeAllUserDepartments(userId);

        // 逻辑删除用户（用解析后的当前版本 id，旧 id 会经 uid 回退）
        userRepository.deleteById(user.getId());
        log.info("用户删除成功: {}", user.getCode());
    }

    /**
     * 获取用户详情（包含部门信息）
     * 
     * @param userId 用户ID
     * @return 用户及其部门信息
     */
    public UserManageVo.DetailVo getUserDetail(Long userId) {
        return userDepartmentService.getUserWithDepartments(userId);
    }

    /**
     * 分页查询用户列表
     * 
     * @param page 页码
     * @param size 每页大小
     * @param keyword 关键词（搜索用户名、昵称、账号、手机号）
     * @param deptCode 部门编码筛选（包含子部门）
     * @param status 状态筛选
     * @return 分页结果
     */
    public Page<User> getUserPage(int page, int size, String keyword, String deptCode, Status status) {
        var safePage = Math.max(page, 1);
        var safeSize = Math.max(size, 1);

        // 部门筛选（包含子部门）：编码由关系模块解析后传入仓储
        List<String> userCodes = null;
        if (deptCode != null) {
            userCodes = userDepartmentService.getDepartmentUsersWithChildren(deptCode).stream()
                    .map(vo -> vo.getUserCode())
                    .filter(Objects::nonNull)
                    .distinct()
                    .toList();
        }

        var paged = userRepository.page(UserQuery.of(keyword, userCodes, status), safePage, safeSize);
        var userPage = new Page<User>(safePage, safeSize, paged.total());
        userPage.setRecords(paged.records());
        return userPage;
    }

    public Page<UserManageVo.PageVo> getUserPageVo(int page, int size, String keyword, String deptCode, Status status) {
        var userPage = getUserPage(page, size, keyword, deptCode, status);
        var voPage = new Page<UserManageVo.PageVo>(userPage.getCurrent(), userPage.getSize(), userPage.getTotal());

        if (userPage.getRecords().isEmpty()) {
            return voPage;
        }

        var pageUserIds = userPage.getRecords().stream().map(m-> m.getId()).distinct().toList();

        var pageUserCodes = userPage.getRecords().stream().map(m-> m.getCode()).distinct().toList();
        var userDeptVoMap = userDepartmentService.getMainDepartmentByUserCodes(pageUserCodes).stream().collect(Collectors.toMap(k-> k.getUserCode(), v-> v));
        var userCodeToIdMap = userPage.getRecords().stream().collect(Collectors.toMap(User::getCode, User::getId));

        var voList = userPage.getRecords().stream().map(user -> {
            var vo = UserManageVo.PageVo.from(user);
            var mainDept = userDeptVoMap.get(user.getCode());
            if (mainDept != null) {

                vo.setDeptCode(mainDept.getDeptCode());
                vo.setDepartmentName(mainDept.getDeptName());
                vo.setPostName(mainDept.getPostName());
            }
            return vo;
        }).toList();

        voPage.setRecords(voList);
        return voPage;
    }

    /** 按用户编码删除 */
    @Transactional
    public void deleteUserByCode(String code) {
        var user = findByCode(code);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }
        deleteUser(user.getId());
    }

    /** 按用户编码获取详情 */
    public UserManageVo.DetailVo getUserDetailByCode(String code) {
        var user = findByCode(code);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }
        return getUserDetail(user.getId());
    }

    /** 按用户编码重置密码 */
    public void resetPasswordByCode(String code, String newPassword) {
        var user = findByCode(code);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }
        resetPassword(user.getId(), newPassword);
    }

    public void resetPassword(Long userId, String newPassword) { 
        var user = userRepository.findById(userId); 
        if (user == null) { 
            throw new BusinessException(2001, "用户不存在"); 
        } 
 
        var next = user.copy();
        next.setPassword(passwordEncoder.encode(newPassword));
        next.setIsInitPwd(true);
        scd2.update(user, next); 
         
        log.info("用户密码重置成功: {}", user.getCode()); 
    } 
 
    /**
     * 将UserDepartment转换为UserManageDto.DepartmentDto 
     */ 
    private UserManageDto.DepartmentDto convertToDTO(UserDepartment relation) { 
        var dto = new UserManageDto.DepartmentDto();
        dto.setUserCode(relation.getUserCode());
        dto.setDeptCode(relation.getDeptCode());
        dto.setOrgCode(relation.getOrgCode());
        dto.setPostCode(relation.getPostCode());
        dto.setIsMain(relation.getIsMain());
        dto.setPostName(relation.getPostName()); 
        dto.setDirectSuperiorCode(relation.getDirectSuperiorCode()); 
        dto.setSort(relation.getSort()); 
        dto.setRemark(relation.getRemark()); 
        return dto; 
    } 
 
    /** 
     * 修改当前用户密码 
     * 
     * @param userId  用户ID 
     * @param request 修改密码请求 
     */ 
    @Transactional 
    public void changePassword(Long userId, UserManageDto.ChangePasswordDto request) { 
        var user = userRepository.findById(userId); 
        if (user == null) { 
            throw new BusinessException(2001, "用户不存在"); 
        } 
 
        // 验证原密码 
        if (!passwordEncoder.matches(request.getOldPassword(), user.getPassword())) { 
            throw new BusinessException(2003, "原密码错误"); 
        } 
 
        // 验证新密码和确认密码是否一致 
        if (!request.getNewPassword().equals(request.getConfirmPassword())) { 
            throw new BusinessException(2007, "新密码和确认密码不一致"); 
        } 
 
        // 验证新密码不能和原密码相同 
        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) { 
            throw new BusinessException(2008, "新密码不能与原密码相同"); 
        } 
 
        // 更新密码 
        var next = user.copy();
        next.setPassword(passwordEncoder.encode(request.getNewPassword()));
        next.setIsInitPwd(false);
        scd2.update(user, next); 
 
        log.info("用户密码修改成功: {}", user.getCode()); 
    } 

    /**
     * 更新当前用户个人资料（备注）
     *
     * @param userId 用户ID
     * @param remarks 备注
     */
    @Transactional
    public void updateCurrentUserProfile(Long userId, String remarks) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(2001, "用户不存在");
        }

        var next = user.copy();
        next.setRemarks(remarks);
        scd2.update(user, next);

        log.info("用户资料更新成功: {}", user.getCode());
    }
}
