package com.thinkkit.sysModule.sysUser.infrastructure.mapper;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.github.yulichang.wrapper.MPJLambdaWrapper;
import com.github.yulichang.base.MPJBaseMapper;
import com.thinkkit.sysModule.sysUser.domain.User;
import org.apache.ibatis.annotations.Mapper;

import java.time.LocalDateTime;

/**
 * 用户Mapper接口
 */
@Mapper
public interface UserMapper extends MPJBaseMapper<User> {

    /**
     * 根据账号查询用户
     *
     * @param code 账号
     * @return 用户信息
     */
    default User selectByCode(String code) {
        var wrapper = new MPJLambdaWrapper<User>()
                .eq(User::getCode, code)
                .eq(User::getDeleted, false);

        return selectPage(new Page<>(1,1), wrapper).getRecords().stream().findFirst().orElse(null);
    }

    /**
     * 根据手机号查询用户
     *
     * @param phone 手机号
     * @return 用户信息
     */
    default User selectByPhone(String phone) {
        var wrapper = new MPJLambdaWrapper<User>()
                .eq(User::getPhone, phone)
                .eq(User::getDeleted, false);

        return selectPage(new Page<>(1, 1, false), wrapper).getRecords().stream()
                .findFirst().orElse(null);
    }

        /**
     * 根据用户名查询用户（登录用，与 .NET GetByUsernameAsync 一致）
     *
     * @param username 用户名
     * @return 用户信息
     */
    default User selectByUsername(String username) {
        var wrapper = new MPJLambdaWrapper<User>()
                .eq(User::getUsername, username)
                .eq(User::getDeleted, false);

        return selectPage(new Page<>(1, 1, false), wrapper).getRecords().stream()
                .findFirst().orElse(null);
    }

    /**
     * 更新最后登录信息
     *
     * @param userId    用户ID
     * @param loginTime 登录时间
     * @param loginIp   登录IP
     * @return 影响行数
     */
    default int updateLastLoginInfo(Long userId, LocalDateTime loginTime, String loginIp) {
        return update(null, new LambdaUpdateWrapper<User>()
                .eq(User::getId, userId)
                .set(User::getLastLoginTime, loginTime)
                .set(User::getLastLoginIp, loginIp));
    }
}
