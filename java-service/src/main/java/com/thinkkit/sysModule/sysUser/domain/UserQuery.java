package com.thinkkit.sysModule.sysUser.domain;

import java.util.List;

/**
 * 用户分页查询条件
 *
 * @param keyword   关键词（用户名 / 账号 / 手机号）
 * @param userCodes 限定用户编码集合；{@code null} 表示不限制，空集合表示无匹配
 * @param status    状态
 */
public record UserQuery(String keyword, List<String> userCodes, User.Status status) {

    public static UserQuery of(String keyword, List<String> userCodes, User.Status status) {
        return new UserQuery(keyword, userCodes, status);
    }
}
