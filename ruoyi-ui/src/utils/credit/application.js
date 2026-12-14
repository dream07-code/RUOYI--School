import dayjs from 'dayjs'

/** Element Plus Tag 类型映射（与原 AntD 11 态配色一致） */
const STATE_TAG_TYPES = {
  SUBMITTED: 'primary',
  AI_DONE: 'primary',
  TEACHER_PENDING: 'primary',
  TEACHER_PASSED: 'primary',
  REJECTED: 'danger',
  COLLEGE_PENDING: 'primary',
  COLLEGE_PASSED: 'primary',
  SEMESTER_LOCKED: 'warning',
  STUDENT_AFFAIRS_PENDING: 'primary',
  FINAL_APPROVED: 'success',
  FINAL_REJECTED: 'danger',
}

export function stateTagType(state) {
  return STATE_TAG_TYPES[state] ?? 'info'
}

export const stateColor = stateTagType

export const STATE_LABELS = {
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

export const STATE_FILTER_OPTIONS = Object.keys(STATE_LABELS).map((value) => ({
  value,
  label: STATE_LABELS[value],
}))

export function aiTagType(overall) {
  switch (overall) {
    case 'NORMAL':
      return 'success'
    case 'ANOMALY':
      return 'danger'
    case 'SYSTEM_ERROR':
      return 'warning'
    default:
      return 'info'
  }
}

export const aiColor = aiTagType

export const PHASE_LABELS = ['提交申报', 'AI 审核', '班主任审核', '学院审核', '学生处认定']

export function isRejected(state) {
  return state === 'REJECTED' || state === 'FINAL_REJECTED'
}

const CURRENT_STEP = {
  SUBMITTED: 1,
  AI_DONE: 2,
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

export function currentStep(state) {
  return CURRENT_STEP[state] ?? 0
}

export function stepClass(state, index) {
  const current = currentStep(state)
  if (index < current) {
    return 'is-done'
  }
  return index === current ? 'is-current' : 'is-todo'
}

export function formatCredit(value) {
  return value === null || value === undefined ? '—' : Number(value).toFixed(2)
}

export function formatDateTime(value) {
  return value ? dayjs(value).format('YYYY-MM-DD HH:mm') : '—'
}
