package com.thinkkit.sysModule.sysAi.application;

import com.thinkkit.exception.BusinessException;
import com.thinkkit.sysModule.sysRelation.application.RoleAppService;
import com.thinkkit.sysModule.sysUser.domain.User;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/**
 * AI 接口授权：管理员直接放行，其余按菜单权限码判断。
 * <p>项目里 principal 的 authorities 为空，不能使用 @PreAuthorize。</p>
 */
@Component
@RequiredArgsConstructor
public class AiPermissionGuard {

    public static final String ASSISTANT = "ai:assistant";
    public static final String OPS = "ai:ops";
    public static final String PROVIDER = "ai:provider";

    private final RoleAppService roleAppService;

    public void require(User user, String permission) {
        if (user == null) {
            throw new BusinessException(401, "未授权访问，请先登录");
        }

        if (user.isAdmin()) {
            return;
        }

        if (!roleAppService.hasPermissionByCode(user.getCode(), permission)) {
            throw new BusinessException(403, "无权限访问");
        }
    }
}
