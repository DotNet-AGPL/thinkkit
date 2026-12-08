package com.thinkkit.datasource.decorator;

import com.baomidou.dynamic.datasource.toolkit.DynamicDataSourceContextHolder;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.task.TaskDecorator;
import org.springframework.lang.NonNull;

/**
 * 数据源上下文任务装饰器
 *
 * <p>用于在异步任务中传递数据源上下文，解决 ThreadLocal 在异步线程中丢失的问题。</p>
 *
 * <p>使用场景：</p>
 * <ul>
 *   <li>@Async 异步方法执行</li>
 *   <li>线程池任务执行</li>
 *   <li>CompletableFuture 异步操作</li>
 * </ul>
 *
 * <p>配置示例：</p>
 * <pre>
 * &#064;Configuration
 * &#064;EnableAsync
 * public class AsyncConfig implements AsyncConfigurer {
 *
 *     &#064;Autowired
 *     private DataSourceTaskDecorator dataSourceTaskDecorator;
 *
 *     &#064;Override
 *     public Executor getAsyncExecutor() {
 *         ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
 *         executor.setTaskDecorator(dataSourceTaskDecorator);
 *         // ... 其他配置
 *         return executor;
 *     }
 * }
 * </pre>
 *
 * <p>注意：dynamic-datasource 需要开启 TTL 模式才能在异步线程中自动传递：</p>
 * <pre>
 * spring:
 *   datasource:
 *     dynamic:
 *       ttl: true  # 开启 TransmittableThreadLocal 模式
 * </pre>
 **/
@Slf4j
public class DataSourceTaskDecorator implements TaskDecorator {

    /**
     * 装饰 Runnable 任务，在异步线程中传递数据源上下文
     *
     * <p>执行流程：</p>
     * <ol>
     *   <li>捕获数据源上下文</li>
     *   <li>在异步线程中设置数据源上下文</li>
     *   <li>执行原始任务</li>
     *   <li>清理数据源上下文（防止线程池复用导致的上下文污染）</li>
     * </ol>
     *
     * @param runnable 原始任务
     * @return 装饰后的任务
     */
    @NonNull
    @Override
    public Runnable decorate(@NonNull Runnable runnable) {
        // ========== 数据源上下文捕获 ==========
        var dataSource = DynamicDataSourceContextHolder.peek();
        var hasDataSourceContext = (dataSource != null);

        // 如果没有数据源上下文，直接返回原任务（优化）
        if (!hasDataSourceContext) {
            log.debug("当前无数据源上下文，跳过上下文传递");
            return runnable;
        }

        // 返回装饰后的任务
        return () -> {
            // 保存异步线程原有的上下文（用于恢复）
            var originalDataSource = (String)null;

            try {
                // ========== 设置数据源上下文 ==========
                originalDataSource = DynamicDataSourceContextHolder.peek();
                DynamicDataSourceContextHolder.push(dataSource);
                log.trace("异步任务设置数据源: {}", dataSource);

                // 执行原始任务
                runnable.run();

            } catch (Exception e) {
                log.error("异步任务执行异常", e);
                throw e;

            } finally {
                // ========== 清理数据源上下文 ==========
                DynamicDataSourceContextHolder.clear();
                if (originalDataSource != null) {
                    DynamicDataSourceContextHolder.push(originalDataSource);
                }
                log.trace("异步任务清理数据源上下文完成");
            }
        };
    }
}
