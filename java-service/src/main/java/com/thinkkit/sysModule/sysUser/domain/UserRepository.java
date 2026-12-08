package com.thinkkit.sysModule.sysUser.domain;

import com.thinkkit.common.page.Paged;
import com.thinkkit.common.repository.BaseRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 用户仓储（领域接口）
 */
public interface UserRepository extends BaseRepository<User> {

    /**
     * 按手机号查询当前版本
     */
    User findByPhone(String phone);

    /**
     * 按用户名查询当前版本（登录用，与 .NET GetByUsernameAsync 一致）
     */
    User findByUsername(String username);

    /**
     * 账号是否已存在（启用且未删除）
     */
    boolean existsByCode(String code);

    /**
     * 邮箱是否已存在（启用且未删除）
     */
    boolean existsByEmail(String email);

    /**
     * 手机号是否已存在（启用且未删除）
     */
    boolean existsByPhone(String phone);

    /**
     * 启用状态的用户（供下拉选择器使用，仅 code/username）
     */
    List<User> findEnabledOptions();

    /**
     * 按编码集合查询
     */
    List<User> findByCodes(List<String> codes);

    /**
     * 按主键集合查询
     */
    List<User> findByIds(List<Long> ids);

    /**
     * 更新最后登录信息
     */
    int updateLastLoginInfo(Long userId, LocalDateTime loginTime, String loginIp);

    /**
     * 分页查询
     *
     * @param query  关键词 / 用户编码集合（null 表示不限）/ 状态
     * @param pageNo 页码（从 1 开始）
     * @param size   每页条数
     */
    Paged<User> page(UserQuery query, int pageNo, int size);
}
