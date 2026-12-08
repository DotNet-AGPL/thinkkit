package com.thinkkit.sysModule.sysRole.domain;

import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepository;

import java.util.Collection;
import java.util.List;

/**
 * 角色仓储（领域接口）。
 */
public interface RoleRepository extends BaseRepository<Role> {

    /**
     * 所有启用角色（按 sort/id 升序）
     */
    List<Role> findAllEnabled();

    /**
     * 编码是否已存在（排除指定编码）
     */
    int existsByCode(String code, String excludeCode);

    /**
     * 分页查询
     */
    Paged<Role> findPage(String keyword, Boolean status, int pageNo, int size);

    /**
     * 用户直接分配的角色
     */
    List<Role> findByUserCode(String userCode);

    /**
     * 部门关联的角色
     */
    List<Role> findByDeptCode(String deptCode);

    /**
     * 用户通过部门继承的角色
     */
    List<Role> findInheritedByUserCode(String userCode);

    /**
     * 按主键集合查询
     */
    List<Role> findByIds(List<Long> ids);

    /**
     * 按编码集合查询
     */
    List<Role> findByCodes(Collection<String> codes);

    /**
     * 插入角色；编码已存在（含已删除）时恢复并覆盖字段
     */
    int insertOrRestore(Role role);

    /**
     * 清空角色主页菜单编码
     */
    int clearHomeMenuCode(String roleCode);
}
