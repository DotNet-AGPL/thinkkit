package com.thinkkit;

import com.thinkkit.config.FullQualifiedBeanNameGenerator;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableAspectJAutoProxy(
        proxyTargetClass = true,    // 使用 CGLIB 代理（默认 false 使用 JDK 动态代理）
        exposeProxy = true          // 暴露代理对象，可通过 AopContext.currentProxy() 获取
)
@EnableCaching
@MapperScan({"com.thinkkit.**.mapper"})
@ComponentScan(
        basePackages = "com.thinkkit",
        nameGenerator = FullQualifiedBeanNameGenerator.class
)
public class ThinkKitApplication {

    public static void main(String[] args) {
        SpringApplication.run(ThinkKitApplication.class, args);
    }
}