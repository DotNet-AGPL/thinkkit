package com.thinkkit.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
/**
 * MyBatis-Plus 配置类
 *
 * <p>配置 MyBatis-Plus 拦截器链，包含：</p>
 * <ol>
 *   <li>SCD2 当前版本过滤 - 拉链表自动追加 valid_to IS NULL</li>
 *   <li>分页器 - 按 database.provider 选择 SQLite / PostgreSQL 方言</li>
 * </ol>
 **/
@Configuration
@MapperScan({"com.thinkkit.**.mapper"})
public class MyBatisConfig {

    private final DatabaseProperties databaseProperties;

    public MyBatisConfig(DatabaseProperties databaseProperties) {
        this.databaseProperties = databaseProperties;
    }

    /**
     * 配置 MyBatis-Plus 拦截器链
     *
     * <p>拦截器执行顺序：SCD2 当前版本过滤 → 分页器</p>
     * <p>SCD2 过滤器必须放在分页器之前：分页插件执行 COUNT 查询时也要带上
     * {@code valid_to IS NULL}，否则总记录数会把历史版本算进去。</p>
     *
     * @return MybatisPlusInterceptor 实例
     */
    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        var interceptor = new MybatisPlusInterceptor();

        // 1. SCD2 当前版本过滤（拉链表自动追加 valid_to IS NULL）
        interceptor.addInnerInterceptor(new com.thinkkit.common.scd2.Scd2CurrentVersionInterceptor());

        // 2. 分页插件（方言跟随 database.provider）
        var dbType = "Postgres".equalsIgnoreCase(databaseProperties.getProvider())
                ? DbType.POSTGRE_SQL
                : DbType.SQLITE;
        var paginationInterceptor = new PaginationInnerInterceptor(dbType);
        // 设置请求的页面大于最大页后操作，true 调回到首页，false 继续请求，默认 false
        paginationInterceptor.setOverflow(false);
        // 设置最大单页限制数量，默认 500 条，-1 不受限制
        paginationInterceptor.setMaxLimit(500L);
        interceptor.addInnerInterceptor(paginationInterceptor);

        return interceptor;
    }
}
