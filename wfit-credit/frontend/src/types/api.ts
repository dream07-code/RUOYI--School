/** 五大角色，与 user.role 枚举一致（SPEC.md 3.1） */
export type Role =
  | 'STUDENT'
  | 'TEACHER'
  | 'COLLEGE_ADMIN'
  | 'STUDENT_AFFAIRS_ADMIN'
  | 'SYSTEM_ADMIN'

/** 统一响应包裹（spec/03-api.md §1.1） */
export interface ApiResult<T> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  list: T[]
  total: number
  page: number
  size: number
}

/** 档案摘要：学生带班级/学院，教师带负责班级 */
export interface Profile {
  studentNo?: string
  major?: string
  classId?: number
  collegeId?: number
  teacherNo?: string
  classIds?: number[]
}

export interface LoginPayload {
  account: string
  password: string
}

export interface LoginResult {
  token: string
  role: Role
  mustChangePassword: boolean
  profile?: Profile
}

export interface CurrentUser {
  id: number
  account: string
  name: string
  role: Role
  mustChangePassword: boolean
  profile?: Profile
}

/** 学院（spec/03-api.md 2.2） */
export interface College {
  id: number
  name: string
}

/** 班级；teacherId 对应 teacher.id，非 user.id（spec/02-database.md §2） */
export interface SchoolClass {
  id: number
  collegeId: number
  collegeName?: string | null
  name: string
  grade: string
  teacherId?: number | null
  teacherName?: string | null
  studentCount?: number | null
}

export interface Teacher {
  id: number
  userId: number
  teacherNo: string
  name: string
  classCount: number
}

/** 学生基础信息导入后锁定，无修改入口（SPEC 5.1.1） */
export interface Student {
  id: number
  studentNo: string
  name: string
  collegeId: number
  collegeName?: string | null
  major: string
  classId: number
  className?: string | null
  grade?: string | null
  totalCredit: number
  recognizedCount: number
}

export interface StudentClassOption {
  id: number
  collegeId: number
  name: string
  grade: string
}

export interface StudentCreditDetail {
  totalCredit: number
  items: StudentCreditItem[]
}

export interface StudentCreditItem {
  id: number
  semesterName?: string | null
  competitionName: string
  competitionLevel?: string | null
  awardLevel?: string | null
  position?: string | null
  awardTime: string
  finalCredit?: number | null
  directGrant?: boolean
}

export interface CreditGrantPreviewRow {
  rowNumber: number
  studentNo: string
  studentName?: string
  collegeName?: string
  credit?: number
  error?: string
}

export interface CreditGrantPreview {
  batchId?: string
  semesterName: string
  rows: CreditGrantPreviewRow[]
  totalCredit: number
}

export interface CreditGrantReceipt {
  studentCount: number
  totalCredit: number
}

/** 导入行级错误；code 仅在越权等契约错误时下发（如 40303） */
export interface ImportRowError {
  row: number
  key: string
  message: string
  code?: number | null
}

/** 批量导入结果（成功 N / 失败 M + 行级错误明细） */
export interface ImportResult {
  total: number
  success: number
  failed: number
  errors: ImportRowError[]
}

export interface CollegePayload {
  name: string
}

export interface ClassPayload {
  collegeId: number
  name: string
  grade: string
  teacherId?: number | null
}

export interface TeacherPayload {
  teacherNo: string
  name: string
}

export interface TeacherQuery {
  page?: number
  size?: number
  keyword?: string
}

export interface StudentQuery {
  page?: number
  size?: number
  collegeId?: number
  classId?: number
  semesterId?: number
  creditAscending?: boolean
  grade?: string
  studentNo?: string
  name?: string
  major?: string
}

/** 启用/停用（逻辑停用，不做物理删除） */
export type CatalogStatus = 'ACTIVE' | 'DISABLED'

/** 竞赛目录（SPEC.md 7.1 Competition；级别为附件4 原样 A1~B2） */
export interface Competition {
  id: number
  name: string
  /** 中文取值：创新创业竞赛 / 专业学科竞赛 */
  type: string
  level: string
  org?: string | null
  /** 是否全国竞赛排行榜/绩效考核赛事（附件4 带 * 标注） */
  isKey: boolean
  status: CatalogStatus
}

/** 下拉选项（spec/03-api.md §1.3）；value 与 label 相同表示取值即字面量 */
export interface Option {
  value: string
  label: string
}

export type ApplicationCategory = 'TRAINING' | 'COMPETITION'

export type CreditRuleGroup = 'TRAINING' | 'DESIGNATED_COMPETITION' | 'OTHER_COMPETITION'

export interface ApplicationCreditRule {
  group: CreditRuleGroup
  level: string
  awardLevel: string
  baseCredit: number
}

export interface ApplicationScoringOptions {
  competitions: { name: string; group: CreditRuleGroup }[]
  rules: ApplicationCreditRule[]
}

export interface CompetitionPayload {
  name: string
  type: string
  level: string
  org?: string | null
  isKey?: boolean
}

export interface CompetitionQuery {
  page?: number
  size?: number
  type?: string
  level?: string
  keyword?: string
  status?: CatalogStatus
}

/** 申报通道开/关（SPEC.md 5.7） */
export type ChannelStatus = 'OPEN' | 'CLOSED'

/** 学期状态流转：ACTIVE →（学院确认锁定）LOCKED →（归档）ARCHIVED */
export type SemesterStatus = 'ACTIVE' | 'LOCKED' | 'ARCHIVED'

/**
 * 学期（SPEC.md 5.7 / spec/02-database.md §2）。
 * current：覆盖当天；writable：当前时间可申报（ACTIVE + 通道 OPEN + 在周期内）。
 */
export interface Semester {
  id: number
  name: string
  startDate: string
  endDate: string
  awardStartDate: string
  awardEndDate: string
  channelStatus: ChannelStatus
  status: SemesterStatus
  current: boolean
  writable: boolean
}

export interface SemesterPayload {
  name: string
  startDate: string
  endDate: string
}

/** 操作日志（SPEC.md 7.1 OperationLog） */
export interface OperationLog {
  id: number
  operatorId?: number | null
  operatorAccount?: string | null
  role?: string | null
  action: string
  targetType?: string | null
  targetId?: number | null
  detail?: string | null
  ip?: string | null
  createdAt: string
}

/** 申报状态机 11 态（spec/04-state-machine.md） */
export type ApplicationState =
  | 'SUBMITTED'
  | 'AI_DONE'
  | 'TEACHER_PENDING'
  | 'TEACHER_PASSED'
  | 'REJECTED'
  | 'COLLEGE_PENDING'
  | 'COLLEGE_PASSED'
  | 'SEMESTER_LOCKED'
  | 'STUDENT_AFFAIRS_PENDING'
  | 'FINAL_APPROVED'
  | 'FINAL_REJECTED'

/** AI 审核结论（01-architecture 决策 4：英文枚举码 + 中文文案） */
export type AiOverall = 'NORMAL' | 'ANOMALY' | 'SYSTEM_ERROR'

/** 我的申报概览（GET /api/applications/my/summary） */
export interface ApplicationSummary {
  total: number
  inProgress: number
  approved: number
  rejected: number
  totalCredit: number
  directCredit: number
}

/** 申报记录（列表项与详情头部，spec/03-api.md 2.3） */
export interface Application {
  id: number
  semesterId: number
  semesterName?: string | null
  projectCategory: ApplicationCategory
  competitionType: string
  competitionName: string
  competitionEdition?: string | null
  competitionLevel: string
  awardLevel: string
  position: string
  awardTime: string
  certificateNo?: string | null
  creditSnapshot?: number | null
  finalCredit?: number | null
  state: ApplicationState
  /** 后端下发的中文状态文案，前端不重复映射 */
  stateText: string
  aiOverall?: AiOverall | null
  aiOverallText?: string | null
  aiReasons?: string | null
  /** 最近一次驳回备注（学生端卡片直接展示「为什么被驳回」） */
  rejectRemark?: string | null
  attachmentCount: number
  /** 当前状态 + 学期可写时才为 true；判定权在后端 */
  editable: boolean
  createdAt: string
  updatedAt: string
}

interface CompetitionLevelEvidence {
  level: string
  evidence: string
}

export interface AiResult {
  overall: AiOverall
  overallText: string
  reasons?: string | null
  dimensions?: (Record<string, unknown> & {
    structured?: { provider?: string; available?: boolean }
    competitionLevelCheck?: {
      visual?: CompetitionLevelEvidence
      ocr?: CompetitionLevelEvidence
    }
  }) | null
  createdAt: string
}

/**
 * 申报人归属摘要（spec/05-permission.md 的 CLASS / COLLEGE 数据范围对应的展示维度）。
 * 审核角色读详情时要看「这是谁、哪个班、哪个学院」。
 */
export interface Applicant {
  studentId: number
  studentNo: string
  studentName?: string | null
  classId?: number | null
  className?: string | null
  collegeId?: number | null
  collegeName?: string | null
}

/** 审核留痕（spec/02-database.md §10 audit_record） */
export interface AuditRecord {
  id: number
  stage: string
  stageText: string
  action: string
  actionText: string
  remark?: string | null
  auditorName?: string | null
  overrideTargetId?: number | null
  createdAt: string
}

/** 申报详情（GET /api/applications/{id}） */
export interface ApplicationDetail {
  application: Application
  applicant?: Applicant | null
  attachmentUrls: string[]
  resubmitRemark?: string | null
  semester?: Semester | null
  aiResult?: AiResult | null
  audits: AuditRecord[]
}

/** 审核队列行（spec/03-api.md 2.5）：在申报字段之上补申报人归属与附件数 */
export interface AuditQueueItem {
  id: number
  studentId: number
  studentNo: string
  studentName?: string | null
  classId?: number | null
  className?: string | null
  collegeId?: number | null
  collegeName?: string | null
  semesterId?: number | null
  semesterName?: string | null
  competitionType: string
  competitionName: string
  competitionLevel: string
  awardLevel: string
  position: string
  awardTime: string
  certificateNo?: string | null
  finalCredit?: number | null
  state: ApplicationState
  stateText?: string | null
  aiOverall?: AiOverall | null
  aiOverallText?: string | null
  aiReasons?: string | null
  attachmentCount: number
  submittedAt: string
  updatedAt: string
}

export interface AuditQueueQuery {
  page?: number
  size?: number
  /** 省略 = 该层级待审核态；ALL = 不限（回看历史） */
  state?: ApplicationState | 'ALL' | ''
  aiOverall?: AiOverall | 'ALL' | ''
  semesterId?: number
  keyword?: string
  /** 以下为学院端专有筛选（SPEC 5.3），班主任队列不传 */
  classId?: number
  grade?: string
  competitionType?: string
  /** 学院筛选（学生处端按学院查看，SPEC 5.4） */
  collegeId?: number
  /** 只保留「AI 异常 / 系统异常 或 已驳回」的问题数据（异常专项页） */
  abnormalOnly?: boolean
}

/**
 * 审核统计面板。学院端（`/college/stats`，SPEC 5.3）与学生处端（`/affairs/stats`，SPEC 5.4）
 * 同一形状，差别只是口径范围（本院 / 全校）与「哪一级的结论」。
 */
export interface AuditStats {
  total: number
  aiAnomaly: number
  /** 待本级审核（学院 = COLLEGE_PENDING，学生处 = STUDENT_AFFAIRS_PENDING） */
  pending: number
  /** 已审核 = passed + rejected */
  reviewed: number
  passed: number
  rejected: number
}

/** 各班级审核完成进度（GET /api/audits/college/progress，SPEC 5.3） */
export interface ClassProgress {
  classId: number
  className: string
  grade: string
  total: number
  pending: number
  reviewed: number
  passed: number
  rejected: number
  /** 完成率（已审核 / 总数，百分数，保留一位小数） */
  percent: number
}

export type AuditAction = 'PASS' | 'REJECT'

export interface AuditBatchPayload {
  action: AuditAction
  ids: number[]
  remark?: string
}

/** 逐条隔离的批量结果：失败项带 id 与后端错误码（如 40303 越权 / 40904 状态不符） */
export interface BatchFailure {
  id: number
  code: number
  message: string
}

export interface BatchResult {
  succeeded: number
  failed: BatchFailure[]
}

export interface ApplicationPayload {
  semesterId?: number
  projectCategory: ApplicationCategory
  competitionName: string
  competitionEdition?: string
  competitionLevel: string
  awardLevel: string
  position: string
  awardTime: string
  certificateNo?: string | null
  attachmentUrls: string[]
}

export interface ApplicationQuery {
  page?: number
  size?: number
  state?: ApplicationState | ''
  semesterId?: number
  keyword?: string
}

