package com.thinkkit.sysModule.sysRelation.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysDept.domain.Department;
import com.thinkkit.sysModule.sysDept.domain.DepartmentRepository;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartment;
import com.thinkkit.sysModule.sysRelation.domain.UserDepartmentRepository;
import com.thinkkit.sysModule.sysUser.dto.UserManageDto;
import com.thinkkit.sysModule.sysUser.domain.UserRepository;
import com.thinkkit.sysModule.sysUser.vo.UserManageVo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.CollectionUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户部门关系应用服务。
 **/
@Slf4j
@Service
@RequiredArgsConstructor
public class UserDepartmentAppService {

    private final UserDepartmentRepository userDepartmentRepository;
    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;

    /**
     * 添加用户部门关系
     *
     * @param dto 用户部门关系DTO
     * @return 创建的关系实体
     */
    @Transactional
    public UserDepartment addUserDepartment(UserManageDto.DepartmentDto dto) {
        var user = userRepository.findByCode(dto.getUserCode());
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var department = departmentRepository.findByCode(dto.getDeptCode());
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }

        if (userDepartmentRepository.countByUserCodeAndDeptCode(dto.getUserCode(), dto.getDeptCode()) > 0) {
            throw new BusinessException(3003, "用户已存在于该部门");
        }

        var relation = dto.toEntity();

        if (relation.isMainDepartment()) {
            userDepartmentRepository.clearMainByUserCode(dto.getUserCode());
        }

        userDepartmentRepository.insert(relation);
        log.info("添加用户部门关系成功: userId={}, departmentId={}", dto.getUserCode(), dto.getDeptCode());

        return relation;
    }

    /**
     * 更新用户部门关系
     *
     * @param dto 用户部门关系DTO
     * @return 更新后的关系实体
     */
    @Transactional
    public UserDepartment updateUserDepartment(UserManageDto.DepartmentDto dto) {
        if (dto.getId() == null) {
            throw new BusinessException(3004, "关系ID不能为空");
        }

        var existingRelation = userDepartmentRepository.findById(dto.getId());
        if (existingRelation == null) {
            throw new BusinessException(3005, "用户部门关系不存在");
        }

        var user = userRepository.findByCode(dto.getUserCode());
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var department = departmentRepository.findByCode(dto.getDeptCode());
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }

        if (!existingRelation.getDeptCode().equals(dto.getDeptCode())) {
            if (userDepartmentRepository.countByUserCodeAndDeptCodeExcludeId(
                    dto.getUserCode(), dto.getDeptCode(), dto.getId()) > 0) {
                throw new BusinessException(3003, "用户已存在于该部门");
            }
        }

        var relation = existingRelation.copy();
        dto.applyTo(relation);

        if (relation.isMainDepartment()) {
            userDepartmentRepository.clearMainByUserCode(dto.getUserCode());
        }

        userDepartmentRepository.update(existingRelation, relation);
        log.info("更新用户部门关系成功: id={}, userId={}, departmentId={}",
                dto.getId(), dto.getUserCode(), dto.getDeptCode());

        return relation;
    }

    /**
     * 删除用户部门关系（逻辑删除）
     *
     * @param id 关系ID
     * @return 是否删除成功
     */
    @Transactional
    public boolean deleteUserDepartment(Long id) {
        var relation = userDepartmentRepository.findById(id);
        if (relation == null) {
            throw new BusinessException(3005, "用户部门关系不存在");
        }

        var userCode = relation.getUserCode();
        userDepartmentRepository.deleteById(relation.getId());
        log.info("删除用户部门关系成功: id={}", id);

        if (relation.isMainDepartment()) {
            var newMain = userDepartmentRepository.findMainByUserCode(userCode);
            if (newMain != null) {
                var next = newMain.copy();
                next.setAsMainDepartment();
                userDepartmentRepository.update(newMain, next);
            }
        }

        return true;
    }

    /**
     * 批量设置用户的部门关系
     * 会替换该用户所有的部门关系
     *
     * @param userId 用户ID
     * @param departments 部门列表
     * @return 设置的关系列表
     */
    @Transactional
    public List<UserDepartment> batchSetUserDepartments(Long userId, List<UserManageDto.DepartmentDto> departments) {

        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        if (CollectionUtils.isEmpty(departments)) {
            throw new BusinessException(3006, "部门列表不能为空");
        }

        var mainCount = departments.stream()
                .filter(d -> Boolean.TRUE.equals(d.getIsMain()))
                .count();
        if (mainCount > 1) {
            throw new BusinessException(3007, "只能设置一个主部门");
        }

        var deptCodes = departments.stream()
                .map(UserManageDto.DepartmentDto::getDeptCode)
                .distinct()
                .collect(Collectors.toList());

        for (var code : deptCodes) {
            var dept = departmentRepository.findByCode(code);
            if (dept == null) {
                throw new BusinessException(3002, "部门不存在: " + code);
            }
        }

        var userCode = user.getCode();
        var existingList = userDepartmentRepository.findAllByUserCode(userCode);
        var existingDeptMap = new HashMap<String, UserDepartment>();
        for (var existing : existingList) {
            existingDeptMap.put(existing.getDeptCode(), existing);
        }

        var requestDeptSet = departments.stream()
                .map(UserManageDto.DepartmentDto::getDeptCode)
                .collect(Collectors.toSet());

        var deleteIds = existingList.stream()
                .filter(e -> !requestDeptSet.contains(e.getDeptCode()))
                .map(UserDepartment::getId)
                .collect(Collectors.toList());
        if (!deleteIds.isEmpty()) {
            userDepartmentRepository.deleteByIds(deleteIds);
        }

        var results = new ArrayList<UserDepartment>();
        for (var item : departments) {
            var existing = existingDeptMap.get(item.getDeptCode());
            if (existing == null) {
                var entity = new UserDepartment();
                entity.setUserCode(userCode);
                entity.setDeptCode(item.getDeptCode());
                entity.setOrgCode(item.getOrgCode());
                entity.setPostCode(item.getPostCode());
                entity.setIsMain(Boolean.TRUE.equals(item.getIsMain()));
                entity.setPostName(item.getPostName());
                entity.setDirectSuperiorCode(item.getDirectSuperiorCode());
                entity.setSort(item.getSort() != null ? item.getSort() : 0);
                entity.setRemark(item.getRemark());
                userDepartmentRepository.insert(entity);
                results.add(entity);
            } else {
                var next = existing.copy();
                next.setDeptCode(item.getDeptCode());
                next.setOrgCode(item.getOrgCode());
                next.setPostCode(item.getPostCode());
                next.setIsMain(Boolean.TRUE.equals(item.getIsMain()));
                next.setPostName(item.getPostName());
                next.setDirectSuperiorCode(item.getDirectSuperiorCode());
                next.setSort(item.getSort() != null ? item.getSort() : 0);
                next.setRemark(item.getRemark());
                next.setDeleted(false);
                userDepartmentRepository.update(existing, next);
                results.add(next);
            }
        }

        var hasMain = results.stream().anyMatch(UserDepartment::isMainDepartment);
        if (!hasMain && !results.isEmpty()) {
            var first = results.get(0);
            var next = first.copy();
            next.setAsMainDepartment();
            userDepartmentRepository.update(first, next);
        }

        log.info("批量设置用户部门关系成功: userId={}, departmentCount={}", userId, results.size());

        return results;
    }

    /**
     * 设置用户的主部门
     *
     * @param userId       用户ID
     * @param departmentId 部门ID
     * @return 是否设置成功
     */
    @Transactional
    public boolean setMainDepartment(Long userId, Long departmentId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }

        var relation = userDepartmentRepository.findByUserCodeAndDeptCode(user.getCode(), department.getCode());
        if (relation == null) {
            throw new BusinessException(3008, "用户不在该部门中");
        }

        userDepartmentRepository.clearMainByUserCode(user.getCode());

        var next = relation.copy();
        next.setAsMainDepartment();
        userDepartmentRepository.update(relation, next);

        log.info("设置用户主部门成功: userId={}, departmentId={}", userId, departmentId);

        return true;
    }

    public List<UserManageVo.DepartmentVo> getUserDepartments(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var relations = userDepartmentRepository.findByUserCode(user.getCode());
        var deptMap = buildDepartmentMap(relations);
        return relations.stream()
                .map(relation -> convertToDepartmentInfo(relation, deptMap))
                .collect(Collectors.toList());
    }

    /**
     * 获取用户的主部门关系
     *
     * @param userId 用户ID
     * @return 主部门关系视图
     */
    public UserManageVo.DepartmentVo getUserMainDepartment(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var relation = userDepartmentRepository.findMainByUserCode(user.getCode());
        if (relation == null) {
            return null;
        }
        return convertToDepartmentInfo(relation);
    }

    /**
     * 获取部门下的用户关系列表
     *
     * @param departmentId 部门ID
     * @return 用户部门关系视图列表
     */
    public List<UserManageVo.DepartmentVo> getDepartmentUsers(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }
        var relations = userDepartmentRepository.findByDeptCode(department.getCode());
        var deptMap = buildDepartmentMap(relations);
        return relations.stream()
                .map(relation -> convertToDepartmentInfo(relation, deptMap))
                .collect(Collectors.toList());
    }

    /**
     * 获取部门及其所有子部门下的用户关系列表
     *
     * @param deptCode 部门编码
     * @return 用户部门关系视图列表
     */
    public List<UserManageVo.DepartmentVo> getDepartmentUsersWithChildren(String deptCode) {
        var department = departmentRepository.findByCode(deptCode);
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }

        var deptCodes = new ArrayList<String>();
        deptCodes.add(deptCode);

        var childCodes = departmentRepository.childDeptCodes(deptCode);
        deptCodes.addAll(childCodes);

        var relations = userDepartmentRepository.findByDeptCodes(deptCodes);
        var deptMap = buildDepartmentMap(relations);
        return relations.stream()
                .map(relation -> convertToDepartmentInfo(relation, deptMap))
                .collect(Collectors.toList());
    }

    /**
     * 获取用户及其部门信息
     *
     * @param userId 用户ID
     * @return 用户及其部门信息视图
     */
    public UserManageVo.DetailVo getUserWithDepartments(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var vo = UserManageVo.DetailVo.from(user);

        var departments = getUserDepartments(userId);
        vo.setDepartments(departments);

        var mainDept = departments.stream()
                .filter(UserManageVo.DepartmentVo::isMainDepartment)
                .findFirst()
                .orElse(departments.isEmpty() ? null : departments.get(0));

        if (mainDept != null) {
            var mainDepartment = departmentRepository.findByCode(mainDept.getDeptCode());
        }

        return vo;
    }

    /**
     * 检查用户是否存在于指定部门
     *
     * @param userId       用户ID
     * @param departmentId 部门ID
     * @return true-存在，false-不存在
     */
    public boolean existsUserInDepartment(Long userId, Long departmentId) {
        var user = userRepository.findById(userId);
        var department = departmentRepository.findById(departmentId);
        if (user == null || department == null) {
            return false;
        }
        return userDepartmentRepository.countByUserCodeAndDeptCode(user.getCode(), department.getCode()) > 0;
    }

    /**
     * 获取用户的部门数量
     *
     * @param userId 用户ID
     * @return 部门数量
     */
    public int getUserDepartmentCount(Long userId) {
        var user = userRepository.findById(userId);
        return user == null ? 0 : userDepartmentRepository.countByUserCode(user.getCode());
    }

    /**
     * 获取部门下的用户数量
     *
     * @param departmentId 部门ID
     * @return 用户数量
     */
    public int getDepartmentUserCount(Long departmentId) {
        var department = departmentRepository.findById(departmentId);
        return department == null ? 0 : userDepartmentRepository.countByDeptCode(department.getCode());
    }

    /**
     * 获取用户主部门信息（用于 UserManageVo.DetailVo）
     *
     * @param userId 用户ID
     * @return 主部门信息，如果没有则返回 null
     */
    public UserManageVo.DepartmentVo getMainDepartmentByUserId(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            return null;
        }
        var mainRelation = userDepartmentRepository.findMainByUserCode(user.getCode());
        if (mainRelation == null) {
            return null;
        }
        var info = new UserManageVo.DepartmentVo();
        info.setId(mainRelation.getId());
        info.setDeptCode(mainRelation.getDeptCode());
        info.setPostCode(mainRelation.getPostCode());
        info.setIsMain(mainRelation.getIsMain());
        info.setPostName(mainRelation.getPostName());
        info.setDirectSuperiorCode(mainRelation.getDirectSuperiorCode());
        info.setSort(mainRelation.getSort());
        info.setRemark(mainRelation.getRemark());

        var department = departmentRepository.findByCode(mainRelation.getDeptCode());
        if (department != null) {
            info.setDeptName(department.getName());
        }

        return info;
    }

    public List<UserManageVo.DepartmentVo> getMainDepartmentByUserCodes(List<String> userCodes) {
        var mainRelations = userDepartmentRepository.findMainByUserCodes(userCodes);
        if (mainRelations.isEmpty()) {
            return new ArrayList<>();
        }

        var deptCodes = mainRelations.stream().map(m -> m.getDeptCode()).distinct().toList();

        var departmentMap = deptCodes.isEmpty()
                ? new HashMap<String, Department>()
                : departmentRepository.findByCodes(deptCodes).stream()
                        .collect(Collectors.toMap(k -> k.getCode(), v -> v));

        return mainRelations.stream().map(mainRelation -> {
            var info = new UserManageVo.DepartmentVo();

            info.setId(mainRelation.getId());
            info.setUserCode(mainRelation.getUserCode());
            info.setDeptCode(mainRelation.getDeptCode());
            info.setPostCode(mainRelation.getPostCode());
            info.setIsMain(mainRelation.getIsMain());
            info.setPostName(mainRelation.getPostName());
            info.setDirectSuperiorCode(mainRelation.getDirectSuperiorCode());
            info.setSort(mainRelation.getSort());
            info.setRemark(mainRelation.getRemark());

            var deptCode = mainRelation.getDeptCode();
            if (departmentMap.containsKey(deptCode)) {
                var department = departmentMap.get(deptCode);

                info.setDeptName(department.getName());
            }

            return info;
        }).toList();
    }

    /**
     * 移除用户的所有部门关系
     *
     * @param userId 用户ID
     * @return 移除的关系数量
     */
    @Transactional
    public int removeAllUserDepartments(Long userId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var count = userDepartmentRepository.deleteByUserCode(user.getCode());
        log.info("移除用户所有部门关系成功: userId={}, count={}", userId, count);

        return count;
    }

    /**
     * 添加用户到部门
     *
     * @param userId       用户ID
     * @param departmentId 部门ID
     * @param isMain       是否主部门
     * @param postName     岗位名称
     * @param directSuperiorCode    工号
     * @return 创建的关系实体
     */
    @Transactional
    public UserDepartment addUserToDepartment(Long userId, Long departmentId, boolean isMain,
                                              String postName, String directSuperiorCode) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }

        var department = departmentRepository.findById(departmentId);
        if (department == null) {
            throw new BusinessException(3002, "部门不存在");
        }

        if (userDepartmentRepository.countByUserCodeAndDeptCode(user.getCode(), department.getCode()) > 0) {
            throw new BusinessException(3003, "用户已存在于该部门");
        }

        var relation = new UserDepartment();
        relation.setUserCode(user.getCode());
        relation.setDeptCode(department.getCode());
        relation.setIsMain(isMain);
        relation.setPostName(postName);
        relation.setDirectSuperiorCode(directSuperiorCode);
        relation.setSort(0);

        if (isMain) {
            userDepartmentRepository.clearMainByUserCode(user.getCode());
        }

        userDepartmentRepository.insert(relation);
        log.info("添加用户到部门成功: userId={}, departmentId={}, isMain={}",
                userId, departmentId, isMain);

        return relation;
    }

    /**
     * 从部门移除用户
     *
     * @param userId       用户ID
     * @param departmentId 部门ID
     * @return 是否移除成功
     */
    @Transactional
    public boolean removeUserFromDepartment(Long userId, Long departmentId) {
        var user = userRepository.findById(userId);
        if (user == null) {
            throw new BusinessException(3001, "用户不存在");
        }
        var dep = departmentRepository.findById(departmentId);
        if (dep == null) {
            throw new BusinessException(3002, "部门不存在");
        }
        var relation = userDepartmentRepository.findByUserCodeAndDeptCode(user.getCode(), dep.getCode());
        if (relation == null) {
            throw new BusinessException(3005, "用户部门关系不存在");
        }

        var isMain = relation.isMainDepartment();
        userDepartmentRepository.deleteById(relation.getId());
        log.info("从部门移除用户成功: userId={}, departmentId={}", userId, departmentId);

        if (isMain) {
            var newMain = userDepartmentRepository.findMainByUserCode(user.getCode());
            if (newMain != null) {
                var next = newMain.copy();
                next.setAsMainDepartment();
                userDepartmentRepository.update(newMain, next);
            }
        }

        return true;
    }

    private UserManageVo.DepartmentVo convertToDepartmentInfo(UserDepartment relation) {
        return convertToDepartmentInfo(relation, Collections.emptyMap());
    }

    private UserManageVo.DepartmentVo convertToDepartmentInfo(
            UserDepartment relation, Map<String, Department> departmentMap) {
        var info = UserManageVo.DepartmentVo.from(relation);

        var department = departmentMap.get(relation.getDeptCode());
        if (department != null) {
            info.setDeptName(department.getName());
        }

        if (relation.getOrgCode() != null) {
            var org = departmentMap.get(relation.getOrgCode());
            if (org != null) {
            }
        }

        return info;
    }

    private Map<String, Department> buildDepartmentMap(List<UserDepartment> relations) {
        var allCodes = new ArrayList<String>();
        for (var r : relations) {
            allCodes.add(r.getDeptCode());
            if (r.getOrgCode() != null) {
                allCodes.add(r.getOrgCode());
            }
        }
        if (allCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        return departmentRepository.findByCodes(allCodes).stream()
                .collect(Collectors.toMap(Department::getCode, v -> v, (a, b) -> a));
    }
}
