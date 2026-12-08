<template>
  <el-dialog
    :model-value="visible"
    :title="dialogTitle"
    :width="isMobile ? '100%' : '600px'"
    :fullscreen="isMobile"
    destroy-on-close
    class="menu-dialog"
    @update:model-value="emit('update:visible', $event)"
  >
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      :label-width="isMobile ? '100%' : '100px'"
      :label-position="isMobile ? 'top' : 'right'"
    >
      <el-form-item label="上级菜单">
        <el-tree-select
          v-model="formData.parentCode"
          :data="menuTreeOptions"
          :props="{ label: 'name', value: 'code', children: 'children' }"
          placeholder="请选择"
          clearable
          :render-after-expand="false"
          check-strictly
          style="width: 100%"
        >
          <template #default="{ data }">
            <span style="display: inline-flex; align-items: center; gap: 6px">
              <el-icon v-if="data.menuType === 'DIRECTORY'"><Folder /></el-icon>
              <el-icon v-else-if="data.menuType === 'MENU'"><Menu /></el-icon>
              <span>{{ data.name }}</span>
            </span>
          </template>
        </el-tree-select>
      </el-form-item>

      <el-form-item label="菜单类型" prop="menuType">
        <el-radio-group v-model="formData.menuType">
          <el-radio-button label="DIRECTORY">目录</el-radio-button>
          <el-radio-button label="MENU">菜单</el-radio-button>
          <el-radio-button label="BUTTON">按钮</el-radio-button>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="菜单编码" prop="code">
        <el-input 
          v-model="formData.code" 
          placeholder="请输入菜单编码，留空将自动生成"
          clearable
          :readonly="isEdit"
        />
      </el-form-item>

      <el-form-item label="菜单名称" prop="name">
        <el-input v-model="formData.name" placeholder="请输入菜单名称" clearable />
      </el-form-item>

      <el-form-item label="菜单图标">
        <IconSelector v-model="formData.icon" />
      </el-form-item>

      <el-form-item v-if="formData.menuType === 'MENU'" label="路由路径" prop="path">
        <el-input v-model="formData.path" placeholder="请输入路由路径" clearable />
      </el-form-item>

      <el-form-item label="权限标识" prop="permission">
        <el-input v-model="formData.permission" placeholder="请输入权限标识" clearable />
      </el-form-item>

      <el-form-item label="排序">
        <el-input-number v-model="formData.sort" :min="0" :max="999" controls-position="right" style="width: 100%" />
      </el-form-item>

      <el-form-item label="菜单状态">
        <el-radio-group v-model="formData.status">
          <el-radio :label="true">启用</el-radio>
          <el-radio :label="false">禁用</el-radio>
        </el-radio-group>
      </el-form-item>

      <el-form-item label="菜单描述">
        <el-input
          v-model="formData.description"
          type="textarea"
          :rows="3"
          placeholder="请输入菜单描述"
        />
      </el-form-item>
    </el-form>

    <template #footer>
      <div class="dialog-footer">
        <el-button @click="handleCancel">取消</el-button>
        <el-button type="primary" :loading="submitLoading" @click="handleSubmit">
          确定
        </el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { Folder, Menu } from '@element-plus/icons-vue'
import type { MenuManageDto } from '@/types/sysModule/menu'
import { useResponsive } from '@/composables/useResponsive'
import IconSelector from '@/components/IconSelector.vue'

const props = defineProps<{
  visible: boolean
  dialogTitle: string
  formData: MenuManageDto.Save
  formRules: FormRules
  menuTreeOptions: { code: string; name: string; children?: any[] }[]
  submitLoading: boolean
  isEdit: boolean
}>()

const emit = defineEmits<{
  'update:visible': [value: boolean]
  cancel: []
  submit: [formRef: FormInstance | undefined]
}>()

const { isMobile } = useResponsive()
const formRef = ref<FormInstance>()

const handleCancel = () => {
  emit('update:visible', false)
  emit('cancel')
}

const handleSubmit = async () => {
  emit('submit', formRef.value)
}
</script>

<style scoped lang="scss">
.menu-dialog {
  @media screen and (max-width: 768px) {
    :deep(.el-dialog) {
      display: flex;
      flex-direction: column;
      margin: 0 !important;
      height: 100vh;
    }
    
    :deep(.el-dialog__header) {
      flex-shrink: 0;
    }
    
    :deep(.el-dialog__body) {
      flex: 1;
      overflow-y: auto;
      padding: 16px;
    }
    
    :deep(.el-dialog__footer) {
      flex-shrink: 0;
      background: var(--el-color-white);
      padding: 12px 16px;
      box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
    }
  }
}

.dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 8px;

  @media screen and (max-width: 768px) {
    flex-direction: column;
    
    .el-button {
      width: 100%;
    }
  }
}
</style>