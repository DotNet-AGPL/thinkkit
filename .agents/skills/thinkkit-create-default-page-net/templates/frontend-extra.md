# 前端额外配置模板

> 包含路由注册、生成校验、关联实体选项加载等。

---

## 路由注册

文件路径：`vue-app/src/router/modules/{module}.ts`

### 路由结构规范 ⭐

**项目统一使用嵌套路由结构**（父路由 + children），支持模块扩展：

| 特性 | 说明 |
|------|------|
| 父路由 | 模块根路径，包含 meta 和 redirect |
| children | 子页面列表，每个实体一个子路由 |
| redirect | 自动跳转到第一个子页面 |
| 扩展性 | 支持后续添加更多子页面 |

### 路由模板（嵌套结构）⭐

创建模块路由文件（如已存在则追加子路由）：

```typescript
export default [
  {
    path: '{module}',  // 模块根路径（如 customer）
    name: '{Module}Layout',  // 父路由名称（如 CustomerLayout）
    redirect: '{module}/{pageName}',  // 自动跳转第一个子页面
    meta: {
      title: '{模块中文名}',  // 父级菜单标题
      icon: '{模块图标}',
      requiresAuth: true
    },
    children: [
      {
        path: '{pageName}',  // 子路由路径
        name: '{PageName}',  // 子路由名称
        component: () => import('@/views/{module}/{PageName}.vue'),
        meta: {
          title: '{中文名称}管理',  // 子级菜单标题
          icon: '{图标名}',
          requiresAuth: true
        }
      }
    ]
  }
]
```

### 多实体扩展示例

```typescript
export default [
  {
    path: 'customer',
    name: 'CustomerLayout',
    redirect: 'customer/customerManage',
    meta: { title: '客户管理', icon: 'OfficeBuilding', requiresAuth: true },
    children: [
      {
        path: 'customerManage',
        name: 'CustomerManage',
        component: () => import('@/views/customer/CustomerManage.vue'),
        meta: { title: '客户信息管理', icon: 'OfficeBuilding', requiresAuth: true }
      },
      {
        path: 'ContactManage',  // 后续追加
        name: 'ContactManage',
        component: () => import('@/views/customer/ContactManage.vue'),
        meta: { title: '联系人管理', icon: 'User', requiresAuth: true }
      }
    ]
  }
]
```

### 路由注册流程

1. **检查模块路由文件是否存在**：
   - 存在：在 children 数组追加新子路由
   - 不存在：创建新的嵌套路由文件

2. **在 `vue-app/src/router/index.ts` 中导入模块**：

```typescript
import {module}Routes from './modules/{module}'

// 在 '/' 路由的 dashboard children 中合并
children: [
  { path: 'home', ... },
  ...sysRoutes,
  ...{module}Routes,
  // ...
]
```

### 路由路径示例

| 模块 | 父路径 | 子路径 | 完整访问路径 |
|------|--------|--------|--------------|
| customer | `/customer` | `CustomerManage` | `/customer/CustomerManage` |
| product | `/product` | `ProductManage` | `/product/ProductManage` |

---

## 生成校验

仅检查路由注册（最容易被遗漏的项）：

| 检查项 | 检查内容 | 缺失时的处理 |
|--------|----------|--------------|
| 路由注册 | `vue-app/src/router/index.ts` 是否导入 `{module}Routes` | 自动追加 |

> **性能优化**：前端生成与后端生成可并行执行。

---

## 关联实体选项加载

如果关联实体已存在，需要在 `loadOptions` 中调用其 options 接口：

```typescript
import { get{EntityName}{RefEntity}Options } from '@/api/{module}/{pageName}'

const loadOptions = async () => {
  const res = await get{EntityName}{RefEntity}Options()
  {refEntity}Options.value = res
}
```

---

## 占位符说明

| 占位符 | 说明 | 示例 |
|--------|------|------|
| {module} | 模块名（小写） | customer |
| {Module} | 模块名（PascalCase） | Customer |
| {EntityName} | 实体名/聚合名（PascalCase） | Customer |
| {entityName} | 实体名（小写） | customer |
| {PageName} | 页面名（PascalCase，大 Vo/Dto/Controller/页面文件名） | CustomerManage |
| {pageName} | 页面名（小写，前端 api/types 文件名） | customerManage |
| {aggregate} | 聚合路由前缀（kebab-case） | customer |
| {page} | 页面子路由（kebab-case） | manage |
| {中文名称} | 实体中文名 | 客户信息 |
| {模块中文名} | 模块中文名 | 客户管理 |
| {refEntity} | 关联实体名（小写） | department |