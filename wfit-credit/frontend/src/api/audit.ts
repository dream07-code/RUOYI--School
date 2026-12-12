import { http } from '@/api/http'
import type {
  AuditBatchPayload,
  AuditQueueItem,
  AuditQueueQuery,
  AuditStats,
  BatchResult,
  ClassProgress,
  PageResult,
} from '@/types/api'

export function teacherQueue(params: AuditQueueQuery): Promise<PageResult<AuditQueueItem>> {
  return http.getPage<AuditQueueItem>('/credit/audits/teacher/queue', params)
}

export function teacherBatch(payload: AuditBatchPayload): Promise<BatchResult> {
  return http.post<BatchResult>('/credit/audits/teacher/batch', payload)
}

export function teacherSubmit(semesterId?: number): Promise<number> {
  return http.post<number>('/credit/audits/teacher/submit', { semesterId })
}

export function collegeQueue(params: AuditQueueQuery): Promise<PageResult<AuditQueueItem>> {
  return http.getPage<AuditQueueItem>('/credit/audits/college/queue', params)
}

export function collegeStats(semesterId?: number): Promise<AuditStats> {
  return http.get<AuditStats>('/credit/audits/college/stats', semesterId ? { semesterId } : undefined)
}

export function collegeAnomalies(params: AuditQueueQuery): Promise<PageResult<AuditQueueItem>> {
  return http.getPage<AuditQueueItem>('/credit/audits/college/anomalies', params)
}

export function collegeProgress(semesterId?: number): Promise<ClassProgress[]> {
  return http.get<ClassProgress[]>('/credit/audits/college/progress', semesterId ? { semesterId } : undefined)
}

export function collegeBatch(payload: AuditBatchPayload): Promise<BatchResult> {
  return http.post<BatchResult>('/credit/audits/college/batch', payload)
}

export function collegeConfirmSemester(semesterId?: number): Promise<number> {
  return http.post<number>('/credit/audits/college/confirm-semester', { semesterId })
}

export function affairsQueue(params: AuditQueueQuery): Promise<PageResult<AuditQueueItem>> {
  return http.getPage<AuditQueueItem>('/credit/audits/affairs/queue', params)
}

export function affairsStats(semesterId?: number): Promise<AuditStats> {
  return http.get<AuditStats>('/credit/audits/affairs/stats', semesterId ? { semesterId } : undefined)
}

export function affairsBatch(payload: AuditBatchPayload): Promise<BatchResult> {
  return http.post<BatchResult>('/credit/audits/affairs/batch', payload)
}
