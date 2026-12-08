package com.thinkkit.config;

import com.thinkkit.datasource.decorator.DataSourceTaskDecorator;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * 异步任务配置
 *
 * <p>配置异步任务线程池，支持租户上下文和数据源上下文传递。</p>
 *
 * <p>功能说明：</p>
 * <ul>
 *   <li>配置操作记录记录线程池</li>
 *   <li>配置批量操作线程池</li>
 *   <li>集成 DataSourceTaskDecorator 实现租户和数据源上下文传递</li>
 * </ul>
 */
@Slf4j
@Configuration
@EnableAsync
public class AsyncConfig {

    /**
     * 数据源与租户上下文任务装饰器
     * <p>用于在异步任务中同时传递租户上下文和数据源上下文</p>
     */
    @Bean
    public DataSourceTaskDecorator dataSourceTaskDecorator() {
        log.info("数据源与租户上下文任务装饰器初始化完成");
        return new DataSourceTaskDecorator();
    }

    /**
     * 操作记录记录线程池
     * <p>支持租户上下文和数据源上下文传递</p>
     */
    @Bean("operationLogTaskExecutor")
    public Executor operationLogTaskExecutor(DataSourceTaskDecorator dataSourceTaskDecorator) {
        var executor = new ThreadPoolTaskExecutor();
        // 核心线程数
        executor.setCorePoolSize(5);
        // 最大线程数
        executor.setMaxPoolSize(20);
        // 队列容量
        executor.setQueueCapacity(500);
        // 线程名称前缀
        executor.setThreadNamePrefix("operation-log-");
        // 拒绝策略：CallerRunsPolicy 由调用线程执行
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        // 允许核心线程超时
        executor.setAllowCoreThreadTimeOut(true);
        // 线程空闲时间（秒）
        executor.setKeepAliveSeconds(60);
        // 等待所有任务完成后再关闭线程池
        executor.setWaitForTasksToCompleteOnShutdown(true);
        // 等待时间（秒）
        executor.setAwaitTerminationSeconds(60);
        // 设置数据源与租户上下文装饰器
        executor.setTaskDecorator(dataSourceTaskDecorator);

        executor.initialize();
        log.info("操作记录线程池初始化完成（已启用租户和数据源上下文传递）");
        return executor;
    }

    /**
     * 批量操作记录记录线程池（更大的容量）
     * <p>支持租户上下文和数据源上下文传递</p>
     */
    @Bean("batchTaskExecutor")
    public Executor batchTaskExecutor(DataSourceTaskDecorator dataSourceTaskDecorator) {
        var executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(10);
        executor.setMaxPoolSize(50);
        executor.setQueueCapacity(1000);
        executor.setThreadNamePrefix("batch-op-log-");
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        executor.setAllowCoreThreadTimeOut(true);
        executor.setKeepAliveSeconds(120);
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(120);
        // 设置数据源与租户上下文装饰器
        executor.setTaskDecorator(dataSourceTaskDecorator);

        executor.initialize();
        log.info("批量操作记录线程池初始化完成（已启用租户和数据源上下文传递）");
        return executor;
    }
}
