# 表单弹窗样式规范

所有管理页面的弹窗统一采用以下布局规范，确保用户体验一致。

---

## 弹窗配置

### 新增/编辑弹窗

```vue
<el-dialog
  v-model="dialogVisible"
  :title="dialogTitle"
  width="70%"
  destroy-on-close
  :close-on-click-modal="false"
  center
  align-center
>
  <!-- 双层滚动容器：外层裁剪溢出，内层提供滚动 -->
  <div class="dialog-scroll-outer">
    <div class="dialog-scroll-inner">
      <el-form ...>
        <!-- 表单项 -->
      </el-form>
    </div>
  </div>

  <template #footer>
    <el-button @click="dialogVisible = false">取消</el-button>
    <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
      确定
    </el-button>
  </template>
</el-dialog>
```

### 详情弹窗

```vue
<el-dialog
  v-model="detailVisible"
  title="详情"
  width="70%"
  destroy-on-close
  center
  align-center
>
  <div class="dialog-scroll-outer">
    <div class="dialog-scroll-inner">
      <el-descriptions :column="2" border>
        <!-- 详情项 -->
      </el-descriptions>
    </div>
  </div>
  <template #footer>
    <el-button @click="detailVisible = false">关闭</el-button>
  </template>
</el-dialog>
```

**关键属性说明：**

| 属性 | 值 | 说明 |
|------|-----|------|
| width | 70% | 弹窗宽度 |
| center | true | 标题居中 |
| align-center | true | 弹窗垂直居中 |
| destroy-on-close | true | 关闭时销毁 |
| close-on-click-modal | false | 点击遮罩不关闭（仅新增/编辑弹窗） |

---

## 样式代码（Scoped 样式即可，无需全局样式块）

```scss
// 双层滚动容器：外层裁剪溢出，内层滚动条通过负 margin 推到裁剪区外
.dialog-scroll-outer {
  max-height: 70vh;
  overflow: hidden;
}

.dialog-scroll-inner {
  max-height: 70vh;
  overflow-y: auto;
  margin-right: -17px;   // 将滚动条推到外层裁剪区外
  padding-right: 17px;   // 补偿宽度，内容不被裁切
}
```

---

## 布局效果

```
┌─────────────────────────────────────────────────────────┐
│                    编辑           [×]                    │  ← Header（固定）
├─────────────────────────────────────────────────────────┤
│ ┌─────────────────────────────────────────────────────┐ │
│ │                                                     │ │
│ │  表单内容区域（可滚动）                              │ │
│ │                                                     │ │
│ │  - 字段1                                            │ │
│ │  - 字段2                                            │ │
│ │  - ...                                              │ │
│ │                                                     │ │
│ │  ↕ 滚动条（内容超出时显示，位于裁剪区外不可见）       │ │
│ │                                                     │ │
│ └─────────────────────────────────────────────────────┘ │
├─────────────────────────────────────────────────────────┤
│                      [取消]  [确定]                      │  ← Footer（固定）
└─────────────────────────────────────────────────────────┘
```

---

## 关键特性

| 特性 | 说明 |
|------|------|
| 弹窗居中 | `align-center` 实现水平和垂直居中 |
| 自适应高度 | `max-height: 70vh`，基于视口高度响应式 |
| 内部滚动 | `overflow-y: auto`，内容多时自动出现滚动条 |
| 无水平滚动条 | 滚动条通过负 margin 推到外层裁剪区外 |
| 内容不被裁切 | `padding-right: 17px` 补偿滚动条宽度 |
| 按钮固定 | footer 始终在弹窗底部可见 |
| 无需全局样式 | 仅 scoped 样式即可，不依赖全局样式块 |

---

## 高度调整

如需调整弹窗高度，修改 `max-height` 值：

```scss
.dialog-scroll-outer,
.dialog-scroll-inner {
  max-height: 75vh;  // 改为 75vh、80vh 等
}
```
