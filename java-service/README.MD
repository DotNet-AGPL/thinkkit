# ThinkKit Backend Service

Spring Boot 3 + Java 21 + MyBatis-Plus 企业级后端服务。

## 技术栈

| 技术 | 版本 |
|------|------|
| Java | 21 |
| Spring Boot | 3.5.x |
| MyBatis-Plus | 3.5.x |
| SQLite | 3.x（sqlite-jdbc 3.54.1.0） |

## 本地开发

> 环境要求：**JDK 21+**、Maven 3.9+。pom 里的 `maven-enforcer-plugin` 与仓库根构建脚本都会校验，
> 版本不符会直接给出可读错误（而不是 `invalid target release: 21`）。

```bash
mvn spring-boot:run     # http://localhost:8080
```

## 构建

```bash
mvn package -Dmaven.test.skip=true    # 产出 java-service/target/thinkkit-1.0.0.jar
```

完整构建（含前端）：
```bash
# 项目根目录
build-java-vue.bat       # 前端 + 后端 + 复制静态资源 → deploy_out_java/wwwroot/static
build-java-vue.bat --no-vue   # 复用已有 vue-app/dist
```

## 部署

> 运行环境：**JDK/JRE 21+**（jar 内为 class 65，低版本启动会抛 `UnsupportedClassVersionError`）

### 常规部署

```bash
# APP_SQLITE_PATH / JWT_SECRET 是环境变量，需放在 java 命令之前（写成 -D... 放在 -jar 之后不会生效）
APP_SQLITE_PATH=/app/data/thinkkit.db JWT_SECRET=<secret> \
    java -jar thinkkit-1.0.0.jar --spring.profiles.active=prod
```

访问：`http://<server>:8080/static/`

### 任意层级目录部署

通过 `server.servlet.context-path` 支持一/二/三级甚至更深层级的目录部署，**同一份 JAR + 同一份前端 dist，无需重新构建**。

```bash
# 一级（默认）
java -jar thinkkit-1.0.0.jar
# 访问: http://<server>:8080/static/

# 二级
java -jar thinkkit-1.0.0.jar --server.servlet.context-path=/app
# 访问: http://<server>:8080/app/static/

# 三级
java -jar thinkkit-1.0.0.jar --server.servlet.context-path=/app/v1
# 访问: http://<server>:8080/app/v1/static/

# 任意深度
java -jar thinkkit-1.0.0.jar --server.servlet.context-path=/a/b/c/d
# 访问: http://<server>:8080/a/b/c/d/static/
```

环境变量方式：

```bash
# Windows PowerShell
$env:APP_CONTEXT_PATH="/app/v1"
java -jar thinkkit-1.0.0.jar

# Linux / macOS
export APP_CONTEXT_PATH=/app/v1
java -jar thinkkit-1.0.0.jar
```

### 工作原理

```
启动参数 --server.servlet.context-path=/app/v1
  │
  ├─ Spring 自动为所有 URL 添加 /app/v1 前缀
  │    ├─ API:    /app/v1/user/me
  │    ├─ 前端:    /app/v1/static/
  │    ├─ 文件:    /app/v1/files/
  │    └─ Swagger: /app/v1/swagger-ui.html
  │
  └─ AppConfigInjectFilter 读取 context-path
       └─ 注入 window.__APP_CONFIG__ 到前端 index.html
            └─ 前端自动适配 basePath / apiBase / filesBase
```

## API 文档

```
http://<server>:8080/swagger-ui.html
```

多级部署时：
```
http://<server>:8080/app/v1/swagger-ui.html
```

## 项目结构

```
java-service/
├── src/main/java/com/thinkkit/
│   ├── auth/                  # 认证模块
│   ├── bi_report/             # BI 报表
│   ├── common/                # 通用类
│   ├── config/                # 配置（含 AppConfigInjectFilter）
│   ├── permission_data/       # 数据权限
│   ├── post/                  # 岗位
│   ├── relation/              # 关联关系
│   ├── role/                  # 角色
│   ├── security/              # JWT + Spring Security
│   ├── sys_file/              # 文件管理
│   ├── third_party_login/     # 第三方登录
│   ├── user/                  # 用户
│   └── util/                  # 工具类
├── src/main/resources/
│   ├── application.yml
│   ├── application-dev.yml
│   ├── application-prod.yml
│   ├── application-test.yml
│   └── db/
└── pom.xml
```
