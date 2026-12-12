import dayjs from 'dayjs'

import type { AiOverall, ApplicationState } from '@/types/api'

/** 状态标签配色（spec/04-state-machine.md 的 11 态）。文案一律用后端下发的 stateText */
const STATE_COLORS: Record<ApplicationState, string> = {
  SUBMITTED: 'blue',
  AI_DONE: 'cyan',
  TEACHER_PENDING: 'geekblue',
  TEACHER_PASSED: 'purple',
  REJECTED: 'red',
  COLLEGE_PENDING: 'geekblue',
  COLLEGE_PASSED: 'purple',
  SEMESTER_LOCKED: 'orange',
  STUDENT_AFFAIRS_PENDING: 'geekblue',
  FINAL_APPROVED: 'green',
  FINAL_REJECTED: 'red',
}

export function stateColor(state: ApplicationState): string {
  return STATE_COLORS[state] ?? 'default'
}

/**
 * 状态筛选下拉文案，与后端 ApplicationStateEnum.label() 对齐。
 * 卡片/详情上的状态一律用后端下发的 stateText；此处仅用于「筛选条件」这一前端自建的字典。
 */
export const STATE_LABELS: Record<ApplicationState, string> = {
  SUBMITTED: 'AI 审核中',
  AI_DONE: 'AI 审核完成',
  TEACHER_PENDING: '班主任审核中',
  TEACHER_PASSED: '班主任已通过',
  REJECTED: '已驳回',
  COLLEGE_PENDING: '学院审核中',
  COLLEGE_PASSED: '学院已通过',
  SEMESTER_LOCKED: '学期已锁定',
  STUDENT_AFFAIRS_PENDING: '学生处审核中',
  FINAL_APPROVED: '已认定',
  FINAL_REJECTED: '最终未通过',
}

export const STATE_FILTER_OPTIONS = (Object.keys(STATE_LABELS) as ApplicationState[]).map(
  (value) => ({ value, label: STATE_LABELS[value] }),
)

/** AI 结论配色：正常绿色 / 异常红色（SPEC 5.1.4、01-architecture 决策 4） */
export function aiColor(overall?: AiOverall | null): string {
  switch (overall) {
    case 'NORMAL':
      return 'green'
    case 'ANOMALY':
      return 'red'
    case 'SYSTEM_ERROR':
      return 'orange'
    default:
      return 'default'
  }
}

/** 卡片进度条的五个环节（§4-state-machine 的正向主干） */
export const PHASE_LABELS = ['提交申报', 'AI 审核', '班主任审核', '学院审核', '学生处认定'] as const

/** 已驳回：链路中断，不参与正向进度（卡片改显示驳回原因） */
export function isRejected(state: ApplicationState): boolean {
  return state === 'REJECTED' || state === 'FINAL_REJECTED'
}

/**
 * 当前所处环节的下标（该环节「进行中」，其之前的环节已完成）。
 * 取 5 表示五个环节全部走完（已认定）。
 */
const CURRENT_STEP: Record<ApplicationState, number> = {
  SUBMITTED: 1, // 已提交，等 AI
  AI_DONE: 2, // AI 完成，等班主任
  TEACHER_PENDING: 2,
  TEACHER_PASSED: 3,
  COLLEGE_PENDING: 3,
  COLLEGE_PASSED: 4,
  SEMESTER_LOCKED: 4,
  STUDENT_AFFAIRS_PENDING: 4,
  FINAL_APPROVED: 5,
  FINAL_REJECTED: 5,
  REJECTED: 0,
}

export function currentStep(state: ApplicationState): number {
  return CURRENT_STEP[state] ?? 0
}

/** 环节状态：已走过 / 进行中 / 未开始 */
export function stepClass(state: ApplicationState, index: number): 'is-done' | 'is-current' | 'is-todo' {
  const current = currentStep(state)
  if (index < current) {
    return 'is-done'
  }
  return index === current ? 'is-current' : 'is-todo'
}

/** 学分展示：保留两位小数，去掉多余的 .00 之外的空位 */
export function formatCredit(value?: number | null): string {
  return value === null || value === undefined ? '—' : value.toFixed(2)
}

/** 时间戳展示：LocalDateTime 按 ISO 下发，前端统一收敛成「YYYY-MM-DD HH:mm」 */
export function formatDateTime(value?: string | null): string {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—'
}

