<template>
  <div class="bi-report-view" :class="{ 'is-preview': previewMode }">
    <!-- 报表信息头卡（预览模式隐藏） -->
    <el-card v-if="!previewMode" class="header-card" shadow="never">
      <div class="header-content">
        <div class="header-left">
          <span class="report-title">{{ reportInfo?.reportName || '报表查看' }}</span>
          <el-tag v-if="reportInfo" size="small" type="info">
            {{ getReportTypeLabel(reportInfo.reportType) }}
          </el-tag>
        </div>
      </div>
    </el-card>

    <!-- 搜索区 + 结果区（合并工作台卡） -->
    <div class="list-page">
      <el-card class="search-card" shadow="never">
        <div class="search-form">
          <div class="search-left">
            <div class="search-form-items">
              <div
                  v-for="param in filterParams"
                  :key="param.paramKey"
                  class="search-item"
              >
                <label>
                  {{ param.paramName || param.paramKey }}
                  <em v-if="param.isRequired" class="required-mark">*</em>
                </label>

                <!-- 字符串类型 -->
                <el-input
                    v-if="param.paramType === 'STRING'"
                    v-model="paramForm[param.paramKey]"
                    :placeholder="'请输入' + (param.paramName || param.paramKey)"
                    clearable
                />

                <!-- 数字类型 -->
                <el-input-number
                    v-else-if="param.paramType === 'NUMBER'"
                    v-model="paramForm[param.paramKey]"
                    :placeholder="'请输入' + (param.paramName || param.paramKey)"
                />

                <!-- 日期类型 -->
                <el-date-picker
                    v-else-if="param.paramType === 'DATE'"
                    v-model="paramForm[param.paramKey]"
                    type="date"
                    :placeholder="'请选择' + (param.paramName || param.paramKey)"
                    value-format="YYYY-MM-DD"
                />

                <!-- 日期时间类型 -->
                <el-date-picker
                    v-else-if="param.paramType === 'DATETIME'"
                    v-model="paramForm[param.paramKey]"
                    type="datetime"
                    :placeholder="'请选择' + (param.paramName || param.paramKey)"
                    value-format="YYYY-MM-DD HH:mm:ss"
                />

                <!-- 下拉选择类型 -->
                <el-select
                    v-else-if="param.paramType === 'SELECT'"
                    v-model="paramForm[param.paramKey]"
                    :placeholder="'请选择' + (param.paramName || param.paramKey)"
                    clearable
                >
                  <el-option
                      v-for="option in getSelectOptions(param)"
                      :key="option.value"
                      :label="option.label"
                      :value="option.value"
                  />
                </el-select>

                <!-- 默认字符串输入 -->
                <el-input
                    v-else
                    v-model="paramForm[param.paramKey]"
                    :placeholder="'请输入' + (param.paramName || param.paramKey)"
                    clearable
                />
              </div>
            </div>
            <div class="search-form-actions">
              <el-button type="primary" :loading="executeLoading" @click="handleExecute">
                <el-icon>
                  <Search/>
                </el-icon>
                执行查询
              </el-button>
              <el-button v-if="hasDefaultFilters" @click="resetFilters">
                <el-icon>
                  <RefreshRight/>
                </el-icon>
                重置
              </el-button>
            </div>
          </div>
          <div class="toolbar">
            <el-button
                v-if="reportInfo?.exportEnabled"
                :loading="exportLoading"
                @click="handleExport"
            >
              <el-icon>
                <Download/>
              </el-icon>
              导出
            </el-button>
          </div>
        </div>
      </el-card>

      <el-card class="table-card" shadow="never">
        <div v-loading="executeLoading" class="result-content">
          <el-empty
              v-if="!executeResult || executeResult.data.length === 0"
              :description="filterParams.length > 0 ? '暂无数据，请设置筛选条件后查询' : '暂无数据，请点击查询按钮获取数据'"
          />

          <el-table
              v-else
              :data="executeResult.data"
              border
              stripe
              :max-height="previewMode ? undefined : 500"
          >
            <el-table-column
                v-for="col in tableColumns"
                :key="col.prop"
                :prop="col.prop"
                :label="col.label"
                min-width="120"
                show-overflow-tooltip
            />
          </el-table>

          <div v-if="executeResult && pagination.total > 0" class="result-footer">
            <span class="result-info">
              {{
                '共 ' + (executeResult.total || executeResult.data.length) + ' 条记录，耗时 ' + (executeResult.executionTime || 0) + ' ms'
              }}
            </span>
            <el-pagination
                v-model:current-page="pagination.current"
                v-model:page-size="pagination.size"
                :page-sizes="[10, 20, 50, 100]"
                :total="pagination.total"
                layout="total, sizes, prev, pager, next, jumper"
                @size-change="handlePageSizeChange"
                @current-change="handlePageChange"
            />
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Download, RefreshRight, Search } from '@element-plus/icons-vue'
import * as XLSX from 'xlsx'
import { executeBiReport, getBiReportByCode, recordBiReportExport } from '@/api/sysModule/biReport'
import { REPORT_TYPE_OPTIONS } from '@/types/sysModule/biReport'
import type { BiReportViewVo, BiReportViewConfig } from '@/types/sysModule/biReport'

const props = withDefaults(defineProps<{
  code?: string
  previewMode?: boolean
}>(), {
  code: '',
  previewMode: false
})

const route = useRoute()

// 报表信息
const reportInfo = ref<BiReportViewVo.Report | null>(null)
const filterParams = ref<BiReportViewConfig.Param[]>([])

// 查询字段配置（从报表的queryFields解析）
const queryFieldConfigs = ref<BiReportViewConfig.Field[]>([])

// 参数表单
const paramForm = reactive<Record<string, unknown>>({})

// 执行结果
const executeLoading = ref(false)
const executeResult = ref<{
  data: Record<string, unknown>[]
  columns?: Array<{
    columnName: string
    displayName: string
    dataType?: string
    displayOrder?: number
    isDisplay?: boolean
    dictType?: string
  }>
  total?: number
  executionTime?: number
} | null>(null)

// 表格列配置 - 优先使用后端返回的columns，其次使用queryFields配置
const tableColumns = computed(() => {
  // 优先使用后端返回的columns（已包含正确的别名）
  if (executeResult.value?.columns && executeResult.value.columns.length > 0) {
    return executeResult.value.columns
        .filter(col => col.isDisplay !== false)
        .sort((a, b) => (a.displayOrder || 0) - (b.displayOrder || 0))
        .map(col => ({
          prop: col.columnName,
          label: col.displayName || col.columnName,
          dataType: col.dataType,
          dictType: col.dictType
        }))
  }

  // 兜底：从报表字段配置(queryFields)生成
  return queryFieldConfigs.value
      .filter(field => field.isDisplay)
      .sort((a, b) => (a.displayOrder || 0) - (b.displayOrder || 0))
      .map(field => ({
        // prop使用alias，用于匹配后端返回的数据key
        prop: field.alias || field.columnName,
        // label优先使用columnComment（中文名称），其次alias
        label: field.columnComment || field.alias || field.columnName,
        // 原始字段名，用于调试
        columnName: field.columnName,
        // 表名
        tableName: field.tableName
      }))
})

// 分页
const pagination = reactive({
  current: 1,
  size: 20,
  total: 0
})

// 导出加载状态
const exportLoading = ref(false)

// 计算属性
const hasDefaultFilters = computed(() => {
  return filterParams.value.some(p => p.defaultValue)
})

// 获取报表类型标签
const getReportTypeLabel = (type: string) => {
  const item = REPORT_TYPE_OPTIONS.find(opt => opt.value === type)
  return item?.label || type
}

// 获取下拉选项
const getSelectOptions = (param: BiReportViewConfig.Param) => {
  if (param.selectOptions) {
    try {
      return JSON.parse(param.selectOptions)
    } catch {
      return []
    }
  }
  return []
}

// 加载报表详情
const loadReportDetail = async () => {
  const code = props.code || (route.query.code as string)
  if (!code) {
    ElMessage.error('报表编码不存在')
    return
  }

  try {
    const report = await getBiReportByCode(code)
    reportInfo.value = report

    // 解析查询字段配置
    if (report.queryFields) {
      try {
        const fields = JSON.parse(report.queryFields) as BiReportViewConfig.Field[]
        queryFieldConfigs.value = fields
      } catch (e) {
        console.error('解析查询字段配置失败:', e)
        queryFieldConfigs.value = []
      }
    }

    // 解析查询参数
    if (report.queryParams) {
      try {
        const params = JSON.parse(report.queryParams) as BiReportViewConfig.Param[]
        filterParams.value = params

        // 初始化参数表单，设置默认值
        params.forEach(param => {
          if (param.defaultValue) {
            paramForm[param.paramKey] = param.defaultValue
          }
        })
      } catch (e) {
        console.error('解析查询参数失败:', e)
      }
    }

    // 解析筛选条件配置（包含常量和参数化筛选）
    // 注意：filterConfig 存储的是筛选条件数组，SavedFilter 功能暂未实现
    // 这里暂时不处理 filterConfig，因为后端会根据 queryWhere 自动处理筛选

    // 加载完成后自动执行一次默认查询
    await handleExecute()
  } catch (error) {
    console.error('加载报表详情失败:', error)
    ElMessage.error('加载报表详情失败')
  }
}

// 执行报表查询
const handleExecute = async () => {
  if (!reportInfo.value) return

  // 验证必填参数
  for (const param of filterParams.value) {
    if (param.isRequired && !paramForm[param.paramKey]) {
      ElMessage.warning('请填写必填项: ' + (param.paramName || param.paramKey))
      return
    }
  }

  executeLoading.value = true
  try {
    const result = await executeBiReport({
      code: reportInfo.value.code,
        params: {...paramForm},
        pageNum: pagination.current,
        pageSize: pagination.size,
        preview: props.previewMode
      })

    // 直接使用后端返回的数据，列配置由后端columns提供
    executeResult.value = {
      data: result.data || [],
      columns: result.columns as Array<{
        columnName: string
        displayName: string
        dataType?: string
        displayOrder?: number
        isDisplay?: boolean
        dictType?: string
      }> || [],
      total: result.total || (result.data?.length || 0),
      executionTime: result.executionTime || 0
    }
    pagination.total = executeResult.value.total || 0
  } catch (error) {
    console.error('执行报表失败:', error)
    ElMessage.error('执行报表查询失败')
  } finally {
    executeLoading.value = false
  }
}

// 重置筛选条件
const resetFilters = () => {
  Object.keys(paramForm).forEach(key => {
    delete paramForm[key]
  })

  // 重新设置默认值
  filterParams.value.forEach(param => {
    if (param.defaultValue) {
      paramForm[param.paramKey] = param.defaultValue
    }
  })
}

// 导出报表
const handleExport = async () => {
  if (!reportInfo.value) return

  // 验证必填参数
  for (const param of filterParams.value) {
    if (param.isRequired && !paramForm[param.paramKey]) {
      ElMessage.warning('请填写必填项: ' + (param.paramName || param.paramKey))
      return
    }
  }

  exportLoading.value = true
  try {
    const maxRows = 100000
    const pageSize = 1000
    const allData: Record<string, unknown>[] = []
    let currentPage = 1
    let hasMore = true
    let columns: { columnName: string; displayName?: string; dataType?: string }[] = []

    // 分页循环获取数据
    while (allData.length < maxRows && hasMore) {
      const result = await executeBiReport({
        code: reportInfo.value.code,
        params: {...paramForm},
        pageNum: currentPage,
        pageSize: pageSize,
        preview: props.previewMode,
        isExport: true
      })

      // 第一次查询时获取列配置
      if (currentPage === 1 && result.columns) {
        columns = result.columns
      }

      if (result.data && result.data.length > 0) {
        allData.push(...result.data)
      }

      // 判断是否还有更多数据
      if (!result.data || result.data.length < pageSize || (result.total && allData.length >= result.total)) {
        hasMore = false
      }
      currentPage++
    }

    if (allData.length === 0) {
      ElMessage.warning('没有可导出的数据')
      return
    }

    const exportData = allData.map(row => {
      const mappedRow: Record<string, unknown> = {}
      columns.forEach(col => {
        const key = col.columnName
        mappedRow[col.displayName || key] = row[key]
      })
      return mappedRow
    })

    // 生成Excel
    const ws = XLSX.utils.json_to_sheet(exportData)
    const wb = XLSX.utils.book_new()
    XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')

    // 设置列宽
    ws['!cols'] = columns.map(() => ({ wch: 20 }))

    // 下载文件
    const fileName = `${reportInfo.value.reportName || 'report'}_${Date.now()}.xlsx`
    XLSX.writeFile(wb, fileName)

    // 记录导出历史（best-effort，不影响导出结果）
    try {
      await recordBiReportExport(reportInfo.value.code, allData.length, 'EXCEL')
    } catch (e) {
      console.error('记录导出历史失败:', e)
    }

    ElMessage.success('导出成功')
  } catch (error) {
    console.error('导出失败:', error)
    ElMessage.error('导出失败')
  } finally {
    exportLoading.value = false
  }
}

// 分页变化
const handlePageChange = () => {
  handleExecute()
}

const handlePageSizeChange = () => {
  pagination.current = 1
  handleExecute()
}

// 初始化
onMounted(() => {
  loadReportDetail()
})
</script>

<style scoped lang="scss">
.bi-report-view {
  // 自然流式：安全区由布局 .page-container 提供
}

.bi-report-view.is-preview {
  padding: 16px;
}

// 报表信息头卡
.header-card {
  margin-bottom: 16px;

  .header-content {
    display: flex;
    justify-content: space-between;
    align-items: center;
  }

  .header-left {
    display: flex;
    align-items: center;
    gap: 12px;

    .report-title {
      font-size: 18px;
      font-weight: 600;
    }
  }
}

// 搜索区（卡片合并/内边距由全局 list-page 提供）
.search-form {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;

  .search-left {
    display: flex;
    align-items: flex-start;
    gap: 16px;
    flex: 1;
    flex-wrap: wrap;
  }

  .search-form-items {
    display: flex;
    flex-wrap: wrap;
    gap: 16px;
  }

  .search-item {
    display: flex;
    align-items: center;
    gap: 8px;

    label {
      flex-shrink: 0;
      font-size: 14px;
      color: var(--el-text-color-regular);
      white-space: nowrap;
    }

    .required-mark {
      color: var(--el-color-danger);
      font-style: normal;
      margin-left: 2px;
    }

    .el-input,
    .el-select,
    .el-date-editor {
      width: 200px;
    }
  }

  .search-form-actions {
    display: flex;
    align-items: center;
    gap: 8px;
    flex-shrink: 0;
  }
}

// 工具栏（搜索卡内右侧）
.toolbar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

// 结果区
.result-content {
  min-height: 120px;
}

.result-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 16px 20px;
}

.result-info {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

// 移动端适配
@media (max-width: 768px) {
  .header-card .header-content {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .search-form {
    .search-item {
      width: 100%;

      .el-input,
      .el-select,
      .el-date-editor {
        flex: 1;
        width: auto;
      }
    }
  }

  .result-footer {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
