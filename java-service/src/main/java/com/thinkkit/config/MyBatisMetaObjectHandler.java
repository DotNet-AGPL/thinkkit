package com.thinkkit.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.thinkkit.sysModule.sysUser.domain.User;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 自动填充处理器
 *
 * <p>自动填充以下字段：</p>
 * <ul>
 *   <li>createTime - 创建时间</li>
 *   <li>updateTime - 更新时间</li>
 *   <li>createByCode - 创建人编码</li>
 *   <li>updateByCode - 更新人编码</li>
 *   <li>deleted - 逻辑删除标记</li>
 * </ul>
 **/
@Slf4j
@Component
public class MyBatisMetaObjectHandler implements MetaObjectHandler {

    /**
     * 插入时自动填充
     *
     * <p>填充顺序：时间字段 → 用户字段</p>
     */
    @Override
    public void insertFill(MetaObject metaObject) {
        log.debug("开始插入填充...");

        // 填充创建时间
        this.strictInsertFill(metaObject, "createTime", LocalDateTime.class, LocalDateTime.now());

        // 填充更新时间
        this.strictInsertFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());

        // 填充逻辑删除字段（未删除状态）
        this.strictInsertFill(metaObject, "deleted", Boolean.class, false);

        // 填充版本链字段（SCD2）：新行 = 当前版本
        this.strictInsertFill(metaObject, "uid", String.class, java.util.UUID.randomUUID().toString());
        this.strictInsertFill(metaObject, "validFrom", LocalDateTime.class, LocalDateTime.now());

        // 填充创建人编码（与 .NET CreateByCode 一致，存用户 code）
        var currentUserCode = getCurrentUserCode();
        if (currentUserCode != null) {
            this.strictInsertFill(metaObject, "createByCode", String.class, currentUserCode);
            this.strictInsertFill(metaObject, "updateByCode", String.class, currentUserCode);
        }
    }

    /**
     * 更新时自动填充
     */
    @Override
    public void updateFill(MetaObject metaObject) {
        log.debug("开始更新填充...");

        // 填充更新时间
        this.strictUpdateFill(metaObject, "updateTime", LocalDateTime.class, LocalDateTime.now());

        // 填充更新人编码
        var currentUserCode = getCurrentUserCode();
        if (currentUserCode != null) {
            this.strictUpdateFill(metaObject, "updateByCode", String.class, currentUserCode);
        }
    }

    /**
     * 获取当前登录用户编码
     */
    private String getCurrentUserCode() {
        try {
            var authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication != null && authentication.isAuthenticated()
                    && !"anonymousUser".equals(authentication.getPrincipal())) {
                var principal = authentication.getPrincipal();
                if (principal instanceof User user) {
                    return user.getCode();
                } else if (principal instanceof String code) {
                    return code;
                }
            }
        } catch (Exception e) {
            log.warn("获取当前用户编码失败: {}", e.getMessage());
        }
        return null;
    }
}
