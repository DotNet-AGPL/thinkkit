# 表单两列布局规范

## 基本结构

表单采用两列布局（el-row + el-col），支持 Flexbox 自适应。

```vue
<el-row :gutter="20">
  <el-col :span="12">
    <el-form-item label="字段1" prop="field1">
      <el-input v-model="formData.field1" placeholder="请输入字段1" clearable />
    </el-form-item>
  </el-col>
  <el-col :span="12">
    <el-form-item label="字段2" prop="field2">
      <el-input v-model="formData.field2" placeholder="请输入字段2" clearable />
    </el-form-item>
  </el-col>
</el-row>
```

---

## 布局规则

| 场景 | span 值 | 说明 | 示例 |
|------|---------|------|------|
| 普通字段 | 12 | 两列并排 | 名称、编码、排序等 |
| 长文本字段 | 24 | 占满一行 | 备注、描述等 |
| 关联字段 | 12 | 与其他字段并排 | 部门、分类等 |
| 图片上传 | 12 或 24 | 根据重要性 | 封面图片可占一行 |

---

## 字段排列优先级

### 推荐排列顺序

| 行号 | 字段类型 | 说明 |
|------|----------|------|
| 第 1 行 | 名称、编码 | 核心标识字段 |
| 第 2 行 | 关联字段、排序 | 关联关系和排序 |
| 第 3 行 | 状态、配置 | 状态开关等 |
| 最后 | 备注、长文本 | 占满一行（:span="24"） |

### 示例

```vue
<!-- 第 1 行：核心字段 -->
<el-row :gutter="20">
  <el-col :span="12">
    <el-form-item label="名称" prop="name">
      <el-input v-model="formData.name" placeholder="请输入名称" clearable />
    </el-form-item>
  </el-col>
  <el-col :span="12">
    <el-form-item label="编码" prop="code">
      <el-input v-model="formData.code" placeholder="请输入编码" clearable />
    </el-form-item>
  </el-col>
</el-row>

<!-- 第 2 行：关联字段 -->
<el-row :gutter="20">
  <el-col :span="12">
    <el-form-item label="所属部门" prop="deptCode">
      <el-select v-model="formData.deptCode" placeholder="请选择部门" clearable style="width: 100%">
        <el-option label="技术部" :value="'DEPT001'" />
        <el-option label="市场部" :value="'DEPT002'" />
      </el-select>
    </el-form-item>
  </el-col>
  <el-col :span="12">
    <el-form-item label="排序" prop="sort">
      <el-input-number v-model="formData.sort" :min="0" style="width: 100%" />
    </el-form-item>
  </el-col>
</el-row>

<!-- 第 3 行：状态配置 -->
<el-row :gutter="20">
  <el-col :span="12">
    <el-form-item label="状态" prop="status">
      <el-switch
        v-model="formData.status"
        :active-value="1"
        :inactive-value="0"
        active-text="启用"
        inactive-text="禁用"
      />
    </el-form-item>
  </el-col>
</el-row>

<!-- 最后：长文本字段 -->
<el-form-item label="备注" prop="remark">
  <el-input
    v-model="formData.remark"
    type="textarea"
    :rows="3"
    placeholder="请输入备注"
  />
</el-form-item>
```

---

## 注意事项

1. **间距统一**：使用 `:gutter="20"` 保持列间距一致
2. **表单项对齐**：所有表单项使用相同的 label-width（推荐 100px）
3. **下拉框宽度**：select 组件需设置 `style="width: 100%"` 占满列宽
4. **数字输入框**：input-number 组件也需设置 `style="width: 100%"`
5. **长文本字段**：不使用 el-row 包裹，直接放在表单最后
