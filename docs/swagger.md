# Swagger/OpenAPI 学习笔记

## 一、什么是 Swagger/OpenAPI

Swagger 是一套开源的 API 文档规范（OpenAPI Specification）和工具集，用于设计、构建、记录和使用 RESTful API。

### 核心组件

| 组件 | 说明 |
|------|------|
| **OpenAPI** | API 规范标准（JSON/YAML 格式） |
| **Swagger UI** | 可视化 API 文档界面 |
| **Swagger Editor** | 在线编辑 OpenAPI 规范的工具 |
| **SpringDoc** | Spring Boot 集成 OpenAPI 的库 |

---

## 二、Spring Boot 集成 Swagger（SpringDoc）

### 2.1 添加依赖

在 `pom.xml` 中添加 SpringDoc OpenAPI 依赖：

```xml
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-starter-webmvc-ui</artifactId>
<version>2.8.16</version>
</dependency>
```

> ⚠️ **版本兼容性注意**：
> - Spring Boot 3.x 需要使用 SpringDoc 2.x 版本
> - Spring Boot 2.x 使用 SpringDoc 1.x 版本
> - 版本不匹配会导致 `NoSuchMethodError` 等错误

### 2.2 基础配置

创建配置类 `OpenApiConfig.java`：

```java
package com.thinkkit.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.Components;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            // API 基本信息
            .info(new Info()
                .title("ThinkKit API 文档")
                .description("ThinkKit 项目接口文档")
                .version("1.0.0")
                .contact(new Contact()
                    .name("开发团队")
                    .email("dev@example.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0")))
            // 配置 JWT 安全认证
            .components(new Components()
                .addSecuritySchemes("bearer-jwt",
                    new SecurityScheme()
                        .type(SecurityScheme.Type.HTTP)
                        .scheme("bearer")
                        .bearerFormat("JWT")
                        .description("请输入 JWT Token")))
            .addSecurityItem(new SecurityRequirement()
                .addList("bearer-jwt"));
    }
}
```

### 2.3 配置 API 路径前缀

在 `application.yml` 中配置：

```yaml
springdoc:
  api-docs:
    enabled: true
    path: /v3/api-docs
  swagger-ui:
    enabled: true
    path: /swagger-ui.html
    operationsSorter: method
    tagsSorter: alpha
```

---

## 三、注解使用详解

### 3.1 控制器层注解

```java
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/user")
@Tag(name = "用户管理", description = "用户相关接口")  // API 分组标签
public class UserController {

    @GetMapping("/me")
    @Operation(
        summary = "获取当前用户信息",
        description = "获取当前登录用户的详细信息"
    )
    @SecurityRequirement(name = "bearer-jwt")  // 需要 JWT 认证
    public Result<User> getCurrentUser() {
        // ...
    }

    @PostMapping("/register")
    @Operation(
        summary = "用户注册",
        description = "新用户注册接口，无需认证"
    )
    // 无需 @SecurityRequirement，表示公开接口
    public Result<User> register(@RequestBody RegisterRequest request) {
        // ...
    }
}
```

### 3.2 常用注解速查表

| 注解 | 作用 | 使用位置 |
|------|------|----------|
| `@Tag` | API 分组标签 | Controller 类 |
| `@Operation` | 接口说明 | 方法 |
| `@Parameter` | 参数说明 | 方法参数 |
| `@Schema` | 模型字段说明 | DTO/Entity 类或字段 |
| `@SecurityRequirement` | 安全认证要求 | 类或方法 |
| `@ApiResponse` | 响应说明 | 方法 |
| `@Hidden` | 隐藏接口/字段 | 类、方法、字段 |

### 3.3 DTO 注解示例

```java
import io.swagger.v3.oas.annotations.media.Schema;

@Data
@Schema(description = "用户注册请求")
public class RegisterRequest {

    @Schema(
        description = "用户名",
        requiredMode = Schema.RequiredMode.REQUIRED,
        example = "zhangsan"
    )
    private String username;

    @Schema(
        description = "密码",
        requiredMode = Schema.RequiredMode.REQUIRED,
        example = "123456",
        minLength = 6,
        maxLength = 20
    )
    private String password;

    @Schema(
        description = "邮箱",
        example = "zhangsan@example.com"
    )
    private String email;
}
```

---

## 四、访问地址

启动应用后，可通过以下地址访问：

| 地址 | 说明 |
|------|------|
| `http://localhost:8080/v3/api-docs` | OpenAPI JSON 文档 |
| `http://localhost:8080/swagger-ui.html` | Swagger UI 可视化界面 |
| `http://localhost:8080/swagger-ui/index.html` | Swagger UI 备用地址 |

---

## 五、常见问题与解决

### 5.1 500 错误：NoSuchMethodError

**现象**：访问 `/v3/api-docs` 返回 500 错误

**原因**：SpringDoc 版本与 Spring Boot 版本不兼容

**解决**：升级 SpringDoc 版本
```xml
<!-- 升级前 -->
<version>2.6.0</version>

<!-- 升级后 -->
<version>2.8.16</version>
```

### 5.2 接口不显示或显示不全

**检查清单**：
1. 确认 `@RestController` 注解已添加
2. 确认 `@RequestMapping` 路径正确
3. 检查是否有 `@Hidden` 注解隐藏了接口
4. 确认 `springdoc.api-docs.enabled=true`

### 5.3 JWT 认证不生效

**检查清单**：
1. 确认 `OpenApiConfig` 中配置了 `SecurityScheme`
2. 确认接口添加了 `@SecurityRequirement(name = "bearer-jwt")`
3. 在 Swagger UI 中点击 "Authorize" 按钮输入 Token

### 5.4 路径前缀问题

如果 API 有统一前缀（如 `/api`），需要确保：
1. 应用配置中设置了 `server.servlet.context-path=/api`
2. 或在 Swagger 配置中调整路径

---

## 六、进阶配置

### 6.1 分组显示 API

```java
@Bean
public GroupedOpenApi publicApi() {
    return GroupedOpenApi.builder()
        .group("公开接口")
        .pathsToMatch("/public/**")
        .build();
}

@Bean
public GroupedOpenApi userApi() {
    return GroupedOpenApi.builder()
        .group("用户接口")
        .pathsToMatch("/user/**", "/auth/**")
        .build();
}
```

### 6.2 自定义响应示例

```java
@Operation(
    summary = "获取用户",
    responses = {
        @ApiResponse(
            responseCode = "200",
            description = "成功",
            content = @Content(
                mediaType = "application/json",
                schema = @Schema(implementation = User.class),
                examples = @ExampleObject(
                    name = "示例",
                    value = "{\"id\": 1, \"username\": \"zhangsan\"}"
                )
            )
        ),
        @ApiResponse(
            responseCode = "404",
            description = "用户不存在"
        )
    }
)
```

---

## 七、最佳实践

1. **版本管理**：保持 SpringDoc 版本与 Spring Boot 版本兼容
2. **文档注释**：所有接口都应添加 `@Operation` 说明
3. **字段说明**：DTO 字段添加 `@Schema` 说明和示例值
4. **安全标注**：需要认证的接口明确标注 `@SecurityRequirement`
5. **分组清晰**：按业务模块对 API 进行分组
6. **示例值**：为参数和响应提供有意义的示例值
7. **隐藏内部接口**：使用 `@Hidden` 隐藏内部或测试接口

---

## 八、参考资源

- [SpringDoc 官方文档](https://springdoc.org/)
- [OpenAPI 3.0 规范](https://swagger.io/specification/)
- [Swagger UI 演示](https://petstore.swagger.io/)
