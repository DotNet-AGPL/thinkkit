package com.thinkkit.config;

import com.thinkkit.util.sqlparse.MyBatisSqlInterceptor;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.apache.ibatis.session.SqlSessionFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import java.util.List;

/**
 * SQL器配置
 * 注册MyBatis SQL器
 * <p>
 * 已升级至 MyBatis-Plus 3.5.9 + JSqlParser 4.9，版本冲突已解决
 * </p>
 */
@Slf4j
@Configuration
public class MyBatisSqlInterceptorConfig {

    private final List<SqlSessionFactory> sqlSessionFactories;
    private final MyBatisSqlInterceptor myBatisSqlInterceptor;

    public MyBatisSqlInterceptorConfig(@Lazy List<SqlSessionFactory> sqlSessionFactories,
                                       @Lazy MyBatisSqlInterceptor myBatisSqlInterceptor) {
        this.sqlSessionFactories = sqlSessionFactories;
        this.myBatisSqlInterceptor = myBatisSqlInterceptor;
    }

    @PostConstruct
    public void addSqlInterceptor() {
        log.info("开始注册 SQL 器...");
        
        if (sqlSessionFactories == null || sqlSessionFactories.isEmpty()) {
            log.warn("SqlSessionFactory 未初始化，跳过 SQL 器注册");
            return;
        }

        if (myBatisSqlInterceptor == null) {
            log.warn("SqlInterceptor 未找到，跳过 SQL 器注册");
            return;
        }

        log.info("SqlInterceptor 实例: {}", myBatisSqlInterceptor.getClass().getName());

        for (var sqlSessionFactory : sqlSessionFactories) {
            var configuration = sqlSessionFactory.getConfiguration();
            // 检查器是否已注册
            var alreadyRegistered = configuration.getInterceptors().stream()
                    .anyMatch(interceptor -> interceptor instanceof MyBatisSqlInterceptor);
            if (!alreadyRegistered) {
                configuration.addInterceptor(myBatisSqlInterceptor);
                log.info("SQL器注册成功，已添加到 SqlSessionFactory: {}", sqlSessionFactory);
            } else {
                log.info("SQL器已存在，跳过注册");
            }
        }
    }
}