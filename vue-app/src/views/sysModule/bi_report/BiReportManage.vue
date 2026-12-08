<template>
  <div class="bi-report-manage">
    <!-- 列表视图 -->
    <div v-if="!showDesigner" class="list-view list-page">
      <el-card class="search-card" shadow="never">
        <div class="search-form">
          <div class="search-left">
            <div class="search-form-items">
              <div class="search-item">
                <label>报表编码</label>
                <el-input
                  v-model="queryForm.code"
                  placeholder="请输入报表编码"
                  clearable
                  @keyup.enter="handleSearch"
                />
              </div>
              <div class="search-item">
                <label>报表名称</label>
                <el-input
                  v-model="queryForm.reportName"
                  placeholder="请输入报表名称"
                  clearable
                  @keyup.enter="handleSearch"
                />
              </div>
              <div class="search-item">
                <label>报表类型</label>
                <el-select v-model="queryForm.reportType" placeholder="全部" clearable>
                  <el-option
                    v-for="item in REPORT_TYPE_OPTIONS"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
              </div>
              <div class="search-item">
                <label>状态</label>
                <el-select v-model="queryForm.status" placeholder="全部" clearable>
                  <el-option label="启用" value="ENABLED" />
                  <el-option label="禁用" value="DISABLED" />
                </el-select>
              </div>
            </div>
            <div class="search-form-actions">
              <el-button type="primary" @click="handleSearch">
                <el-icon><Search /></el-icon>搜索
              </el-button>
              <el-button @click="handleReset">
                <el-icon><RefreshRight /></el-icon>重置
              </el-button>
            </div>
          </div>
          <div class="toolbar">
            <el-button type="primary" @click="handleCreate">
              <el-icon><Plus /></el-icon>新建报表
            </el-button>
          </div>
        </div>
      </el-card>

      <!-- 数据表格 - PC端 -->
      <el-card v-if="!isMobile" class="table-card" shadow="never">
        <el-table v-loading="loading" :data="reportList" border stripe>
          <el-table-column type="index" label="序号" width="60" align="center" />
          <el-table-column prop="code" label="报表编码" width="150" />
          <el-table-column prop="reportName" label="报表名称" min-width="150" />
          <el-table-column prop="reportType" label="类型" width="100" align="center">
            <template #default="{ row }">
              <el-tag size="small">{{ getReportTypeLabel(row.reportType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="tableName" label="主表" width="150" />
          <el-table-column label="状态" width="80" align="center">
            <template #default="{ row }">
              <el-switch
                v-model="row.status"
                :active-value="'ENABLED'"
                :inactive-value="'DISABLED'"
                @change="(val: string) => handleStatusChange(row, val)"
              />
            </template>
          </el-table-column>
          <el-table-column label="可导出" width="90" align="center">
            <template #default="{ row }">
              <el-tag :type="row.exportEnabled ? 'success' : 'info'" size="small">
                {{ row.exportEnabled ? '是' : '否' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="viewCount" label="查看次数" width="100" align="center" />
          <el-table-column prop="createTime" label="创建时间" width="170" />
          <el-table-column label="操作" width="520" fixed="right" align="center">
            <template #default="{ row }">
              <el-button
                type="primary"
                link
                size="small"
                :disabled="row.status === 'DISABLED'"
                @click="handlePreview(row)"
              >
                <el-icon><View /></el-icon>预览
              </el-button>
              <el-button type="primary" link size="small" @click="handleStatistics(row)">
                <el-icon><DataAnalysis /></el-icon>统计
              </el-button>
              <el-button type="primary" link size="small" @click="handleHistory(row)">
                <el-icon><Tickets /></el-icon>查看记录
              </el-button>
              <el-button type="primary" link size="small" @click="handleDesign(row)">
                <el-icon><Edit /></el-icon>编辑
              </el-button>
              <el-button type="danger" link size="small" @click="handleDelete(row)">
                <el-icon><Delete /></el-icon>删除
              </el-button>
            </template>
          </el-table-column>
        </el-table>

        <!-- 分页 - PC端 -->
        <div class="pagination-wrapper">
          <el-pagination
            v-model:current-page="pagination.current"
            v-model:page-size="pagination.size"
            :page-sizes="[10, 20, 50, 100]"
            :total="pagination.total"
            layout="total, sizes, prev, pager, next, jumper"
            @size-change="loadReportList"
            @current-change="loadReportList"
          />
        </div>
      </el-card>

      <!-- 移动端卡片列表 -->
      <div v-else class="mobile-card-list">
        <div v-if="loading" class="loading-wrapper">
          <el-icon class="is-loading"><Loading /></el-icon>
          <span>加载中...</span>
        </div>

        <template v-else>
          <el-card
            v-for="item in reportList"
            :key="item.code"
            class="mobile-card"
            shadow="hover"
          >
            <div class="card-header">
              <div class="card-title-row">
                <span class="card-title">{{ item.reportName }}</span>
                <el-tag size="small">{{ getReportTypeLabel(item.reportType) }}</el-tag>
              </div>
            </div>

            <div class="card-body">
              <div class="card-row">
                <span class="label">报表编码：</span>
                <span class="value">{{ item.code }}</span>
              </div>
              <div class="card-row">
                <span class="label">主表：</span>
                <span class="value">{{ item.tableName || '-' }}</span>
              </div>
              <div class="card-row">
                <span class="label">状态：</span>
                <span class="value">
                  <el-switch
                    v-model="item.status"
                    :active-value="'ENABLED'"
                    :inactive-value="'DISABLED'"
                    @change="(val: string) => handleStatusChange(item, val)"
                  />
                </span>
              </div>
              <div class="card-row">
                <span class="label">可导出：</span>
                <span class="value">{{ item.exportEnabled ? '是' : '否' }}</span>
              </div>
              <div class="card-row">
                <span class="label">查看次数：</span>
                <span class="value">{{ item.viewCount }}</span>
              </div>
              <div class="card-row">
                <span class="label">创建时间：</span>
                <span class="value">{{ item.createTime }}</span>
              </div>
            </div>

            <div class="card-footer">
              <el-button type="primary" link size="small" @click="handleStatistics(item)">
                <el-icon><DataAnalysis /></el-icon>统计
              </el-button>
              <el-button type="primary" link size="small" @click="handleHistory(item)">
                <el-icon><Tickets /></el-icon>查看记录
              </el-button>
              <el-button type="primary" link size="small" @click="handleDesign(item)">
                <el-icon><Edit /></el-icon>编辑
              </el-button>
              <el-button type="danger" link size="small" @click="handleDelete(item)">
                <el-icon><Delete /></el-icon>删除
              </el-button>
            </div>
          </el-card>

          <!-- 移动端简化分页 -->
          <div class="mobile-pagination">
            <el-pagination
              v-model:current-page="pagination.current"
              v-model:page-size="pagination.size"
              :total="pagination.total"
              layout="prev, pager, next"
              :small="true"
              @current-change="loadReportList"
            />
            <div class="total-info">
              共 {{ pagination.total }} 条
            </div>
          </div>

          <!-- 空状态 -->
          <el-empty v-if="reportList.length === 0" description="暂无数据" />
        </template>
      </div>
    </div>

    <!-- 报表设计器 -->
    <div v-else class="designer-view">
      <el-card class="designer-card" shadow="never">
        <template #header>
          <div class="designer-header">
            <div class="header-left">
              <el-button text @click="backToList">
                <el-icon><ArrowLeft /></el-icon>关闭
              </el-button>
              <span class="title">{{ isEditDesigner ? '编辑报表规则' : '新增报表规则' }}</span>
            </div>
            <div class="header-actions">
              <el-button type="primary" @click="handleSaveDraft">保存</el-button>
            </div>
          </div>
        </template>

        <!-- 基本信息 -->
        <div class="basic-info-section">
          <el-form
            ref="reportFormRef"
            :model="reportForm"
            :rules="reportFormRules"
            label-width="100px"
            inline
          >
            <el-form-item label="报表编码" prop="code">
              <el-input v-model="reportForm.code" placeholder="请输入报表编码" clearable :disabled="isEditDesigner" maxlength="50" @blur="handleCodeBlur" />
            </el-form-item>
            <el-form-item label="报表名称" prop="reportName">
              <el-input v-model="reportForm.reportName" placeholder="请输入报表名称" clearable />
            </el-form-item>
            <el-form-item label="报表类型" prop="reportType">
              <el-select v-model="reportForm.reportType" placeholder="请选择" clearable style="width: 120px">
                <el-option
                  v-for="item in REPORT_TYPE_OPTIONS"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
            <el-form-item label="报表描述">
              <el-input v-model="reportForm.description" placeholder="请输入报表描述" clearable style="width: 300px" />
            </el-form-item>
            <el-form-item label="启用导出">
              <el-switch v-model="reportForm.exportEnabled" />
            </el-form-item>
          </el-form>
        </div>

        <!-- 设计器主体：左侧 + 右侧（上+下） -->
        <div class="designer-body">
          <!-- 左侧：数据源选择 -->
          <div class="left-panel">
            <div class="panel-header">
              <span class="panel-title">数据源</span>
            </div>

            <div class="panel-content">
              <div class="main-table-select">
                <span class="label">主表</span>
                <el-select
                  v-model="mainTableName"
                  filterable
                  clearable
                  placeholder="请选择主表"
                  style="width: 100%"
                  @change="handleMainTableChange"
                >
                  <el-option
                    v-for="t in allTables"
                    :key="t.id"
                    :label="t.entityDesc ? `${t.entityName}（${t.entityDesc}）` : t.entityName"
                    :value="t.tableName"
                    :disabled="isChildTable(t.tableName)"
                  />
                </el-select>
              </div>

              <div v-if="loadingTables" class="loading-wrapper">
                <el-icon class="is-loading"><Loading /></el-icon>
                <span>加载中...</span>
              </div>

              <template v-else>
                <!-- 已选择的表列表 -->
                <div
                  v-for="table in selectedTables"
                  :key="table.id"
                  class="table-item selected"
                  :class="{ active: isExpanded(table.id) }"
                >
                  <div class="table-header" @click="selectTable(table)">
                    <el-icon v-if="table.isMain" class="main-icon"><StarFilled /></el-icon>
                    <span class="table-name">{{ table.entityName || table.tableName }}</span>
                    <span class="table-comment">{{ table.entityDesc || '' }}</span>
                    <el-tag v-if="table.isMain" type="danger" size="small">主表</el-tag>
                    <el-tag v-else type="info" size="small">关联表</el-tag>
                    <el-button
                      v-if="!table.isMain"
                      type="danger"
                      link
                      size="small"
                      class="remove-btn"
                      @click.stop="removeTable(table)"
                    >
                      <el-icon><Close /></el-icon>
                    </el-button>
                  </div>

                  <!-- 列表 -->
                  <div v-if="isExpanded(table.id)" class="column-list">
                    <div v-if="loadingColumns" class="loading-wrapper">
                      <el-icon class="is-loading"><Loading /></el-icon>
                    </div>
                    <template v-else>
                      <div
                        v-for="column in table.columns"
                        :key="column.id"
                        class="column-item"
                        :class="{ selected: column.isSelected }"
                        @click="toggleColumnSelection(column, table)"
                      >
                        <el-icon v-if="column.isSelected" class="check-icon"><Check /></el-icon>
                        <span class="column-name">{{ column.columnName }}</span>
                        <span class="column-comment">{{ column.fieldDesc || column.columnComment }}</span>
                        <span class="column-expression">{{ table.tableName }}.{{ column.columnName }}</span>
                      </div>
                    </template>
                  </div>
                </div>

                <!-- 添加表按钮 -->
                <div v-if="mainTable" class="add-table-btn">
                  <el-button size="small" @click="showAddTableDialog">
                    <el-icon><Plus /></el-icon>添加关联表
                  </el-button>
                </div>
              </template>
            </div>
          </div>

          <!-- 右侧区域 -->
          <div class="right-panel">
            <!-- 上部：筛选条件设计 -->
            <div class="filter-section" :class="{ 'is-collapsed': filterCollapsed }">
              <div class="section-header">
                <span class="section-title section-toggle" @click="toggleFilterCollapse">
                  <el-icon class="collapse-caret" :class="{ 'is-collapsed': filterCollapsed }"><ArrowDown /></el-icon>
                  筛选条件
                  <span v-if="filterConditions.length" class="section-badge">{{ filterConditions.length }}</span>
                </span>
                <el-button
                  type="primary"
                  size="small"
                  :disabled="!mainTable"
                  @click="showAddFilterDialog"
                >
                  <el-icon><Plus /></el-icon>添加筛选
                </el-button>
              </div>

              <div v-show="!filterCollapsed" class="section-content">
                <el-empty v-if="filterConditions.length === 0" description="暂无筛选条件，请选择表后添加" />

                <el-table v-else :data="filterConditions" border size="small">
                  <el-table-column label="字段" min-width="150">
                    <template #default="{ row }">
                      <span class="filter-expression">{{ row.expression }}</span>
                      <span class="filter-comment">{{ row.fieldDesc || row.columnComment }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="别名" width="120">
                    <template #default="{ row }">
                      {{ row.paramName || '-' }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作符" width="120">
                    <template #default="{ row }">
                      {{ getFilterOperatorLabel(row.operator) }}
                    </template>
                  </el-table-column>
                  <el-table-column label="值类型" width="90">
                    <template #default="{ row }">
                      <el-tag :type="row.valueType === 'param' ? 'primary' : 'success'" size="small">
                        {{ row.valueType === 'param' ? '参数' : '常量' }}
                      </el-tag>
                    </template>
                  </el-table-column>
                  <el-table-column label="值配置" min-width="180">
                    <template #default="{ row }">
                      <template v-if="row.valueType === 'param'">
                        {{ row.paramKey }} · {{ getParamTypeLabel(row.paramType) }}
                      </template>
                      <template v-else>
                        {{ row.value || '-' }}
                      </template>
                    </template>
                  </el-table-column>
                  <el-table-column label="必填" width="60" align="center">
                    <template #default="{ row }">
                      {{ row.valueType === 'param' ? (row.isRequired ? '是' : '否') : '-' }}
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="120" align="center">
                    <template #default="{ row, $index }">
                      <el-button type="primary" link size="small" @click="showEditFilterDialog(row, $index)">
                        <el-icon><Edit /></el-icon>
                      </el-button>
                      <el-button type="danger" link size="small" @click="removeFilter($index)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>

            <!-- 中部：排序条件配置 -->
            <div class="order-by-section" :class="{ 'is-collapsed': orderByCollapsed }">
              <div class="section-header">
                <span class="section-title section-toggle" @click="toggleOrderByCollapse">
                  <el-icon class="collapse-caret" :class="{ 'is-collapsed': orderByCollapsed }"><ArrowDown /></el-icon>
                  排序条件
                  <span v-if="orderByConditions.length" class="section-badge">{{ orderByConditions.length }}</span>
                </span>
                <el-button
                  type="primary"
                  size="small"
                  :disabled="!mainTable"
                  @click="showAddOrderByDialog"
                >
                  <el-icon><Plus /></el-icon>添加排序
                </el-button>
              </div>

              <div v-show="!orderByCollapsed" class="section-content">
                <el-empty v-if="orderByConditions.length === 0" description="暂无排序条件，请先选择查询列" />

                <el-table v-else :data="orderByConditions" border size="small">
                  <el-table-column label="优先级" width="70" align="center">
                    <template #default="{ $index }">
                      <span class="order-index">{{ $index + 1 }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="字段" min-width="150">
                    <template #default="{ row }">
                      <span class="field-expression">{{ row.expression }}</span>
                      <span class="filter-comment">{{ row.fieldDesc || row.columnComment }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="排序方向" width="130">
                    <template #default="{ row }">
                      <el-select v-model="row.orderDirection" size="small" clearable style="width: 100%">
                        <el-option
                          v-for="od in ORDER_DIRECTION_OPTIONS"
                          :key="od.value"
                          :label="od.label"
                          :value="od.value"
                        />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="调整" width="80" align="center">
                    <template #default="{ $index }">
                      <el-button-group>
                        <el-button size="small" :disabled="$index === 0" @click="moveOrderBy($index, -1)">
                          <el-icon><ArrowUp /></el-icon>
                        </el-button>
                        <el-button size="small" :disabled="$index === orderByConditions.length - 1" @click="moveOrderBy($index, 1)">
                          <el-icon><ArrowDown /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="80" align="center">
                    <template #default="{ $index }">
                      <el-button type="danger" link size="small" @click="removeOrderBy($index)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>

            <!-- 下部：查询列配置 -->
            <div class="query-columns-section">
              <div class="section-header">
                <span class="section-title">查询列</span>
                <span class="column-count">已选择 {{ queryColumns.length }} 列</span>
              </div>

              <div class="section-content">
                <el-empty v-if="queryColumns.length === 0" description="请从左侧点击列添加到查询列" />

                <el-table v-else :data="queryColumns" border size="small">
                  <el-table-column label="字段" min-width="150">
                    <template #default="{ row }">
                      <span class="field-expression">{{ row.expression }}</span>
                    </template>
                  </el-table-column>
                  <el-table-column label="注释" min-width="120">
                    <template #default="{ row }">
                      {{ row.fieldDesc || row.columnComment }}
                    </template>
                  </el-table-column>
                  <el-table-column label="别名" width="120">
                    <template #default="{ row }">
                      <el-input v-model="row.alias" size="small" placeholder="别名" clearable />
                    </template>
                  </el-table-column>
                  <el-table-column label="聚合函数" width="130">
                    <template #default="{ row }">
                      <el-select v-model="row.aggregation" size="small" style="width: 100%" clearable>
                        <el-option
                          v-for="agg in AGGREGATION_OPTIONS"
                          :key="agg.value"
                          :label="agg.label"
                          :value="agg.value"
                        />
                      </el-select>
                    </template>
                  </el-table-column>
                  <el-table-column label="分组" width="60" align="center">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.isGroupBy" :disabled="!!row.aggregation" />
                    </template>
                  </el-table-column>
                  <el-table-column label="显示" width="60" align="center">
                    <template #default="{ row }">
                      <el-checkbox v-model="row.isDisplay" />
                    </template>
                  </el-table-column>
                  <el-table-column label="排序" width="80" align="center">
                    <template #default="{ $index }">
                      <el-button-group>
                        <el-button size="small" :disabled="$index === 0" @click="moveColumn($index, -1)">
                          <el-icon><ArrowUp /></el-icon>
                        </el-button>
                        <el-button size="small" :disabled="$index === queryColumns.length - 1" @click="moveColumn($index, 1)">
                          <el-icon><ArrowDown /></el-icon>
                        </el-button>
                      </el-button-group>
                    </template>
                  </el-table-column>
                  <el-table-column label="操作" width="80" align="center">
                    <template #default="{ $index }">
                      <el-button type="danger" link size="small" @click="removeQueryColumn($index)">
                        <el-icon><Delete /></el-icon>
                      </el-button>
                    </template>
                  </el-table-column>
                </el-table>
              </div>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <!-- 添加关联表对话框 -->
    <el-dialog
      v-model="addTableDialogVisible"
      :title="'添加关联表'"
      width="600px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form :model="addTableForm" label-width="100px">
        <el-form-item label="选择表">
          <el-select
            v-model="addTableForm.tableName"
            placeholder="请选择要关联的表"
            clearable
            filterable
            style="width: 100%"
            @change="handleJoinTableChange"
          >
            <el-option
              v-for="table in tablesForJoin"
              :key="table.id"
              :label="table.entityDesc ? `${table.entityName} (${table.entityDesc})` : table.entityName"
              :value="table.tableName"
            />
          </el-select>
        </el-form-item>

        <el-form-item label="连接类型">
          <el-select v-model="addTableForm.joinType" clearable style="width: 100%">
            <el-option
              v-for="jt in JOIN_TYPE_OPTIONS"
              :key="jt.value"
              :label="jt.label"
              :value="jt.value"
            />
          </el-select>
        </el-form-item>

        <el-divider content-position="left">关联条件</el-divider>

        <div class="join-conditions">
          <div v-if="loadingJoinTableColumns" class="loading-wrapper">
            <el-icon class="is-loading"><Loading /></el-icon>
            <span>加载列信息...</span>
          </div>
          <template v-else>
            <div v-for="(condition, index) in addTableForm.joinConditions" :key="index" class="condition-row">
              <el-select v-model="condition.leftColumn" clearable :placeholder="'主表字段'" style="width: 180px">
                <el-option
                  v-for="col in mainTableColumns"
                  :key="col.columnName"
                  :label="`${mainTable?.tableName}.${col.columnName} (${col.fieldDesc || col.columnComment})`"
                  :value="col.columnName"
                />
              </el-select>
              <el-select v-model="condition.operator" clearable style="width: 80px">
                <el-option label="=" value="=" />
                <el-option label="!=" value="!=" />
                <el-option label=">" value=">" />
                <el-option label="<" value="<" />
              </el-select>
              <el-select v-model="condition.rightColumn" clearable :placeholder="'关联表字段'" style="width: 180px">
                <el-option
                  v-for="col in joinTableColumns"
                  :key="col.columnName"
                  :label="col.fieldDesc ? `${col.columnName} (${col.fieldDesc})` : col.columnName"
                  :value="col.columnName"
                />
              </el-select>
              <el-button type="danger" link @click="removeJoinCondition(index)">
                <el-icon><Delete /></el-icon>
              </el-button>
            </div>

            <el-button
              type="primary"
              link
              :disabled="!addTableForm.tableName"
              @click="addJoinCondition"
            >
              <el-icon><Plus /></el-icon>添加条件
            </el-button>
          </template>
        </div>
      </el-form>

      <template #footer>
        <el-button @click="addTableDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddTable">确定</el-button>
      </template>
    </el-dialog>

    <!-- 添加筛选条件对话框 -->
    <el-dialog
      v-model="addFilterDialogVisible"
      :title="editingFilterIndex === null ? '添加筛选条件' : '编辑筛选条件'"
      width="600px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
      @closed="editingFilterIndex = null"
    >
      <el-form :model="addFilterForm" label-width="80px">
        <el-form-item label="选择表">
          <el-select
            v-model="addFilterForm.tableName"
            placeholder="请选择表"
            clearable
            style="width: 100%"
            @change="handleFilterTableChange"
          >
            <el-option
            v-for="table in selectedTables"
            :key="table.id"
            :label="table.entityDesc ? `${table.entityName} (${table.entityDesc})` : table.entityName"
            :value="table.tableName"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="选择列">
        <el-select
          v-model="addFilterForm.columnName"
            placeholder="请选择列"
            clearable
            style="width: 100%"
            :disabled="!addFilterForm.tableName"
            @change="handleFilterColumnChange"
          >
            <el-option
              v-for="col in filterTableColumns"
              :key="col.columnName"
              :label="`${col.columnName} (${col.fieldDesc || col.columnComment || ''})`"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="操作符">
          <el-select v-model="addFilterForm.operator" clearable style="width: 100%">
            <el-option
              v-for="op in FILTER_OPERATOR_OPTIONS"
              :key="op.value"
              :label="op.label"
              :value="op.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="值类型">
          <el-radio-group v-model="addFilterForm.valueType">
            <el-radio value="param">参数化</el-radio>
            <el-radio value="constant">常量</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="addFilterForm.valueType === 'param'" label="参数配置">
          <div class="param-config-row">
            <el-input v-model="addFilterForm.paramKey" placeholder="参数名" clearable style="width: 120px" />
            <el-input v-model="addFilterForm.paramName" placeholder="显示名" clearable style="width: 120px" />
            <el-select v-model="addFilterForm.paramType" placeholder="类型" clearable style="width: 120px">
              <el-option
                v-for="pt in PARAM_TYPE_OPTIONS"
                :key="pt.value"
                :label="pt.label"
                :value="pt.value"
              />
            </el-select>
            <el-checkbox v-model="addFilterForm.isRequired">必填</el-checkbox>
          </div>
        </el-form-item>
        <el-form-item v-if="addFilterForm.valueType === 'constant'" label="常量值">
          <el-input
            v-model="addFilterForm.constantValue"
            placeholder="请输入常量值"
            clearable
            style="width: 100%"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="addFilterDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddFilter">确定</el-button>
      </template>
    </el-dialog>

    <!-- 添加排序条件对话框 -->
    <el-dialog
      v-model="addOrderByDialogVisible"
      :title="'添加排序条件'"
      width="500px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <el-form :model="addOrderByForm" label-width="80px">
        <el-form-item label="选择表">
          <el-select
            v-model="addOrderByForm.tableName"
            placeholder="请选择表"
            clearable
            style="width: 100%"
            @change="handleOrderByTableChange"
          >
            <el-option
            v-for="table in selectedTables"
            :key="table.id"
            :label="table.entityDesc ? `${table.entityName} (${table.entityDesc})` : table.entityName"
            :value="table.tableName"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="选择列">
        <el-select
          v-model="addOrderByForm.columnName"
            placeholder="请选择列"
            clearable
            style="width: 100%"
            :disabled="!addOrderByForm.tableName"
          >
            <el-option
              v-for="col in orderByTableColumns"
              :key="col.columnName"
              :label="`${col.columnName} (${col.fieldDesc || col.columnComment || ''})`"
              :value="col.columnName"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="排序方向">
          <el-radio-group v-model="addOrderByForm.orderDirection">
            <el-radio value="ASC">升序 (ASC)</el-radio>
            <el-radio value="DESC">降序 (DESC)</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="addOrderByDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmAddOrderBy">确定</el-button>
      </template>
    </el-dialog>

    <!-- 报表统计对话框 -->
    <el-dialog
      v-model="statisticsDialogVisible"
      :title="'报表统计 - ' + statisticsReportName"
      width="600px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div v-loading="statisticsLoading" class="statistics-content">
        <div v-if="statisticsData" class="statistics-grid">
          <div class="stat-card">
            <div class="stat-label">今日查看次数</div>
            <div class="stat-value">{{ statisticsData.todayCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">近7天查看次数</div>
            <div class="stat-value">{{ statisticsData.weekCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">总查看次数</div>
            <div class="stat-value">{{ statisticsData.totalCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">导出次数</div>
            <div class="stat-value">{{ statisticsData.exportCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">查询失败</div>
            <div class="stat-value danger">{{ statisticsData.failCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">总返回行数</div>
            <div class="stat-value">{{ statisticsData.totalResultCount }}</div>
          </div>
          <div class="stat-card">
            <div class="stat-label">平均执行时间</div>
            <div class="stat-value">{{ formatAvgTime(statisticsData.avgExecutionTime) }}</div>
          </div>
        </div>
        <el-empty v-else-if="!statisticsLoading" description="暂无统计数据" />
      </div>
    </el-dialog>

    <!-- 查看记录对话框 -->
    <el-dialog
      v-model="historyDialogVisible"
      :title="'查看记录 - ' + historyReportName"
      width="900px"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="history-toolbar">
        <el-date-picker
          v-model="historyDateRange"
          type="daterange"
          value-format="YYYY-MM-DD"
          range-separator="至"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          @change="handleHistorySearch"
        />
        <el-select
          v-model="historyType"
          clearable
          placeholder="全部类型"
          style="width: 140px"
          @change="handleHistorySearch"
        >
          <el-option label="查看" value="VIEW" />
          <el-option label="导出" value="EXPORT" />
        </el-select>
      </div>

      <el-table
        :data="historyData.records"
        v-loading="historyLoading"
        border
        stripe
        max-height="440"
      >
        <el-table-column prop="startTime" label="时间" width="170" />
        <el-table-column label="用户" width="120">
          <template #default="{ row }">{{ row.queryUserName || '-' }}</template>
        </el-table-column>
        <el-table-column label="类型" width="80" align="center">
          <template #default="{ row }">
            <el-tag :type="row.isExport ? 'warning' : 'success'" size="small">
              {{ row.isExport ? '导出' : '查看' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="结果" width="90" align="center">
          <template #default="{ row }">
            <el-tag :type="row.queryResult === 'SUCCESS' ? 'success' : 'danger'" size="small">
              {{ row.queryResult === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="resultCount" label="行数" width="80" align="center" />
        <el-table-column prop="executionTime" label="耗时(ms)" width="90" align="center" />
        <el-table-column label="参数" min-width="160" show-overflow-tooltip>
          <template #default="{ row }">{{ row.queryParams || '-' }}</template>
        </el-table-column>
        <el-table-column prop="clientIp" label="IP" width="130" />
      </el-table>

      <el-pagination
        v-model:current-page="historyData.current"
        v-model:page-size="historyData.size"
        :total="historyData.total"
        :page-sizes="[10, 20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        class="history-pagination"
        @size-change="loadHistory"
        @current-change="loadHistory"
      />
    </el-dialog>

    <!-- 报表预览对话框 -->
    <el-dialog
      v-model="previewDialogVisible"
      :title="previewTitle"
      width="90%"
      center
      align-center
      :close-on-click-modal="false"
      destroy-on-close
    >
      <div class="preview-url">
        <span class="preview-url-label">查看地址：</span>
        <span class="preview-url-value">{{ previewUrl }}</span>
      </div>
      <div class="dialog-scroll-outer">
        <div class="dialog-scroll-inner">
          <BiReportView :code="previewCode" :preview-mode="true" />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'

import {
  Search,
  RefreshRight,
  Plus,
  Edit,
  Delete,
  DataAnalysis,
  ArrowLeft,
  ArrowUp,
  ArrowDown,
  Check,
  Close,
  StarFilled,
  View,
  Tickets,
  Loading
} from '@element-plus/icons-vue'
import type { FormInstance, FormRules } from 'element-plus'
import {
  REPORT_TYPE_OPTIONS,
  JOIN_TYPE_OPTIONS,
  FILTER_OPERATOR_OPTIONS,
  AGGREGATION_OPTIONS,
  PARAM_TYPE_OPTIONS,
  ORDER_DIRECTION_OPTIONS,
  type ReportType,
  type BiReportStatus,
  type FilterOperator,
  type BiReportManageVo,
  type BiReportHistoryVo,
  type BiReportManageConfig
} from '@/types/sysModule/biReport'
import {
  getBiReportPage,
  createBiReport,
  updateBiReport,
  deleteBiReport,
  toggleBiReportStatus,
  getBiReportStatistics,
  getBiReportHistory,
  getBiReportDataSources,
  getBiReportTableColumns
} from '@/api/sysModule/biReport'
import { useResponsive } from '@/composables/useResponsive'
import BiReportView from './BiReportView.vue'

// ==================== 列表视图相关 ====================

const { isMobile } = useResponsive()

const loading = ref(false)
const reportList = ref<BiReportManageVo.Report[]>([])
const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const queryForm = reactive({
  code: '',
  reportName: '',
  reportType: '',
  status: undefined as BiReportStatus | undefined
})

const loadReportList = async () => {
  loading.value = true
  try {
    const params = {
      pageNum: pagination.current,
      pageSize: pagination.size,
      ...queryForm
    }
    const res = await getBiReportPage(params)
    reportList.value = res.records || []
    pagination.total = res.total || 0
  } catch (error) {
    console.error('加载报表列表失败:', error)
    ElMessage.error('加载报表列表失败')
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadReportList()
}

const handleReset = () => {
  queryForm.code = ''
  queryForm.reportName = ''
  queryForm.reportType = ''
  queryForm.status = undefined
  pagination.current = 1
  loadReportList()
}

const handleStatusChange = async (row: BiReportManageVo.Report, status: string) => {
  try {
    await toggleBiReportStatus(row.code, status)
    ElMessage.success('更新成功')
  } catch (error) {
    console.error('更新状态失败:', error)
    ElMessage.error('操作失败')
    row.status = status === 'ENABLED' ? 'DISABLED' : 'ENABLED'
  }
}

const handleStatistics = async (row: BiReportManageVo.Report) => {
  statisticsReportName.value = row.reportName
  statisticsDialogVisible.value = true
  statisticsLoading.value = true
  statisticsData.value = null
  try {
    statisticsData.value = await getBiReportStatistics(row.code)
  } catch (error) {
    console.error('加载统计信息失败:', error)
    ElMessage.error('加载统计信息失败')
  } finally {
    statisticsLoading.value = false
  }
}

const handleHistory = (row: BiReportManageVo.Report) => {
  historyReportCode.value = row.code
  historyReportName.value = row.reportName
  historyDateRange.value = null
  historyType.value = ''
  historyData.current = 1
  historyData.size = 20
  historyDialogVisible.value = true
  loadHistory()
}

const handleHistorySearch = () => {
  historyData.current = 1
  loadHistory()
}

const loadHistory = async () => {
  if (!historyReportCode.value) return
  historyLoading.value = true
  try {
    const [start, end] = historyDateRange.value || []
    const page = await getBiReportHistory(historyReportCode.value, {
      pageNum: historyData.current,
      pageSize: historyData.size,
      start: start || undefined,
      end: end || undefined,
      isExport: historyType.value === '' ? undefined : historyType.value === 'EXPORT'
    })
    historyData.records = page.records
    historyData.total = page.total
    historyData.size = page.size
    historyData.current = page.current
  } catch (error) {
    console.error('加载查看记录失败:', error)
    ElMessage.error('加载查看记录失败')
  } finally {
    historyLoading.value = false
  }
}

const formatAvgTime = (avgTime: string | null) => {
  if (!avgTime) return '-'
  const timePart = avgTime.split('T')[1]
  return timePart ? timePart.substring(0, 8) : '-'
}

// 预览报表（弹窗内嵌 BiReportView，不累加查看次数）
const router = useRouter()
const previewDialogVisible = ref(false)
const previewCode = ref('')
const previewName = ref('')
const previewTitle = computed(() => {
  const name = previewName.value
  const code = previewCode.value
  if (name && code) return `报表预览 - ${name}(${code})`
  if (name) return `报表预览 - ${name}`
  if (code) return `报表预览 - ${code}`
  return '报表预览'
})
// 该报表在 BiReportView 上的查看地址
const previewUrl = computed(() => {
  if (!previewCode.value) return ''
  const { href } = router.resolve({ name: 'BiReportView', query: { code: previewCode.value } })
  return new URL(href, window.location.origin).href
})
const handlePreview = (row: BiReportManageVo.Report) => {
  previewCode.value = row.code
  previewName.value = row.reportName || ''
  previewDialogVisible.value = true
}

const handleCreate = () => {
  isEditDesigner.value = false
  resetDesigner()
  showDesigner.value = true
}

const handleDelete = async (row: BiReportManageVo.Report) => {
  try {
    await ElMessageBox.confirm('确定要删除报表 "' + row.reportName + '" 吗？', '确认删除', {
      type: 'warning'
    })
    await deleteBiReport(row.code)
    ElMessage.success('删除成功')
    loadReportList()
  } catch (error) {
    if (error !== 'cancel') {
      console.error('删除失败:', error)
      ElMessage.error('删除成功')
    }
  }
}

// 发布报表（创建菜单）
const getReportTypeLabel = (type: string) => {
  const item = REPORT_TYPE_OPTIONS.find(opt => opt.value === type)
  return item?.label || type
}

// 筛选操作符显示文本
const getFilterOperatorLabel = (operator?: string) => {
  if (!operator) return '-'
  const item = FILTER_OPERATOR_OPTIONS.find(opt => opt.value === operator)
  return item?.label || operator
}

// 参数类型显示文本
const getParamTypeLabel = (paramType?: string) => {
  if (!paramType) return '-'
  const item = PARAM_TYPE_OPTIONS.find(opt => opt.value === paramType)
  return item?.label || paramType
}

// ==================== 设计器相关 ====================

const showDesigner = ref(false)
const isEditDesigner = ref(false)

const reportFormRef = ref<FormInstance>()
const reportForm = reactive({
  code: '',
  reportName: '',
  reportType: 'TABLE',
  description: '',
  exportEnabled: false,
})

const reportFormRules: FormRules = {
  code: [
    { required: true, message: '请输入报表编码', trigger: 'blur' },
    { pattern: /^[A-Za-z][A-Za-z0-9_-]*$/, message: '编码必须以字母开头，只能包含字母、数字、下划线和连字符', trigger: 'blur' },
    { max: 50, message: '编码长度不能超过 50 个字符', trigger: 'blur' }
  ],
  reportName: [{ required: true, message: '请输入报表名称', trigger: 'blur' }],
  reportType: [{ required: true, message: '请选择', trigger: 'change' }]
}

// 报表编码失焦：首字母转大写
const handleCodeBlur = () => {
  const code = reportForm.code || ''
  reportForm.code = code.charAt(0).toUpperCase() + code.slice(1)
}

// 数据源相关
const loadingTables = ref(false)
const loadingColumns = ref(false)
const mainTableName = ref('')
const allTables = ref<BiReportManageVo.DataSource[]>([])
const selectedTables = ref<Array<BiReportManageVo.DataSource & {
  isMain: boolean
  tableAlias: string
  columns: BiReportManageConfig.ExtendedColumn[]
  joinConfig?: BiReportManageConfig.Join
}>>([])
const expandedIds = ref<number[]>([])

// 字段面板展开态（多表可同时展开）
const isExpanded = (id: number) => expandedIds.value.includes(id)
const toggleExpand = (id: number) => {
  if (expandedIds.value.includes(id)) {
    expandedIds.value = expandedIds.value.filter(x => x !== id)
  } else {
    expandedIds.value.push(id)
  }
}
const expandOnly = (id: number) => {
  expandedIds.value = [id]
}

// 查询列
const queryColumns = ref<Array<BiReportManageConfig.ExtendedColumn & {
  alias?: string
  aggregation?: string
  expression: string
}>>([])

// 筛选条件
const filterConditions = ref<Array<BiReportManageConfig.Filter & {
  expression: string
  valueType: 'param' | 'constant'
}>>([])

// 排序条件
const orderByConditions = ref<Array<BiReportManageConfig.OrderBy>>([])

// 筛选条件/排序条件折叠状态：手动覆盖优先，未手动操作时按是否有数据自动判断
const filterCollapsedManual = ref<boolean | null>(null)
const orderByCollapsedManual = ref<boolean | null>(null)

const filterCollapsed = computed(() =>
  filterCollapsedManual.value ?? filterConditions.value.length === 0
)
const orderByCollapsed = computed(() =>
  orderByCollapsedManual.value ?? orderByConditions.value.length === 0
)

const toggleFilterCollapse = () => {
  filterCollapsedManual.value = !filterCollapsed.value
}
const toggleOrderByCollapse = () => {
  orderByCollapsedManual.value = !orderByCollapsed.value
}

// 添加排序条件对话框
const addOrderByDialogVisible = ref(false)
const addOrderByForm = reactive({
  tableName: '',
  columnName: '',
  orderDirection: 'ASC' as 'ASC' | 'DESC'
})

// 添加关联表对话框
const addTableDialogVisible = ref(false)
const loadingJoinTableColumns = ref(false)
const joinTableColumnsData = ref<BiReportManageVo.TableColumn[]>([])
const addTableForm = reactive({
  tableName: '',
  joinType: 'LEFT_JOIN' as BiReportManageConfig.Join['joinType'],
  joinConditions: [] as BiReportManageConfig.JoinCondition[]
})

// 添加筛选条件对话框
const addFilterDialogVisible = ref(false)
const addFilterForm = reactive({
  tableName: '',
  columnName: '',
  operator: '=' as FilterOperator,
  valueType: 'param' as 'param' | 'constant',
  paramKey: '',
  paramName: '',
  paramType: 'STRING',
  isRequired: false,
  constantValue: ''
})
// 正在编辑的筛选条件下标（null 表示新增）
const editingFilterIndex = ref<number | null>(null)

// 统计对话框
const statisticsDialogVisible = ref(false)
const statisticsLoading = ref(false)
const statisticsData = ref<BiReportManageVo.Statistics | null>(null)
const statisticsReportName = ref('')

// 查看记录对话框
const historyDialogVisible = ref(false)
const historyLoading = ref(false)
const historyReportCode = ref('')
const historyReportName = ref('')
const historyDateRange = ref<[string, string] | null>(null)
const historyType = ref<'' | 'VIEW' | 'EXPORT'>('')
const historyData = reactive<BiReportHistoryVo.Page>({
  records: [],
  total: 0,
  size: 20,
  current: 1
})

// 计算属性
const tablesForJoin = computed(() => {
  const selectedIds = new Set(selectedTables.value.map(t => t.id))
  return allTables.value.filter(t => !selectedIds.has(t.id))
})

const mainTable = computed(() => selectedTables.value.find(t => t.isMain))

const mainTableColumns = computed(() => mainTable.value?.columns || [])

const joinTableColumns = computed(() => joinTableColumnsData.value)

// 筛选条件对话框 - 选中的表的所有列
const filterTableColumns = computed(() => {
  if (!addFilterForm.tableName) return []
  const table = selectedTables.value.find(t => t.tableName === addFilterForm.tableName)
  return table?.columns || []
})

// 排序条件对话框 - 选中的表的所有列
const orderByTableColumns = computed(() => {
  if (!addOrderByForm.tableName) return []
  const table = selectedTables.value.find(t => t.tableName === addOrderByForm.tableName)
  return table?.columns || []
})

// 加载数据表列表
const loadAllTables = async () => {
  loadingTables.value = true
  try {
    allTables.value = await getBiReportDataSources()
  } catch (error) {
    console.error('加载数据表失败:', error)
    ElMessage.error('加载数据表失败')
  } finally {
    loadingTables.value = false
  }
}

// 加载表列信息
const loadTableColumns = async (table: typeof selectedTables.value[0]) => {
  loadingColumns.value = true
  try {
    const columns = await getBiReportTableColumns(table.tableName)
    table.columns = columns.map(col => ({
      ...col,
      tableAlias: table.tableAlias,
      isSelected: false,
      expression: `${table.tableName}.${col.columnName}`
    })) as unknown as BiReportManageConfig.ExtendedColumn[]
  } catch (error) {
    console.error('加载列信息失败:', error)
    ElMessage.error('加载列信息失败')
  } finally {
    loadingColumns.value = false
  }
}

// 选择/更换主表（下拉）
const handleMainTableChange = async (tableName: string) => {
  const currentMain = mainTable.value

  // 清空主表
  if (!tableName) {
    if (currentMain) {
      try {
        await ElMessageBox.confirm('清空主表将重置已配置的关联表、筛选与排序，是否继续？', '提示', {
          confirmButtonText: '确定',
          cancelButtonText: '取消',
          type: 'warning'
        })
      } catch {
        mainTableName.value = currentMain.tableName
        return
      }
    }
    selectedTables.value = []
    queryColumns.value = []
    filterConditions.value = []
    orderByConditions.value = []
    expandedIds.value = []
    return
  }

  // 主表未变化
  if (currentMain && currentMain.tableName === tableName) return

  // 更换主表：若已有配置则确认
  const hasConfig = selectedTables.value.some(t => !t.isMain) ||
    queryColumns.value.length > 0 ||
    filterConditions.value.length > 0 ||
    orderByConditions.value.length > 0
  if (hasConfig) {
    try {
      await ElMessageBox.confirm('更换主表将清空已配置的关联表、筛选与排序，是否继续？', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      mainTableName.value = currentMain?.tableName ?? ''
      return
    }
  }

  // 重置并设置新主表
  selectedTables.value = []
  queryColumns.value = []
  filterConditions.value = []
  orderByConditions.value = []

  const table = allTables.value.find(t => t.tableName === tableName)
  if (!table) return

  const mainTableItem = {
    ...table,
    isMain: true,
    tableAlias: 'A',
    columns: []
  }
  selectedTables.value.unshift(mainTableItem) // 确保主表在第一位
  expandOnly(mainTableItem.id)
  await loadTableColumns(mainTableItem)
}

// 是否为已选的关联表（不能作为主表）
const isChildTable = (tableName: string) =>
  selectedTables.value.some(t => !t.isMain && t.tableName === tableName)

// 选择表（切换该表字段面板展开态）
const selectTable = (table: typeof selectedTables.value[0]) => {
  toggleExpand(table.id)
  if (table.columns.length === 0) {
    loadTableColumns(table)
  }
}

// 移除关联表
const removeTable = async (table: typeof selectedTables.value[0]) => {
  const index = selectedTables.value.findIndex(t => t.id === table.id)
  if (index === -1) return

  try {
    await ElMessageBox.confirm(
      `确定要移除关联表「${table.entityName || table.tableName}」及其已配置的查询列/筛选条件吗？`,
      '提示',
      { confirmButtonText: '确定', cancelButtonText: '取消', type: 'warning' }
    )
  } catch {
    return
  }

  selectedTables.value.splice(index, 1)
  // 移除相关的查询列和筛选条件
  queryColumns.value = queryColumns.value.filter(col => col.tableName !== table.tableName)
  filterConditions.value = filterConditions.value.filter(f => f.tableName !== table.tableName)
  expandedIds.value = expandedIds.value.filter(id => id !== table.id)
}

// 切换列选择状态
const toggleColumnSelection = (column: BiReportManageConfig.ExtendedColumn, table: typeof selectedTables.value[0]) => {
  column.isSelected = !column.isSelected
  if (column.isSelected) {
    // 添加到查询列
    queryColumns.value.push({
      ...column,
      expression: `${table.tableName}.${column.columnName}`,
      isDisplay: true,
      isGroupBy: true
    })
  } else {
    // 从查询列移除
    const index = queryColumns.value.findIndex(c =>
      c.tableName === column.tableName && c.columnName === column.columnName
    )
    if (index > -1) {
      queryColumns.value.splice(index, 1)
    }
    // 从筛选条件移除
    const filterIndex = filterConditions.value.findIndex(f =>
      f.tableName === column.tableName && f.columnName === column.columnName
    )
    if (filterIndex > -1) {
      filterConditions.value.splice(filterIndex, 1)
    }
    // 从排序条件移除
    const orderByIndex = orderByConditions.value.findIndex(o =>
      o.tableName === column.tableName && o.columnName === column.columnName
    )
    if (orderByIndex > -1) {
      orderByConditions.value.splice(orderByIndex, 1)
    }
  }
}

// 移除查询列
const removeQueryColumn = async (index: number) => {
  try {
    await ElMessageBox.confirm('确定要移除该查询列吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  const col = queryColumns.value[index]
  // 更新原始列的选择状态
  const table = selectedTables.value.find(t => t.tableName === col?.tableName)
  if (table) {
    const originalCol = table.columns.find(c => c.columnName === col?.columnName)
    if (originalCol) {
      originalCol.isSelected = false
    }
  }
  queryColumns.value.splice(index, 1)
}

// 移动列顺序
const moveColumn = (index: number, direction: number) => {
  const newIndex = index + direction
  if (newIndex < 0 || newIndex >= queryColumns.value.length) return
  const temp = queryColumns.value[index]
  queryColumns.value[index] = queryColumns.value[newIndex] as unknown as BiReportManageConfig.ExtendedColumn & {expression: string}
  queryColumns.value[newIndex] = temp as unknown as BiReportManageConfig.ExtendedColumn & {expression: string}
}

// 移除筛选条件
const removeFilter = async (index: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该筛选条件吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  filterConditions.value.splice(index, 1)
}

// 显示添加排序条件对话框
const showAddOrderByDialog = () => {
  orderByCollapsedManual.value = false
  addOrderByForm.tableName = ''
  addOrderByForm.columnName = ''
  addOrderByForm.orderDirection = 'ASC'
  addOrderByDialogVisible.value = true
}

// 排序条件 - 表选择变化
const handleOrderByTableChange = () => {
  // 清空列选择
  addOrderByForm.columnName = ''
}

// 确认添加排序条件
const confirmAddOrderBy = () => {
  if (!addOrderByForm.tableName) {
    ElMessage.warning('请选择字段')
    return
  }
  if (!addOrderByForm.columnName) {
    ElMessage.warning('请选择字段')
    return
  }

  // 检查是否已存在
  const exists = orderByConditions.value.find(
    o => o.tableName === addOrderByForm.tableName && o.columnName === addOrderByForm.columnName
  )
  if (exists) {
    ElMessage.warning('该字段已添加排序条件')
    return
  }

  const table = selectedTables.value.find(t => t.tableName === addOrderByForm.tableName)
  const col = table?.columns.find(c => c.columnName === addOrderByForm.columnName)

  if (!table || !col) {
    ElMessage.warning('找不到字段信息')
    return
  }

  orderByConditions.value.push({
    tableName: table.tableName,
    columnName: col.columnName,
    columnComment: col.columnComment,
      fieldDesc: col.fieldDesc,
    expression: `${table.tableName}.${col.columnName}`,
    orderDirection: addOrderByForm.orderDirection,
    orderIndex: orderByConditions.value.length
  })

  addOrderByDialogVisible.value = false
}

// 移除排序条件
const removeOrderBy = async (index: number) => {
  try {
    await ElMessageBox.confirm('确定要删除该排序条件吗？', '提示', {
      confirmButtonText: '确定',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }
  orderByConditions.value.splice(index, 1)
  // 更新排序索引
  orderByConditions.value.forEach((item, i) => {
    item.orderIndex = i
  })
}

// 移动排序条件顺序
const moveOrderBy = (index: number, direction: number) => {
  const newIndex = index + direction
  if (newIndex < 0 || newIndex >= orderByConditions.value.length) return
  const temp = orderByConditions.value[index]
  orderByConditions.value[index] = orderByConditions.value[newIndex] as unknown as BiReportManageConfig.OrderBy
  orderByConditions.value[newIndex] = temp as unknown as BiReportManageConfig.OrderBy
  // 更新排序索引
  orderByConditions.value.forEach((item, i) => {
    item.orderIndex = i
  })
}

// 显示添加关联表对话框
const showAddTableDialog = () => {
  addTableForm.tableName = ''
  addTableForm.joinType = 'LEFT_JOIN'
  addTableForm.joinConditions = []
  joinTableColumnsData.value = []
  addTableDialogVisible.value = true
}

// 关联表选择变化时加载列信息
const handleJoinTableChange = async (tableName: string) => {
  joinTableColumnsData.value = []
  addTableForm.joinConditions = []
  if (!tableName) return

  const table = allTables.value.find(t => t.tableName === tableName)
  if (!table) return

  loadingJoinTableColumns.value = true
  try {
    const columns = await getBiReportTableColumns(table.tableName)
    joinTableColumnsData.value = columns
  } catch (error) {
    console.error('加载关联表列信息失败:', error)
    ElMessage.error('加载关联表列信息失败')
  } finally {
    loadingJoinTableColumns.value = false
  }
}

// 添加关联条件
const addJoinCondition = () => {
  addTableForm.joinConditions.push({
    leftColumn: '',
    operator: '=',
    rightColumn: ''
  })
}

// 移除关联条件
const removeJoinCondition = (index: number) => {
  addTableForm.joinConditions.splice(index, 1)
}

// 确认添加关联表
const confirmAddTable = async () => {
  if (!mainTable.value) {
    ElMessage.warning('请先选择主表')
    return
  }
  if (!addTableForm.tableName) {
    ElMessage.warning('请选择要关联的表')
    return
  }
  if (addTableForm.joinConditions.length === 0) {
    ElMessage.warning('请至少添加一个关联条件')
    return
  }

  const table = allTables.value.find(t => t.tableName === addTableForm.tableName)
  if (!table) return

  const count = selectedTables.value.filter(t => !t.isMain).length
  const alias = String.fromCharCode(66 + count) // B, C, D...

  const joinTableItem = {
    ...table,
    isMain: false,
    tableAlias: alias,
    columns: [],
    joinConfig: {
      joinType: addTableForm.joinType,
      leftTableName: mainTable.value!.tableName,
      rightTableName: table.tableName,
      joinConditions: addTableForm.joinConditions
    }
  }

  selectedTables.value.push(joinTableItem)
  expandedIds.value.push(joinTableItem.id)
  await loadTableColumns(joinTableItem)
  addTableDialogVisible.value = false
}

// 显示添加筛选条件对话框
const showAddFilterDialog = () => {
  filterCollapsedManual.value = false
  editingFilterIndex.value = null
  addFilterForm.tableName = selectedTables.value[0]?.tableName || ''
  addFilterForm.columnName = ''
  addFilterForm.operator = '='
  addFilterForm.valueType = 'param'
  addFilterForm.paramKey = ''
  addFilterForm.paramName = ''
  addFilterForm.paramType = 'STRING'
  addFilterForm.isRequired = false
  addFilterForm.constantValue = ''
  addFilterDialogVisible.value = true
}

// 显示编辑筛选条件对话框
const showEditFilterDialog = (
  row: BiReportManageConfig.Filter & { expression: string; valueType: 'param' | 'constant' },
  index: number
) => {
  editingFilterIndex.value = index
  addFilterForm.tableName = row.tableName
  addFilterForm.columnName = row.columnName
  addFilterForm.operator = row.operator
  addFilterForm.valueType = row.valueType
  addFilterForm.paramKey = row.paramKey || ''
  addFilterForm.paramName = row.paramName || ''
  addFilterForm.paramType = row.paramType || 'STRING'
  addFilterForm.isRequired = !!row.isRequired
  addFilterForm.constantValue = row.value || ''
  addFilterDialogVisible.value = true
}

// 筛选条件 - 表选择变化
const handleFilterTableChange = () => {
  addFilterForm.columnName = ''
}

// 筛选条件 - 列选择变化
const handleFilterColumnChange = () => {
  const table = selectedTables.value.find(t => t.tableName === addFilterForm.tableName)
  const col = table?.columns.find(c => c.columnName === addFilterForm.columnName)
  if (col) {
    addFilterForm.paramKey = col.columnName
    addFilterForm.paramName = col.columnComment || col.columnName
  }
}

// 确认添加筛选条件
const confirmAddFilter = () => {
  if (!addFilterForm.tableName) {
    ElMessage.warning('请选择表')
    return
  }
  if (!addFilterForm.columnName) {
    ElMessage.warning('请选择列')
    return
  }

  const table = selectedTables.value.find(t => t.tableName === addFilterForm.tableName)
  const col = table?.columns.find(c => c.columnName === addFilterForm.columnName)

  if (!table || !col) {
    ElMessage.warning('找不到列信息')
    return
  }

  const newFilter = {
    tableName: table.tableName,
    columnName: col.columnName,
    columnComment: col.columnComment,
    fieldDesc: col.fieldDesc,
    operator: addFilterForm.operator || '=',
    expression: `${table.tableName}.${col.columnName}`,
    valueType: addFilterForm.valueType,
    paramKey: addFilterForm.valueType === 'param' ? addFilterForm.paramKey : undefined,
    paramName: addFilterForm.paramName || col.columnComment || col.columnName,
    paramType: addFilterForm.valueType === 'param' ? addFilterForm.paramType : undefined,
    // 转换布尔值为 Integer (1/0)，后端用Integer接收
    isRequired: addFilterForm.valueType === 'param' ? addFilterForm.isRequired : false,
    value: addFilterForm.valueType === 'constant' ? addFilterForm.constantValue : undefined
  }

  if (editingFilterIndex.value !== null) {
    filterConditions.value[editingFilterIndex.value] = newFilter
  } else {
    filterConditions.value.push(newFilter)
  }

  addFilterDialogVisible.value = false
}

// 返回列表
const hasUnsavedDesigner = computed(() =>
  !!reportForm.reportName ||
  selectedTables.value.length > 0 ||
  queryColumns.value.length > 0 ||
  filterConditions.value.length > 0 ||
  orderByConditions.value.length > 0
)

const backToList = async () => {
  if (hasUnsavedDesigner.value) {
    try {
      await ElMessageBox.confirm('确定要关闭吗？未保存的修改将丢失。', '提示', {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        type: 'warning'
      })
    } catch {
      return
    }
  }
  showDesigner.value = false
  loadReportList()
}

// 重置设计器
const resetDesigner = () => {
  reportForm.code = ''
  reportForm.reportName = ''
  reportForm.reportType = 'TABLE'
  reportForm.description = ''
  reportForm.exportEnabled = false
  selectedTables.value = []
  expandedIds.value = []
  queryColumns.value = []
  filterConditions.value = []
  orderByConditions.value = []
  mainTableName.value = ''
  filterCollapsedManual.value = null
  orderByCollapsedManual.value = null
}

// 保存草稿
const handleSaveDraft = async () => {
  if (!reportFormRef.value) return

  try {
    await reportFormRef.value.validate()
  } catch {
    ElMessage.warning('请填写报表基本信息')
    return
  }

  // 编辑模式下，如果已有tableName则不需要重新选择主表
  // 新建模式下需要选择主表
  if (!isEditDesigner.value && selectedTables.value.length === 0) {
    ElMessage.warning('请选择主表')
    return
  }

  // 编辑模式下，确保mainTable存在
  const mainTbl = mainTable.value
  if (!mainTbl) {
    ElMessage.warning('主表信息未加载完成，请稍后重试')
    return
  }

  const queryFields: BiReportManageConfig.Field[] = queryColumns.value.map((col, index) => ({
    tableName: col.tableName,
    columnName: col.columnName,
    columnComment: col.columnComment,
      fieldDesc: col.fieldDesc,
    alias: col.alias,
    aggregation: col.aggregation,
    isDisplay: !!col.isDisplay,
    displayOrder: index,
    expression: col.expression,
    isGroupBy: !!col.isGroupBy
  }))

  const queryJoins: BiReportManageConfig.Join[] = selectedTables.value
    .filter(t => !t.isMain && t.joinConfig)
    .map(t => t.joinConfig!)

  // 提取参数化的筛选条件作为查询参数
  // 注意：isRequired 需要转换为数字类型 (1/0)，后端用Integer接收
  const queryParams = filterConditions.value
    .filter(f => f.valueType === 'param')
    .map(f => ({
      paramKey: f.paramKey,
      paramName: f.paramName,
      paramType: f.paramType,
      isRequired: f.isRequired,
      columnName: f.columnName,
      tableName: f.tableName,
      operator: f.operator
    }))

  // 筛选条件配置 - 存储为JSON格式，便于后端解析和前端展示
  // 注意：isRequired 需要转换为数字类型 (1/0)，后端用Integer接收
  const filterConfig = filterConditions.value.map(f => ({
    tableName: f.tableName,
    columnName: f.columnName,
    columnComment: f.columnComment,
    operator: f.operator,
    expression: f.expression,
    valueType: f.valueType,
    paramKey: f.paramKey,
    paramName: f.paramName,
    paramType: f.paramType,
    isRequired: f.isRequired,
    value: f.value
  }))

  // 构建分组条件 - 根据用户选择的分组字段生成
  const groupByFields = queryColumns.value
    .filter(col => col.isGroupBy)
    .map(col => col.expression)
  const queryGroupBy = groupByFields.length > 0 ? groupByFields.join(', ') : undefined

  // 构建排序条件 - 从排序条件数组生成 ORDER BY 子句
  let queryOrderBy: string | undefined
  if (orderByConditions.value.length > 0) {
    const orderByParts = orderByConditions.value
      .sort((a, b) => a.orderIndex - b.orderIndex)
      .map(o => `${o.expression} ${o.orderDirection}`)
    queryOrderBy = orderByParts.join(', ')
  }

  // 将排序条件也存储为JSON格式，便于前端编辑
  const orderByConfig = orderByConditions.value.length > 0 
    ? JSON.stringify(orderByConditions.value) 
    : undefined

  // 将筛选条件存储为JSON格式，便于后端解析
  const queryWhere = filterConditions.value.length > 0 ? JSON.stringify(filterConditions.value.map(f => ({
    ...f,
    isRequired: f.isRequired
  }))) : undefined

  const createData = {
    code: reportForm.code,
    reportName: reportForm.reportName,
    reportType: reportForm.reportType as ReportType,
    description: reportForm.description,
    dataTableName: mainTbl.entityName,
    tableName: mainTbl.tableName,
    queryFields: JSON.stringify(queryFields),
    queryJoins: JSON.stringify(queryJoins),
    queryWhere: queryWhere,
    queryGroupBy: queryGroupBy,
    queryOrderBy: queryOrderBy,
    queryParams: JSON.stringify(queryParams),
    filterConfig: JSON.stringify(filterConfig),
    displayConfig: orderByConfig, // 使用 displayConfig 存储排序条件JSON
    exportEnabled: reportForm.exportEnabled,
    status: 'DISABLED' as BiReportStatus // 草稿状态
  }

  try {
    if (isEditDesigner.value) {
      await updateBiReport(reportForm.code, createData)
    } else {
      await createBiReport(createData)
      isEditDesigner.value = true
    }
    ElMessage.success('保存成功')
  } catch (error) {
    console.error('保存失败:', error)
    ElMessage.error('操作失败')
  }
}

// 保存并发布
// 进入设计器（编辑模式）
const handleDesign = async (row: BiReportManageVo.Report) => {
  isEditDesigner.value = true
  resetDesigner()

  reportForm.code = row.code
  reportForm.reportName = row.reportName
  reportForm.reportType = row.reportType
  reportForm.description = row.description || ''
  reportForm.exportEnabled = row.exportEnabled

  await loadAllTables()

  // 根据 tableName 重建主表
  if (row.tableName) {
    const mainTableConfig = allTables.value.find(t => t.tableName === row.tableName)
    if (mainTableConfig) {
      const mainTableItem = {
        ...mainTableConfig,
        isMain: true,
        tableAlias: 'A',
        columns: []
      }
      selectedTables.value.push(mainTableItem)
      expandOnly(mainTableItem.id)

      // 加载主表列信息
      await loadTableColumns(mainTableItem)
      mainTableName.value = row.tableName
    }
  }

  // 解析已有配置
  if (row.queryFields) {
    try {
      const fields = JSON.parse(row.queryFields) as BiReportManageConfig.Field[]
      queryColumns.value = fields.map(f => ({
        ...f,
        tableAlias: f.expression?.split('.')[0] || 'A',
        isSelected: true,
        expression: f.expression || `A.${f.columnName}`,
        isGroupBy: !!(f as any).isGroupBy
      })) as unknown as Array<BiReportManageConfig.ExtendedColumn & {
        alias?: string
        aggregation?: string
        expression: string
      }>
      
      // 同步列的选中状态（遍历所有已选表）
      for (const field of fields) {
        for (const t of selectedTables.value) {
          const col = t.columns.find(c => c.columnName === field.columnName)
          if (col) {
            col.isSelected = true
          }
        }
      }
    } catch (e) {
      console.error('解析queryFields失败:', e)
    }
  }

  // 解析筛选条件
  if (row.filterConfig) {
    try {
      const filters = JSON.parse(row.filterConfig) as Array<BiReportManageConfig.Filter & {
        expression: string
        valueType: 'param' | 'constant'
      }>
      filterConditions.value = filters
    } catch (e) {
      console.error('解析filterConfig失败:', e)
    }
  }

  // 解析排序条件 - 从 displayConfig 中加载
  if (row.displayConfig) {
    try {
      const orderBys = JSON.parse(row.displayConfig) as BiReportManageConfig.OrderBy[]
      orderByConditions.value = orderBys
    } catch (e) {
      console.error('解析displayConfig失败:', e)
    }
  }

  // 解析关联表配置 - 从 queryJoins 中加载
  if (row.queryJoins) {
    try {
      const joins = JSON.parse(row.queryJoins) as BiReportManageConfig.Join[]
      for (let i = 0; i < joins.length; i++) {
        const join = joins[i]
        // 根据 rightTableName 找到关联表配置
        const joinTableConfig = allTables.value.find(t => t.tableName === join?.rightTableName)
        if (joinTableConfig) {
          const alias = String.fromCharCode(66 + i) // B, C, D...
          const joinTableItem = {
            ...joinTableConfig,
            isMain: false,
            tableAlias: alias,
            columns: [],
            joinConfig: join
          } as BiReportManageVo.DataSource & {
            isMain: boolean
            tableAlias: string
            columns: BiReportManageConfig.ExtendedColumn[]
            joinConfig?: BiReportManageConfig.Join
          }
          selectedTables.value.push(joinTableItem)
          // 加载关联表的列信息
          await loadTableColumns(joinTableItem)
          
          // 同步关联表列的选中状态
          const joinTableFields = queryColumns.value.filter(f => f.tableName === join?.rightTableName)
          for (const field of joinTableFields) {
            const col = joinTableItem.columns.find(c => c.columnName === field.columnName)
            if (col) {
              col.isSelected = true
            }
          }
        }
      }
    } catch (e) {
      console.error('解析queryJoins失败:', e)
    }
  }

  showDesigner.value = true
}

// 初始化
onMounted(() => {
  loadReportList()
  loadAllTables()
})
</script>

<style scoped lang="scss">
@use '@/styles/variables.scss' as *;
.bi-report-manage {
  height: 100%;
}

// 预览弹窗 - 查看地址
.preview-url {
  margin-bottom: 12px;
  font-size: 13px;
  color: var(--el-text-color-secondary);
  word-break: break-all;

  .preview-url-value {
    color: var(--el-text-color-regular);
  }
}

// 弹窗双层滚动容器
.dialog-scroll-outer {
  max-height: 70vh;
  overflow: hidden;
}

.dialog-scroll-inner {
  max-height: 70vh;
  overflow-y: auto;
  margin-right: -17px;
  padding-right: 17px;
}

.list-view {
  // 搜索表单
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

      .el-input,
      .el-select {
        width: 180px;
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

  // ============================================
  // 移动端卡片列表样式
  // ============================================
  .mobile-card-list {
    display: flex;
    flex-direction: column;
    gap: 12px;
    padding: 0 12px;

    .loading-wrapper {
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      padding: 40px 0;
      color: var(--el-text-color-secondary);

      .el-icon {
        font-size: 32px;
        margin-bottom: 8px;
      }
    }
  }

  .mobile-card {
    .card-header {
      margin-bottom: 12px;

      .card-title-row {
        display: flex;
        justify-content: space-between;
        align-items: center;
      }

      .card-title {
        font-weight: 600;
        font-size: 16px;
        color: var(--el-text-color-primary);
        overflow: hidden;
        text-overflow: ellipsis;
        white-space: nowrap;
        flex: 1;
        margin-right: 8px;
      }
    }

    .card-body {
      .card-row {
        display: flex;
        margin-bottom: 8px;
        font-size: 14px;
        line-height: 1.5;

        .label {
          color: var(--el-text-color-secondary);
          min-width: 80px;
          flex-shrink: 0;
        }

        .value {
          color: var(--el-text-color-primary);
          flex: 1;
          word-break: break-all;
        }
      }
    }

    .card-footer {
      display: flex;
      justify-content: flex-end;
      gap: 8px;
      margin-top: 12px;
      padding-top: 12px;
      border-top: 1px solid var(--el-border-color-lighter);
    }
  }

  // 移动端分页
  .mobile-pagination {
    display: flex;
    flex-direction: column;
    align-items: center;
    gap: 8px;
    padding: 16px 0;

    .total-info {
      font-size: 12px;
      color: var(--el-text-color-secondary);
    }
  }

  // ============================================
  // 响应式断点样式
  // ============================================
  @media screen and (max-width: 768px) {
    padding: 12px;
    padding-bottom: 80px;

    .search-card {
      margin-bottom: 12px;

      :deep(.el-card__body) {
        padding: 12px;
      }
    }

    .search-form {
      .search-form-items {
        width: 100%;
      }

      .search-item {
        width: 100%;

        .el-input,
        .el-select {
          flex: 1;
          width: auto;
        }
      }

      .search-form-actions {
        width: 100%;
      }
    }

    // 隐藏PC端表格卡片
    .table-card {
      display: none;
    }

    // 移动端卡片列表统一样式
    .mobile-card-list {
      padding: 0;
      padding-bottom: 16px;

      .mobile-card {
        margin-bottom: 12px;
      }
    }

    // 移动端分页固定在底部
    .mobile-pagination {
      position: fixed;
      bottom: 0;
      left: 0;
      right: 0;
      background: var(--el-color-white);
      padding: 12px 16px;
      box-shadow: 0 -2px 8px rgba(0, 0, 0, 0.1);
      z-index: 100;
      display: flex;
      flex-direction: row;
      justify-content: space-between;
      align-items: center;

      .total-info {
        font-size: 12px;
        color: var(--el-text-color-secondary);
      }
    }
  }

  @media screen and (min-width: 769px) {
    // 隐藏移动端卡片列表
    .mobile-card-list {
      display: none;
    }
  }
}

.designer-view {
  height: 100%;

  .designer-card {
    height: 100%;
    display: flex;
    flex-direction: column;

    :deep(.el-card__body) {
      flex: 1;
      display: flex;
      flex-direction: column;
      overflow-y: auto;
      overflow-x: hidden;
      padding: 16px;
    }

    .designer-header {
      display: flex;
      justify-content: space-between;
      align-items: center;
      margin-bottom: 16px;

      .header-left {
        display: flex;
        align-items: center;
        gap: 10px;

        .title {
          font-size: 16px;
          font-weight: 600;
        }
      }

      .header-actions {
        display: flex;
        gap: 10px;
      }
    }

    .basic-info-section {
      margin-bottom: 16px;
      padding-bottom: 16px;
      border-bottom: 1px solid var(--el-border-color-light);
    }

    .designer-body {
      flex: 1;
      display: flex;
      gap: 16px;
      overflow: visible;
    }
  }
}

.left-panel {
  width: 320px;
  flex-shrink: 0;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  display: flex;
  flex-direction: column;

  .main-table-select {
    display: flex;
    align-items: center;
    gap: 8px;
    margin-bottom: 8px;

    .label {
      flex-shrink: 0;
      font-size: 14px;
      color: var(--el-text-color-secondary);
    }
  }

  .panel-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    border-bottom: 1px solid var(--el-border-color-light);
    background: var(--el-fill-color-light);

    .panel-title {
      font-size: 14px;
      font-weight: 600;
    }
  }

  .panel-content {
    flex: 1;
    overflow-y: auto;
    padding: 8px;
  }

  .loading-wrapper {
    display: flex;
    align-items: center;
    justify-content: center;
    padding: 20px;
    color: var(--el-text-color-secondary);
    gap: 8px;
  }
}

.table-item {
  border-radius: 6px;
  margin-bottom: 8px;
  border: 1px solid var(--el-border-color-light);
  background: var(--el-bg-color);
  transition: all 0.3s;

  &.selected {
    border-color: var(--el-color-primary);

    .table-header {
      background: var(--el-color-primary-light-9);
    }
  }

  &.active {
    border-color: var(--el-color-primary);
    box-shadow: 0 0 6px rgba($primary-color, 0.3);
  }

  &.available {
    padding: 10px 12px;
    cursor: pointer;
    display: flex;
    align-items: center;
    gap: 8px;

    &:hover {
      background: var(--el-fill-color-light);
    }

    .table-name {
      font-weight: 500;
    }

    .table-comment {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }
  }

  .table-header {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 10px 12px;
    cursor: pointer;

    .main-icon {
      color: var(--el-color-warning);
    }

    .table-name {
      font-weight: 500;
    }

    .table-comment {
      flex: 1;
      color: var(--el-text-color-secondary);
      font-size: 12px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .remove-btn {
      opacity: 0;
      transition: opacity 0.3s;
    }

    &:hover .remove-btn {
      opacity: 1;
    }
  }

  .column-list {
    border-top: 1px solid var(--el-border-color-light);
    max-height: 200px;
    overflow-y: auto;
  }

  .column-item {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 8px 12px;
    cursor: pointer;
    border-bottom: 1px solid var(--el-border-color-lighter);
    transition: background 0.2s;

    &:last-child {
      border-bottom: none;
    }

    &:hover {
      background: var(--el-fill-color-light);
    }

    &.selected {
      background: var(--el-color-primary-light-9);

      .check-icon {
        color: var(--el-color-primary);
      }
    }

    .check-icon {
      font-size: 14px;
    }

    .column-name {
      font-size: 13px;
      font-family: monospace;
    }

    .column-comment {
      flex: 1;
      color: var(--el-text-color-secondary);
      font-size: 12px;
      overflow: hidden;
      text-overflow: ellipsis;
      white-space: nowrap;
    }

    .column-expression {
      font-size: 11px;
      color: var(--el-color-success);
      font-family: monospace;
      background: var(--el-color-success-light-9);
      padding: 2px 6px;
      border-radius: 3px;
    }
  }
}

.add-table-btn {
  padding: 8px;
  text-align: center;
}

.right-panel {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow: visible;
}

.filter-section,
.order-by-section,
.query-columns-section {
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  display: flex;
  flex-direction: column;
  overflow: visible;

  .section-header {
    display: flex;
    justify-content: space-between;
    align-items: center;
    padding: 12px 16px;
    border-bottom: 1px solid var(--el-border-color-light);
    background: var(--el-fill-color-light);
    border-radius: 8px 8px 0 0;

    .section-title {
      font-size: 14px;
      font-weight: 600;
    }

    .column-count {
      color: var(--el-text-color-secondary);
      font-size: 12px;
    }

    .section-toggle {
      display: inline-flex;
      align-items: center;
      gap: 6px;
      cursor: pointer;
      user-select: none;
    }

    .collapse-caret {
      transition: transform 0.2s ease;

      &.is-collapsed {
        transform: rotate(-90deg);
      }
    }

    .section-badge {
      display: inline-flex;
      align-items: center;
      justify-content: center;
      min-width: 18px;
      height: 18px;
      padding: 0 6px;
      border-radius: 9px;
      background: var(--el-color-primary-light-9);
      color: var(--el-color-primary);
      font-size: 12px;
      font-weight: 500;
    }
  }

  .section-content {
    flex: 1;
    overflow: visible;
    padding: 12px;
  }
}

.filter-section {
  min-height: 180px;
  flex: 0 0 auto;

  &.is-collapsed {
    min-height: 0;

    .section-header {
      border-bottom: none;
      border-radius: 8px;
    }
  }
}

.order-by-section {
  min-height: 140px;
  flex: 0 0 auto;

  &.is-collapsed {
    min-height: 0;

    .section-header {
      border-bottom: none;
      border-radius: 8px;
    }
  }
}

.query-columns-section {
  flex: 1 1 auto;
}

.order-index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  background: var(--el-color-primary);
  color: var(--el-color-white);
  border-radius: 50%;
  font-size: 12px;
  font-weight: 600;
}

.filter-expression {
  font-family: monospace;
  color: var(--el-color-primary);
  margin-right: 8px;
}

.filter-comment {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.param-config {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
}

.field-expression {
  font-family: monospace;
  color: var(--el-color-success);
  background: var(--el-color-success-light-9);
  padding: 2px 6px;
  border-radius: 3px;
}

.join-conditions {
  .condition-row {
    display: flex;
    gap: 8px;
    align-items: center;
    margin-bottom: 10px;
  }
}

.param-config-row {
  display: flex;
  gap: 8px;
  align-items: center;
  flex-wrap: wrap;
}

.statistics-content {
  min-height: 200px;
}

.history-toolbar {
  display: flex;
  gap: 12px;
  margin-bottom: 12px;
}

.history-pagination {
  margin-top: 12px;
  justify-content: flex-end;
}

.statistics-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(140px, 1fr));
  gap: 16px;
}

.stat-card {
  text-align: center;
  padding: 20px 12px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  background: var(--el-fill-color-lighter);

  .stat-label {
    font-size: 13px;
    color: var(--el-text-color-secondary);
    margin-bottom: 8px;
  }

  .stat-value {
    font-size: 24px;
    font-weight: 700;
    color: var(--el-text-color-primary);

    &.success {
      color: var(--el-color-success);
    }

    &.danger {
      color: var(--el-color-danger);
    }
  }
}

@media (max-width: 1200px) {
  .designer-body {
    flex-direction: column;
  }

  .left-panel {
    width: 100%;
    max-height: 300px;
  }
}
</style>
