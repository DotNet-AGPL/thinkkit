/**
 * 单据状态（审批生命周期，与后端 BillStatusEnum 一一对应）
 *
 * 与业务状态（如订单「待支付/已支付」）是两个维度：
 * billStatus 管审批流转，页面自己的 status 管业务含义。
 *
 * 硬约定：
 * - 有效性判断只认 ARCHIVED（不要写 != 'DRAFT'）
 * - 关联引用只允许选 ARCHIVED 的单据
 * - 只有 DRAFT 可编辑
 */
export type BillStatus = 'DRAFT' | 'IN_APPROVAL' | 'ARCHIVED' | 'CLOSED'

export type BillStatusTagType = 'info' | 'warning' | 'success' | 'danger'

export interface BillStatusMeta {
  label: string
  tag: BillStatusTagType
}

export const BillStatusMap: Record<BillStatus, BillStatusMeta> = {
  DRAFT: { label: '待提交', tag: 'info' },
  IN_APPROVAL: { label: '审批中', tag: 'warning' },
  ARCHIVED: { label: '已归档', tag: 'success' },
  CLOSED: { label: '已关闭', tag: 'danger' }
}

/** 筛选下拉选项（顺序即流转顺序） */
export const BILL_STATUS_OPTIONS: Array<{ value: BillStatus; label: string }> = (
  Object.keys(BillStatusMap) as BillStatus[]
).map((value) => ({ value, label: BillStatusMap[value].label }))

/** 是否可编辑（仅待提交） */
export function isBillEditable(status?: BillStatus | null): boolean {
  return status === 'DRAFT'
}

/** 是否已生效（仅已归档） */
export function isBillEffective(status?: BillStatus | null): boolean {
  return status === 'ARCHIVED'
}

/** 是否终态（已归档 / 已关闭） */
export function isBillTerminal(status?: BillStatus | null): boolean {
  return status === 'ARCHIVED' || status === 'CLOSED'
}
