package com.thinkkit.config;

import com.thinkkit.common.storage.FileStoragePathProvider;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.ViewControllerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;

@Configuration
@RequiredArgsConstructor
public class WebMvcConfig implements WebMvcConfigurer {

    private final RequestLoggingInterceptor requestLoggingInterceptor;
    private final FileStoragePathProvider storagePathProvider;

    private final static String staticResourcesPath = Path.of(System.getProperty("user.dir"), "wwwroot", "static").toString();

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/files/**")
                .addResourceLocations("file:" + storagePathProvider.getAbsoluteUploadPath() + File.separator);

        registry.addResourceHandler("/static/**")
                .addResourceLocations("file:" + staticResourcesPath + File.separator)
                .setCachePeriod(10 * 60)   // 10 分钟
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        var requested = location.createRelative(resourcePath);
                        if (requested.isFile() && requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        var index = location.createRelative("index.html");

                        return index.exists() && index.isReadable() ? index : null;
                    }
                });
    }

    @Override
    public void addViewControllers(ViewControllerRegistry registry) {
        // 根路径直达前端：/ 与 /index.html 统一跳到 /static/（Spring 会自动带上 context-path）
        registry.addRedirectViewController("/", "/static/");
        registry.addRedirectViewController("/index.html", "/static/");
    }

    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        registry.addInterceptor(requestLoggingInterceptor)
                .addPathPatterns("/**")
                .excludePathPatterns(
                        "/swagger-ui/**",
                        "/v3/api-docs/**",
                        "/swagger-resources/**",
                        "/webjars/**",
                        "/error",
                        "/files/**",
                        "/static/**"
                );
    }
}