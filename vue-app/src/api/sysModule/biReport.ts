import { get, post, put, del } from '@/utils/request'
import type {
  BiReportManageVo,
  BiReportViewVo,
  BiReportHistoryVo,
  BiReportManageDto,
  BiReportViewDto,
  BiReportQueryParams,
  PageResult
} from '@/types/sysModule/biReport'

/**
 * 分页查询报表
 * @param params 查询参数
 */
export function getBiReportPage(
  params: BiReportQueryParams
): Promise<PageResult<BiReportManageVo.Report>> {
  return get<PageResult<BiReportManageVo.Report>>('/bi-report', { params })
}

/**
 * 根据报表编码获取报表
 * @param code 报表编码
 */
export function getBiReportByCode(code: string): Promise<BiReportViewVo.Report> {
  return get<BiReportViewVo.Report>(`/bi-report/code/${code}`)
}

/**
 * 创建报表（返回报表编码）
 * @param request 创建请求
 */
export function createBiReport(request: BiReportManageDto.Save): Promise<string> {
  return post<string>('/bi-report', request)
}

/**
 * 更新报表
 * @param code 报表编码
 * @param request 更新请求
 */
export function updateBiReport(
  code: string,
  request: BiReportManageDto.Save
): Promise<string> {
  return put<string>(`/bi-report/code/${code}`, request)
}

/**
 * 删除报表
 * @param code 报表编码
 */
export function deleteBiReport(code: string): Promise<string> {
  return del<string>(`/bi-report/code/${code}`)
}

/**
 * 复制报表（返回新报表编码）
 * @param code 报表编码
 * @param newReportCode 新报表编码
 * @param newReportName 新报表名称
 */
export function copyBiReport(
  code: string,
  newReportCode: string,
  newReportName: string
): Promise<string> {
  return post<string>(`/bi-report/code/${code}/copy`, null, {
    params: { newReportCode, newReportName }
  })
}

/**
 * 切换报表状态
 * @param code 报表编码
 * @param status 状态: ENABLED-启用, DISABLED-禁用
 */
export function toggleBiReportStatus(code: string, status: string): Promise<string> {
  return put<string>(`/bi-report/code/${code}/status`, null, {
    params: { status }
  })
}

/**
 * 执行报表查询
 * @param executeParams 执行参数
 */
export function executeBiReport(
  executeParams: BiReportViewDto.Execute
): Promise<BiReportViewVo.ExecuteResult> {
  return post<BiReportViewVo.ExecuteResult>('/bi-report/execute', executeParams)
}

/**
 * 获取报表统计信息
 * @param code 报表编码
 */
export function getBiReportStatistics(code: string): Promise<BiReportManageVo.Statistics> {
  return get<BiReportManageVo.Statistics>(`/bi-report/code/${code}/statistics`)
}

/**
 * 分页查询报表查看记录（谁、何时、参数、IP）
 * @param code 报表编码
 * @param params 查询参数
 */
export function getBiReportHistory(
  code: string,
  params: {
    pageNum?: number
    pageSize?: number
    start?: string
    end?: string
    isExport?: boolean
  }
): Promise<BiReportHistoryVo.Page> {
  return get<BiReportHistoryVo.Page>(`/bi-report/code/${code}/history`, { params })
}

/**
 * 记录报表导出历史
 * @param code 报表编码
 * @param rows 导出行数
 * @param format 导出格式
 */
export function recordBiReportExport(code: string, rows: number, format = 'EXCEL'): Promise<void> {
  return post<void>(`/bi-report/code/${code}/export-log?rows=${rows}&format=${format}`)
}

/**
 * 获取所有可用的数据源（去重后的实体列表）
 */
export function getBiReportDataSources(): Promise<BiReportManageVo.DataSource[]> {
  return get<BiReportManageVo.DataSource[]>('/bi-report/data-sources')
}

/**
 * 获取指定数据表的列元数据
 * @param tableName 表名
 */
export function getBiReportTableColumns(tableName: string): Promise<BiReportManageVo.TableColumn[]> {
  return get<BiReportManageVo.TableColumn[]>(`/bi-report/data-sources/${tableName}/columns`)
}
