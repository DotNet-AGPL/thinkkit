# Vue3 SPA 由后端托管 + 多级目录部署方案

> 适用于 Spring Boot 3.x 与 ASP.NET Core 10+，前端 Vue3 (Vite) 通用。

## 目录

- [1. 概述](#1-概述)
- [2. 前置条件](#2-前置条件)
- [3. 前端改造](#3-前端改造)
  - [3.1 Vite 构建配置 — 相对路径](#31-vite-构建配置--相对路径)
  - [3.2 运行时配置读取](#32-运行时配置读取)
  - [3.3 Vue Router — history 模式 + 动态 base](#33-vue-router--history-模式--动态-base)
  - [3.4 Axios — 动态 apiBase](#34-axios--动态-apibase)
- [4. Spring Boot 实现](#4-spring-boot-实现)
  - [4.1 关闭默认资源映射](#41-关闭默认资源映射)
  - [4.2 静态资源服务 + SPA 回退](#42-静态资源服务--spa-回退)
  - [4.3 运行时配置注入](#43-运行时配置注入)
  - [4.4 API 路径重写](#44-api-路径重写)
  - [4.5 Security 白名单](#45-security-白名单)
- [5. 构建与部署](#5-构建与部署)
  - [5.1 构建脚本](#51-构建脚本)
  - [5.2 部署目录结构](#52-部署目录结构)
  - [5.3 启动部署](#53-启动部署)
- [6. 完整请求流程](#6-完整请求流程)
  - [6.1 首次访问](#61-首次访问)
  - [6.2 SPA 页面刷新](#62-spa-页面刷新)
  - [6.3 API 请求](#63-api-请求)
- [7. 常见问题排查](#7-常见问题排查)
- [8. 迁移检查清单 (Spring Boot)](#8-迁移检查清单-spring-boot)
- [9. ASP.NET Core 实现](#9-aspnet-core-实现)
  - [9.1 静态文件服务 + SPA 回退](#91-静态文件服务--spa-回退)
  - [9.2 AppConfigInjectMiddleware — 运行时配置注入](#92-appconfiginjectmiddleware--运行时配置注入)
  - [9.3 ApiPathRewriteMiddleware — API 路径重写](#93-apipathrewritemiddleware--api-路径重写)
  - [9.4 多级目录支持](#94-多级目录支持)
  - [9.5 中间件管道顺序](#95-中间件管道顺序)
  - [9.6 Security — 静态资源白名单](#96-security--静态资源白名单)
  - [9.7 ASP.NET Core 迁移检查清单](#97-aspnet-core-迁移检查清单)

---

## 1. 概述

**目标**：让 Vue3 (Vite) 构建的 SPA 前端由 Spring Boot 后端直接托管运行，同时支持通过 `context-path` 部署在任意层级目录下（如 `/`、`/app/`、`/app/v1/`），无需重新构建前端。

**核心挑战**：

- SPA 使用 Vue Router history 模式时，刷新页面会产生真实的服务器请求，后端必须将未知路径回退到 `index.html`
- 生产构建使用 `base: './'` 后，HTML 中的 `<base href>` 和 JS 中的 `createWebHistory(base)` 必须随部署路径动态变化
- API 请求路径（如 `/api/user`）需要与 Controller 的 `@RequestMapping("/user")` 对接，但要对外暴露统一的 `/api` 前缀

**解决方案概览**：

| 机制 | 所属 | 作用 |
|------|------|------|
| 相对路径构建 | 前端 Vite | `base: './'`，产物可在任意路径深度使用 |
| SPA 回退解析器 | 后端 Spring | 自定义 `PathResourceResolver`，未知路径返回 `index.html` |
| 运行时配置注入 | 后端 Filter | 拦截 HTML 响应，注入 `<base href>` 和 `window.__APP_CONFIG__` |
| API 路径重写 | 后端 Filter | 将 `/api/xxx` 剥离前缀后转发给 Controller |

---

## 2. 前置条件

| 技术 | 版本要求 |
|------|----------|
| Vue | 3.x |
| Vite | 5.x+ |
| Vue Router | 4.x (history 模式) |
| Axios | 1.x |
| Spring Boot | 3.x |
| Java | 17+ |

---

## 3. 前端改造

### 3.1 Vite 构建配置 — 相对路径

**文件**：`vite.config.ts`

```typescript
export default defineConfig(({ mode }) => ({
  plugins: [vue()],
  base: mode === 'development' ? '/static/' : './',  // 生产构建使用相对路径
  // ...
}))
```

- **生产环境 `base: './'`**：所有打包后的 JS/CSS/图片引用全部使用相对路径（如 `./assets/index-abc123.js`），而非绝对路径（如 `/static/assets/index-abc123.js`）。这使得同一份 `dist/` 产物可以部署在任意 URL 深度下正常工作。
- **开发环境 `base: '/static/'`**：与后端服务路径保持一致，方便 Vite dev server 代理调试。

### 3.2 运行时配置读取

前端启动时从 `window.__APP_CONFIG__` 读取运行环境参数（由后端 Filter 在 HTML 响应中注入）。

**文件**：`src/config/types.ts`

```typescript
export interface AppConfig {
  pathBase: string   // 如 "/app/v1/" 或 "/"
  apiBase: string    // 如 "/app/v1/api" 或 "/api"
  appBase: string    // 如 "/app/v1/static/" 或 "/static/"
}
```

**文件**：`src/config/defaults.ts`

```typescript
export const DEFAULT_APP_CONFIG: AppConfig = {
  pathBase: '/',
  apiBase: '/api',
  appBase: '/static/',
}
```

**文件**：`src/config/index.ts`

```typescript
function loadConfig(): AppConfig {
  const runtime = window.__APP_CONFIG__ ?? {}

  return {
    pathBase: normalizeBasePath(runtime.pathBase ?? DEFAULT_APP_CONFIG.pathBase),
    apiBase: (
      runtime.apiBase ??
      import.meta.env.VITE_API_BASE_URL ??
      DEFAULT_APP_CONFIG.apiBase
    ).replace(/\/$/, ''),
    appBase: normalizeBasePath(
      runtime.appBase ?? DEFAULT_APP_CONFIG.appBase
    ),
  }
}

export const appConfig: AppConfig = loadConfig()
```

优先级：`window.__APP_CONFIG__`（运行时注入） > `import.meta.env`（编译时） > 默认值。

### 3.3 Vue Router — history 模式 + 动态 base

**文件**：`src/router/index.ts`

```typescript
import { createRouter, createWebHistory } from 'vue-router'
import { appConfig } from '@/config'

const router = createRouter({
  history: createWebHistory(appConfig.appBase),  // 动态 base
  routes: [
    // ...
    {
      path: '/:pathMatch(.*)*',  // 兜底 404
      name: 'NotFound',
      component: () => import('@/views/404.vue')
    }
  ]
})
```

- `createWebHistory(base)` 的 `base` 必须与 HTML 中的 `<base href>` 标签值一致，否则 Vue Router 无法正确解析路由。
- `/:pathMatch(.*)*` 作为兜底路由，捕获所有未匹配的路径并显示 404 页面。

### 3.4 Axios — 动态 apiBase

**文件**：`src/utils/request.ts`（示例）

```typescript
import { appConfig } from '@/config'

const request = axios.create({
  baseURL: appConfig.apiBase,  // 使用运行时注入的 apiBase
})
```

---

## 4. Spring Boot 实现

### 4.1 application.yml — 关闭默认资源映射

```yaml
server:
  port: 8080
  servlet:
    context-path: ${APP_CONTEXT_PATH:}   # 支持环境变量动态设置

spring:
  web:
    mvc:
      throw-exception-if-no-handler-found: true
    resources:
      add-mappings: false   # 关闭 Spring Boot 默认的 /** → classpath:/static/ 映射
```

- `add-mappings: false`：禁用 Spring Boot 内置的静态资源映射，所有资源服务由自定义 `WebMvcConfig` 接管。
- `context-path`：通过环境变量 `APP_CONTEXT_PATH` 动态设置，实现多级目录部署。

### 4.2 WebMvcConfig — 静态资源服务 + SPA 回退

**文件**：`WebMvcConfig.java`

```java
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    private static final String staticResourcesPath =
        Path.of(System.getProperty("user.dir"), "static").toString();

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/static/**")
                .addResourceLocations("file:" + staticResourcesPath + File.separator)
                .setCachePeriod(600)    // 10 分钟缓存
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location)
                            throws IOException {
                        var requested = location.createRelative(resourcePath);
                        // 文件存在 → 直接返回
                        if (requested.isFile() && requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        // 文件不存在 → SPA 回退到 index.html
                        var index = location.createRelative("index.html");
                        return index.exists() && index.isReadable() ? index : null;
                    }
                });
    }
}
```

**关键逻辑**：
1. URL 路径 `/static/**` 映射到文件系统 `{user.dir}/static/` 目录
2. 请求的文件存在 → 直接返回（JS、CSS、图片等）
3. 请求的文件不存在 → 返回 `index.html`，由 Vue Router 接管客户端路由

这就是 SPA history 模式下刷新页面不 404 的核心机制。

> **注意**：`static` 目录必须放在 JAR 启动时的 `user.dir` 同级目录下。

### 4.3 AppConfigInjectFilter — 运行时配置注入

**文件**：`AppConfigInjectFilter.java`

```java
@Component
public class AppConfigInjectFilter extends OncePerRequestFilter {

    @Value("${server.servlet.context-path:}")
    private String contextPath;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getServletPath().startsWith("/static/");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        var wrapper = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, wrapper);

        if (isHtmlResponse(wrapper)) {
            var configJson = buildConfigJson();
            var script = "<script>window.__APP_CONFIG__=" + configJson + "</script>";
            var baseTag = buildBaseTag();

            var html = new String(wrapper.getContentAsByteArray(), StandardCharsets.UTF_8)
                    .replace("<head>", "<head>" + baseTag)
                    .replace("</head>", script + "</head>");

            response.getOutputStream().write(html.getBytes(StandardCharsets.UTF_8));
        } else {
            wrapper.copyBodyToResponse();
        }
    }

    private String buildBaseTag() {
        var prefix = getPrefix();
        return "<base href=\"" + (prefix.isEmpty() ? "/static/" : prefix + "/static/") + "\">";
    }

    private String buildConfigJson() {
        var prefix = getPrefix();
        return String.format(
                "{\"pathBase\":\"%s\",\"apiBase\":\"%s\",\"appBase\":\"%s\"}",
                prefix.isEmpty() ? "/" : prefix + "/",
                prefix + "/api",
                prefix + "/static/");
    }

    private String getPrefix() {
        return (contextPath == null || contextPath.isEmpty() || contextPath.equals("/"))
                ? "" : contextPath;
    }
}
```

**注入效果对照表**：

| context-path | `<base href>` | `pathBase` | `apiBase` | `appBase` |
|-------------|---------------|------------|-----------|-----------|
| 空（根路径） | `/static/` | `/` | `/api` | `/static/` |
| `/app` | `/app/static/` | `/app/` | `/app/api` | `/app/static/` |
| `/app/v1` | `/app/v1/static/` | `/app/v1/` | `/app/v1/api` | `/app/v1/static/` |

### 4.4 ApiPathRewriteFilter — API 路径重写

**文件**：`ApiPathRewriteFilter.java`

```java
@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class ApiPathRewriteFilter extends OncePerRequestFilter {

    private static final String API_PREFIX = "/api";
    private static final Set<String> EXCLUDED_PATHS = Set.of("/api/files/", "/api/static/");

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        var requestPath = request.getServletPath();

        if (requestPath.equals(API_PREFIX) || requestPath.startsWith(API_PREFIX + "/")) {
            if (EXCLUDED_PATHS.stream().anyMatch(requestPath::startsWith)) {
                chain.doFilter(request, response);
                return;
            }

            final var rewrittenPath = requestPath.length() == API_PREFIX.length()
                    ? "/" : requestPath.substring(API_PREFIX.length());

            var wrapped = new HttpServletRequestWrapper(request) {
                @Override
                public String getRequestURI() {
                    return request.getContextPath() + rewrittenPath;
                }
                @Override
                public String getServletPath() {
                    return rewrittenPath;
                }
            };

            chain.doFilter(wrapped, response);
            return;
        }
        chain.doFilter(request, response);
    }
}
```

**作用**：前端请求 `/api/user` → Filter 剥离 `/api` → Spring 收到 `/user` → 匹配 `@RequestMapping("/user")` 的 Controller。

这样 Controller 不需要关心 `/api` 前缀，对外统一暴露 `/api/xxx` 路径。

### 4.5 Security 配置 — 静态资源白名单

在 Spring Security 配置中将 `/static/**` 加入白名单，确保浏览器加载静态资源无需认证：

```java
@Bean
public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    // ... 
    .authorizeHttpRequests(auth -> {
        auth.requestMatchers("/static/**").permitAll();
        auth.anyRequest().authenticated();
    })
    // ...
}
```

同时在 JWT 白名单中也添加：

```yaml
jwt:
  whitelist:
    - /static/**
```

---

## 5. 构建与部署

### 5.1 构建脚本

仓库根目录提供三套脚本（`.bat` / `.sh` 同名），均由四步组成：前端构建 → 后端构建/发布 → 复制静态资源 → 整理部署目录。

| 脚本 | 产物 | 说明 |
|------|------|------|
| `build-java-vue.bat\|.sh` | `deploy_out_java/` | jar + `wwwroot/static/` |
| `build-dotnet-vue.bat\|.sh` | `deploy_out_dotnet/WebApi/` | 自包含 exe + `wwwroot/static/`（保留 `wwwroot/files` 上传目录） |
| `build-all.bat\|.sh` | `deploy_out_all/{java,dotnet}` | 前端只构建一次，再分别调用上面两个脚本 `--no-vue` |

通用参数：

```bash
--no-vue     # 跳过前端构建，复用已有 vue-app/dist
--rid <rid>  # 仅 .NET 脚本：指定运行时，默认 win-x64（linux-x64 / osx-arm64 ...）
```

三个阶段可单独执行：

```bash
# 只打包 Java
build-java-vue.bat

# 只打包 .NET
build-dotnet-vue.bat

# 两套一起（前端只构建一次）
build-all.bat
```

### 5.2 部署目录结构

```
deploy_out_java/                    # Java
├── thinkkit-1.0.0.jar
└── wwwroot/
    └── static/                     # 前端构建产物 (vue-app/dist/)
        ├── index.html
        ├── favicon.png
        └── assets/

deploy_out_dotnet/WebApi/           # .NET（win-x64 自包含）
├── WebApi.exe
├── appsettings.json
└── wwwroot/
    ├── static/                     # 前端构建产物 (vue-app/dist/)
    └── files/                      # 上传文件（重建时自动备份/恢复）

deploy_out_all/                     # build-all 汇总镜像
├── java/                           # 同 deploy_out_java/
└── dotnet/WebApi/                  # 同 deploy_out_dotnet/WebApi/
```

> 两套产物的静态目录已统一为 `wwwroot/static`。Java 端按 `${user.dir}/wwwroot/static` 解析，**必须在产物根目录启动**（`cd deploy_out_java` 后 `java -jar ...`）。

### 5.3 启动部署

```bash
# 根路径部署（访问 http://localhost:8080/static/）
java -jar thinkkit-1.0.0.jar --spring.profiles.active=prod

# 一级路径部署（访问 http://localhost:8080/app/static/）
java -jar thinkkit-1.0.0.jar --server.servlet.context-path=/app

# 多级路径部署（访问 http://localhost:8080/app/v1/static/）
java -jar thinkkit-1.0.0.jar --server.servlet.context-path=/app/v1

# 环境变量方式
export APP_CONTEXT_PATH=/app/v1
java -jar thinkkit-1.0.0.jar
```

---

## 6. 完整请求流程

### 6.1 首次访问

```
浏览器请求: GET http://localhost:8080/app/static/

1. Spring 接收请求，路径 = /static/
2. WebMvcConfig 映射 /static/** → file:<cwd>/static/
3. PathResourceResolver 找到 index.html，返回文件
4. AppConfigInjectFilter 拦截 HTML 响应：
   - 注入 <base href="/app/static/">
   - 注入 <script>window.__APP_CONFIG__={pathBase:"/app/",apiBase:"/app/api",appBase:"/app/static/"}</script>
5. 浏览器接收 HTML，加载相对路径的 JS/CSS（基于 <base href>）
6. Vue 启动，读取 window.__APP_CONFIG__
7. Vue Router 以 createWebHistory("/app/static/") 初始化
```

### 6.2 SPA 页面刷新

```
浏览器刷新: GET http://localhost:8080/app/static/system/department

1. PathResourceResolver 查找 system/department → 文件不存在
2. 触发 SPA 回退 → 返回 index.html
3. AppConfigInjectFilter 注入配置（同上）
4. 浏览器加载 index.html，Vue Router 解析 URL 路径 /system/department
5. 匹配对应路由组件，正常渲染页面
```

### 6.3 API 请求

```
浏览器请求: GET http://localhost:8080/app/api/user

1. ApiPathRewriteFilter (#Order(HIGHEST_PRECEDENCE) 最先执行)
2. 识别 /api 前缀 → 剥离为 /user
3. request.getServletPath() 变为 /user
4. Spring 匹配 UserController (@RequestMapping("/user"))
5. Security Filter 校验 JWT Token
```

---

## 7. 常见问题排查

### 7.1 刷新页面出现 404

**原因**：SPA 回退未生效。

**排查**：
1. 确认 `add-mappings: false` 已设置（避免 Spring Boot 默认映射干扰自定义配置）
2. 确认 `PathResourceResolver.getResource()` 中回退逻辑正确执行
3. 确认 `index.html` 存在于 `static/` 目录中

### 7.2 页面空白，控制台报 JS/CSS 404

**原因**：`<base href>` 与实际 URL 路径不匹配。

**排查**：
1. 查看浏览器开发者工具 Network 面板，确认 JS/CSS 请求的完整 URL
2. 查看 HTML 源码中 `<base href>` 的值是否正确
3. 确认 Vite 构建时使用了 `base: './'`
4. 确认 `AppConfigInjectFilter.buildBaseTag()` 输出的路径与 context-path 一致

### 7.3 API 请求 404

**原因**：`ApiPathRewriteFilter` 剥离前缀后，路径与 Controller 不匹配。

**排查**：
1. 确认 `ApiPathRewriteFilter` 的 `@Order(Highest_PRECEDENCE)` 确保它最先执行
2. 确认前端 `apiBase` 配置与后端 Controller 的 `@RequestMapping` 路径对应
3. 检查是否有路径被 `EXCLUDED_PATHS` 意外排除

### 7.4 静态资源 401/403

**原因**：Security 配置未放行 `/static/**`。

**排查**：
1. 确认 SecurityConfig 中 `requestMatchers("/static/**").permitAll()`
2. 确认 JWT 白名单中包含 `/static/**`

---

## 8. 迁移检查清单 (Spring Boot)

将现有 Vue3 + Spring Boot 项目迁移到此方案时，请逐项确认：

### 前端

- [ ] `vite.config.ts`：生产构建 `base: './'`
- [ ] 创建 `src/config/types.ts`：定义 `AppConfig` 接口
- [ ] 创建 `src/config/defaults.ts`：默认配置值
- [ ] 创建 `src/config/index.ts`：运行时配置加载逻辑
- [ ] `src/router/index.ts`：`createWebHistory(appConfig.appBase)`
- [ ] `src/utils/request.ts`：Axios `baseURL` 使用 `appConfig.apiBase`
- [ ] `index.html` 中移除硬编码的 `<base href>`（由后端 Filter 动态注入）

### 后端

- [ ] `application.yml`：设置 `add-mappings: false`
- [ ] 创建 `WebMvcConfig.java`：实现 SPA 回退的 `PathResourceResolver`
- [ ] 创建 `AppConfigInjectFilter.java`：注入 `<base href>` 和 `window.__APP_CONFIG__`
- [ ] 创建 `ApiPathRewriteFilter.java`：剥离 `/api` 前缀（可选，推荐）
- [ ] `SecurityConfig.java`：放行 `/static/**` 路径
- [ ] JWT 白名单：添加 `/static/**`

### 构建部署

- [ ] 构建脚本：前端构建 → 后端构建 → 复制 `dist/*` 到 `static/`
- [ ] 部署目录：JAR 与 `static/` 目录同级

---

## 9. ASP.NET Core 实现

本章为 ASP.NET Core 等价实现，前端部分（第3章）完全复用，仅替换后端组件。

### 9.1 静态文件服务 + SPA 回退

> 对应 Spring Boot：4.1 application.yml + 4.2 WebMvcConfig

ASP.NET Core 内置了静态文件中间件和 SPA 回退方法，无需自定义 `PathResourceResolver`。

**Program.cs**：

```csharp
var app = builder.Build();

// 静态文件服务：将 /static 路径映射到物理 static/ 目录
app.UseStaticFiles(new StaticFileOptions
{
    RequestPath = "/static",
    FileProvider = new PhysicalFileProvider(
        Path.Combine(Directory.GetCurrentDirectory(), "static")),
    OnPrepareResponse = ctx =>
    {
        ctx.Context.Response.Headers.CacheControl = "public,max-age=600"; // 10分钟
    }
});

// SPA 回退：/static/** 下不存在的路径 → 返回 index.html
app.MapFallbackToFile("/static/{**path}", "static/index.html");
```

**关键逻辑**：
1. `UseStaticFiles` 将 `/static` URL 路径映射到文件系统 `static/` 目录
2. `MapFallbackToFile` 处理 SPA history 模式回退——任何 `/static/xxx/yyy` 请求在找不到对应文件时返回 `index.html`
3. `{**path}` 是 ASP.NET Core 的 catch-all 路由参数，匹配任意层级

### 9.2 AppConfigInjectMiddleware — 运行时配置注入

> 对应 Spring Boot：4.3 AppConfigInjectFilter

在返回 HTML 前注入 `<base href>` 和 `window.__APP_CONFIG__`，确保前端运行时参数与部署路径一致。

**文件**：`UserInterfaces/Middleware/AppConfigInjectMiddleware.cs`

```csharp
public class AppConfigInjectMiddleware
{
    private readonly RequestDelegate _next;

    public AppConfigInjectMiddleware(RequestDelegate next) => _next = next;

    public async Task InvokeAsync(HttpContext context)
    {
        if (!context.Request.Path.StartsWithSegments("/static"))
        {
            await _next(context);
            return;
        }

        var originalStream = context.Response.Body;
        using var ms = new MemoryStream();
        context.Response.Body = ms;

        await _next(context);

        if (context.Response.ContentType?.Contains("text/html") == true)
        {
            ms.Position = 0;
            var html = await new StreamReader(ms).ReadToEndAsync();

            var pathBase = context.Request.PathBase.Value ?? "";
            var prefix = string.IsNullOrEmpty(pathBase) || pathBase == "/" ? "" : pathBase;

            var baseTag = $"<base href=\"{prefix}/static/\">";
            var config = $$"""{"pathBase":"{{(prefix == "" ? "/" : prefix + "/")}}","apiBase":"{{prefix}}/api","appBase":"{{prefix}}/static/"}""";
            var script = $"<script>window.__APP_CONFIG__={config}</script>";

            html = html.Replace("<head>", $"<head>{baseTag}").Replace("</head>", $"{script}</head>");

            context.Response.Body = originalStream;
            await context.Response.WriteAsync(html);
        }
        else
        {
            ms.Position = 0;
            await ms.CopyToAsync(originalStream);
            context.Response.Body = originalStream;
        }
    }
}
```

**注入效果对照表**：

| pathBase（context-path 等价） | `<base href>` | `pathBase` | `apiBase` | `appBase` |
|-------------|---------------|------------|-----------|-----------|
| 空（根路径） | `/static/` | `/` | `/api` | `/static/` |
| `/app` | `/app/static/` | `/app/` | `/app/api` | `/app/static/` |
| `/app/v1` | `/app/v1/static/` | `/app/v1/` | `/app/v1/api` | `/app/v1/static/` |

### 9.3 ApiPathRewriteMiddleware — API 路径重写

> 对应 Spring Boot：4.4 ApiPathRewriteFilter

剥离 `/api` 前缀，让 Controller 仅感知 `/user`、`/auth` 等路径。

**文件**：`UserInterfaces/Middleware/ApiPathRewriteMiddleware.cs`

```csharp
public class ApiPathRewriteMiddleware
{
    private readonly RequestDelegate _next;
    private static readonly string[] ExcludedPaths = ["/api/files/", "/api/static/"];

    public ApiPathRewriteMiddleware(RequestDelegate next) => _next = next;

    public async Task InvokeAsync(HttpContext context)
    {
        var path = context.Request.Path.Value ?? "";

        if (path == "/api" || path.StartsWith("/api/"))
        {
            if (ExcludedPaths.Any(path.StartsWith))
            {
                await _next(context);
                return;
            }

            var rewrittenPath = path == "/api" ? "/" : path[4..]; // 去掉 "/api"
            context.Request.Path = rewrittenPath;
        }

        await _next(context);
    }
}
```

### 9.4 多级目录支持

> 对应 Spring Boot：`server.servlet.context-path`

ASP.NET Core 使用 `UsePathBase` 实现等价效果：

```csharp
var app = builder.Build();

// 多级路径部署，通过环境变量 ASPNETCORE_PATHBASE 控制
var pathBase = Environment.GetEnvironmentVariable("ASPNETCORE_PATHBASE");
if (!string.IsNullOrEmpty(pathBase))
{
    app.UsePathBase(pathBase);   // 将 /app/v1 作为路径前缀
}

// 然后依次注册中间件...
```

**部署对照**：

```bash
# Spring Boot
java -jar app.jar --server.servlet.context-path=/app/v1

# ASP.NET Core
export ASPNETCORE_PATHBASE=/app/v1
dotnet WebApi.dll

# 访问地址均为 http://localhost:8080/app/v1/static/
```

### 9.5 中间件管道顺序

顺序至关重要，错误排序会导致路由异常或认证绕过：

```
ApiPathRewriteMiddleware   → 剥离 /api 前缀（最先执行）
AppConfigInjectMiddleware  → 注入 <base> + __APP_CONFIG__（仅 /static/**）
UsePathBase()              → 设置路径前缀（多级部署）
UseStaticFiles()           → 静态文件服务
MapFallbackToFile()        → SPA 回退
UseAuthentication()        → JWT 验签
UseAuthorization()         → [AllowAnonymous] 白名单 + [Authorize] 鉴权
ExceptionHandlingMiddleware → 统一异常转 JSON（最后）
```

### 9.6 Security — 静态资源白名单

在 Controller 或端点使用 `[AllowAnonymous]` 标记白名单，同时配置 JWT 白名单列表：

```csharp
// Program.cs — JWT 白名单配置
var whitelist = new[]
{
    "/auth/**", "/public/**", "/error", "/openapi/**",
    "/files/**", "/static/**",
    "/workwechat/auth-url", "/workwechat/login", "/workwechat/user-info",
    "/dingtalk/auth-url", "/dingtalk/login", "/dingtalk/user-info",
    "/feishu/auth-url", "/feishu/login", "/feishu/user-info",
    "/wechat/miniprogram/login", "/wechat/miniprogram/user-info", "/wechat/miniprogram/bind"
};
```

### 9.7 ASP.NET Core 迁移检查清单

将现有 Vue3 + ASP.NET Core 项目迁移到此方案时，请逐项确认：

#### 前端（与 Spring Boot 版完全一致）

- [ ] `vite.config.ts`：生产构建 `base: './'`
- [ ] 创建 `src/config/types.ts`、`src/config/defaults.ts`、`src/config/index.ts`
- [ ] `src/router/index.ts`：`createWebHistory(appConfig.appBase)`
- [ ] `src/utils/request.ts`：Axios `baseURL` 使用 `appConfig.apiBase`
- [ ] `index.html` 中移除硬编码的 `<base href>`

#### ASP.NET Core 后端

- [ ] `UseStaticFiles`：映射 `/static` → `static/` 物理目录
- [ ] `MapFallbackToFile`：SPA 回退到 `static/index.html`
- [ ] `AppConfigInjectMiddleware`：HTML 注入 `<base>` + `window.__APP_CONFIG__`
- [ ] `ApiPathRewriteMiddleware`：剥离 `/api` 前缀（可选，推荐）
- [ ] `UsePathBase`：支持多级目录部署
- [ ] 中间件管道顺序正确
- [ ] `[AllowAnonymous]` / JWT 白名单包含 `/static/**`

#### ASP.NET Core vs Spring Boot 对照速查

| 功能 | Spring Boot | ASP.NET Core |
|------|-------------|--------------|
| 静态文件 | `ResourceHandlerRegistry + addResourceHandler` | `UseStaticFiles()` |
| SPA 回退 | `PathResourceResolver` 自定义回退 | `MapFallbackToFile()` |
| 配置注入 | `OncePerRequestFilter` (AppConfigInjectFilter) | `Middleware` (AppConfigInjectMiddleware) |
| API 路径重写 | `OncePerRequestFilter` (ApiPathRewriteFilter) | `Middleware` (ApiPathRewriteMiddleware) |
| 多级部署 | `server.servlet.context-path` | `UsePathBase()` + `ASPNETCORE_PATHBASE` |
| 静态资源缓存 | `setCachePeriod(600)` | `OnPrepareResponse` → `CacheControl` |
| 白名单 | SecurityConfig `requestMatchers` | `[AllowAnonymous]` + JWT 白名单列表 |
