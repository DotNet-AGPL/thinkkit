package com.thinkkit.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 数据库配置属性类（对齐 .NET 端 <c>DatabaseOptions</c> / <c>Database:Provider</c>）
 *
 * <p>仅表达"当前使用哪种数据库提供程序"，供 /system/info 等展示用；
 * 实际连接串仍在 {@code spring.datasource} 下配置。</p>
 *
 * <p>配置示例（application.yml）：</p>
 * <pre>
 * database:
 *   provider: SQLite
 * </pre>
 *
 * <p>注意：Java 端当前只支持 SQLite，切换数据库时需同时改 {@code spring.datasource} 与该项。</p>
 **/
@Data
@Component
@ConfigurationProperties(prefix = "database")
public class DatabaseProperties {

    /**
     * 数据库提供程序名称（SQLite / MySQL / Postgres …）
     *
     * <p>默认值与 .NET 端 {@code DatabaseOptions.Provider} 保持一致。</p>
     */
    private String provider = "SQLite";
}