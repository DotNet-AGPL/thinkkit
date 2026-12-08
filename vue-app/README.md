# ThinkKit Frontend

基于 Vue 3 + TypeScript + Vite + Element Plus 的企业级前端应用。

## 技术栈

| 技术 | 版本 |
|------|------|
| Vue | 3.5.x |
| TypeScript | 5.9.x |
| Vite | 7.3.x |
| Vue Router | 4.6.x |
| Pinia | 3.0.x |
| Element Plus | 2.13.x |

## 本地开发

```bash
npm install
npm run dev      # http://localhost:5173
```

## 构建

```bash
npm run build    # 产出至 dist/
```

构建产物使用**相对路径** (`base: './'`)，一次构建可部署到任意路径深度。部署时需由服务端注入 `<base href="...">` 标签，确保嵌套路由刷新后资源路径正确解析。

## 部署

### 运行时配置注入

应用通过 `window.__APP_CONFIG__` 接收运行时配置，优先级为：

```
window.__APP_CONFIG__  >  import.meta.env.DEV 切换  >  VITE_API_BASE_URL 环境变量  >  内置默认值
```

| 字段 | 类型 | 生产默认值 | 开发默认值 | 说明 |
|------|------|-----------|-----------|------|
| `pathBase` | `string` | `'/'` | `'/'` | web 根路径（context-path），必须以 `/` 结尾 |
| `apiBase` | `string` | `'/api'` | `'/api'` | API 请求前缀（pathBase + "/api"） |
| `appBase` | `string` | `'/static/'` | `'/'` | 前端部署路径（pathBase + "/static/"），必须以 `/` 结尾 |
### 方式一：后端直接托管（当前项目默认方式）

本项目通过 Spring Boot 的 `WebMvcConfig.java` 从 `${user.dir}/wwwroot/static` 托管前端文件（与 .NET 端一致）。
生产构建后 `appBase` 自动设为 `/static/`，后端通过 `AppConfigInjectFilter` 在响应中注入 `<base>` 标签和 `window.__APP_CONFIG__` 配置；`/static` 与 `/static/` 直接返回注入后的入口页。

```bash
# 项目根目录
build-java-vue.bat          # 构建前端 + 后端 + 复制 dist → deploy_out_java/wwwroot/static/
build-java-vue.bat --no-vue # 复用已有 vue-app/dist，只重打包后端
```

部署目录结构：
```
deploy_out_java/
├── thinkkit-1.0.0.jar
└── wwwroot/
    └── static/       # 前端构建产物（vue-app/dist/*）
        ├── index.html
        ├── favicon.png
        └── assets/
```

访问：`http://<server>:8080/static/`

### 方式二：Nginx 部署（含多级目录）

```nginx
# 一级目录部署
server {
    listen 80;

    location /static/ {
        alias /var/www/thinkkit/vue-app/dist/;
        index index.html;
        try_files $uri $uri/ /static/index.html;
        sub_filter '<head>' '<head><base href="/static/">';
        sub_filter '</head>' '<script>window.__APP_CONFIG__={pathBase:"/",apiBase:"/api",appBase:"/static/"}</script></head>';
        sub_filter_once on;
    }
}
```

```nginx
# 多级目录部署（同一份 dist 无需重新构建）
server {
    listen 80;

    # v1
    location /app/v1/static/ {
        alias /var/www/thinkkit/vue-app/dist/;
        index index.html;
        try_files $uri $uri/ /app/v1/static/index.html;
        sub_filter '<head>' '<head><base href="/app/v1/static/">';
        sub_filter '</head>' '<script>window.__APP_CONFIG__={pathBase:"/app/v1/",apiBase:"/app/v1/api",appBase:"/app/v1/static/"}</script></head>';
        sub_filter_once on;
    }

    # v2
    location /app/v2/static/ {
        alias /var/www/thinkkit/vue-app/dist/;
        index index.html;
        try_files $uri $uri/ /app/v2/static/index.html;
        sub_filter '<head>' '<head><base href="/app/v2/static/">';
        sub_filter '</head>' '<script>window.__APP_CONFIG__={pathBase:"/app/v2/",apiBase:"/app/v2/api",appBase:"/app/v2/static/"}</script></head>';
        sub_filter_once on;
    }
}
```

> **注意**：Nginx 需启用 `ngx_http_sub_module` 模块才能使用 `sub_filter`。必须注入 `<base>` 标签，否则嵌套路由（如 `/static/platform-order/OrderPaymentManage`）刷新时资源路径解析错误导致白屏。如未启用该模块，可在 `index.html` 中手动写入 `<base>` 和 `<script>` 标签或由后端模板引擎注入。

### 不注入配置时的降级行为

如果既未注入 `window.__APP_CONFIG__`，也未使用后端托管：

- **开发模式** (`npm run dev`)：`pathBase` 为 `/`，`appBase` 为 `/`
- **生产构建** (`npm run build`)：`pathBase` 为 `/`，`appBase` 为 `/static/`
- `apiBase`：`.env` 中的 `VITE_API_BASE_URL` 或 `/api`

## 项目结构

```
vue-app/
├── public/
├── src/
│   ├── api/            # API 接口封装
│   ├── assets/         # 静态资源
│   ├── components/     # 通用组件
│   ├── composables/    # 组合式函数
│   ├── config/         # 运行时配置加载
│   ├── directives/     # 自定义指令
│   ├── router/         # 路由配置
│   ├── stores/         # Pinia 状态管理
│   ├── styles/         # 全局样式
│   ├── types/          # TypeScript 类型定义
│   ├── utils/          # 工具函数
│   ├── views/          # 页面视图
│   ├── App.vue
│   ├── bootstrap.ts    # 应用初始化
│   └── main.ts         # 入口
├── index.html
├── vite.config.ts
├── .env.development
└── .env.production
```
