package com.thinkkit.config;

import com.baomidou.dynamic.datasource.annotation.DS;
import com.thinkkit.datasource.util.DataSourceHelper;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.lang.reflect.Method;


@Slf4j
@Aspect
@Component
@Order(0)  // 确保在其他切面之前执行
public class TransactionDsCheckAspect {

    /**
     * 检测 @DS 和 @Transactional 的冲突
     *
     * <p>注意：使用 JoinPoint 方式避免 argNames 问题。</p>
     */
    @Before("@annotation(com.baomidou.dynamic.datasource.annotation.DS) && " +
            "@annotation(org.springframework.transaction.annotation.Transactional)")
    public void check() {
        if (!TransactionSynchronizationManager.isActualTransactionActive()) {
            return; // 事务未开启，没问题
        }
        // 事务已开启，警告！
        log.warn("检测到 @DS 在 @Transactional 之后执行，" +
                        "数据源切换可能失效！当前数据源: {}",
                DataSourceHelper.getCurrentDs());
    }
}