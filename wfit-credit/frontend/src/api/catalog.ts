import { http, request } from '@/api/http'
import type {
  ApplicationScoringOptions,
  CatalogStatus,
  ChannelStatus,
  Competition,
  CompetitionPayload,
  CompetitionQuery,
  ImportResult,
  Option,
  PageResult,
  Semester,
  SemesterPayload,
  SemesterStatus,
} from '@/types/api'

const IMPORT_TIMEOUT = 120_000

export function applicationScoringOptions(): Promise<ApplicationScoringOptions> {
  return http.get<ApplicationScoringOptions>('/credit/options/application-scoring')
}

export function pageCompetitions(params: CompetitionQuery): Promise<PageResult<Competition>> {
  return http.getPage<Competition>('/credit/competitions', params)
}

export function createCompetition(payload: CompetitionPayload): Promise<Competition> {
  return http.post<Competition>('/credit/competitions', payload)
}

export function updateCompetition(id: number, payload: CompetitionPayload): Promise<Competition> {
  return http.put<Competition>(`/credit/competitions/${id}`, payload)
}

export function disableCompetition(id: number, reason?: string): Promise<void> {
  return http.delete<void>(`/credit/competitions/${id}`, reason ? { reason } : undefined)
}

export function importCompetitions(file: File): Promise<ImportResult> {
  const form = new FormData()
  form.append('file', file)
  return request<ImportResult>({
    method: 'POST',
    url: '/credit/competitions/import',
    data: form,
    timeout: IMPORT_TIMEOUT,
  })
}

export function listCompetitionOptions(params?: {
  type?: string
  keyword?: string
}): Promise<Option[]> {
  return http.get<Option[]>('/credit/options/competitions', params)
}

export function competitionTypeOf(name: string): Promise<Option | null> {
  return http.get<Option | null>('/credit/options/competition-type', { name })
}

export function listProjectTypeOptions(includeTraining = false): Promise<Option[]> {
  return http.get<Option[]>('/credit/options/project-types', includeTraining ? { includeTraining } : undefined)
}

export function listPositionOptions(): Promise<Option[]> {
  return http.get<Option[]>('/credit/options/positions')
}

export function currentSemester(): Promise<Semester | null> {
  return http.get<Semester | null>('/credit/options/semester')
}

export function listSemesterOptions(status?: SemesterStatus): Promise<Semester[]> {
  return http.get<Semester[]>('/credit/options/semesters', status ? { status } : undefined)
}

export function listSemesters(status?: SemesterStatus): Promise<Semester[]> {
  return http.get<Semester[]>('/credit/semesters', status ? { status } : undefined)
}

export function createSemester(payload: SemesterPayload): Promise<Semester> {
  return http.post<Semester>('/credit/semesters', payload)
}

export function updateSemester(id: number, payload: SemesterPayload): Promise<Semester> {
  return http.put<Semester>(`/credit/semesters/${id}`, payload)
}

export function switchSemesterChannel(
  id: number,
  channelStatus: ChannelStatus,
  reason?: string,
): Promise<Semester> {
  return http.patch<Semester>(`/credit/semesters/${id}/channel`, { channelStatus, reason })
}

export function reopenSemester(id: number, reason?: string): Promise<Semester> {
  return http.patch<Semester>(`/credit/semesters/${id}/reopen`, { reason })
}

export function archiveSemester(id: number): Promise<Semester> {
  return http.patch<Semester>(`/credit/semesters/${id}/archive`)
}

export const SEMESTER_STATUS_OPTIONS: { value: SemesterStatus; label: string }[] = [
  { value: 'ACTIVE', label: '进行中' },
  { value: 'LOCKED', label: '已锁定' },
  { value: 'ARCHIVED', label: '已归档' },
]

export const COMPETITION_LEVELS = ['A+', 'A1', 'A2', 'A3', 'B1', 'B2'] as const

export const STATUS_OPTIONS: { value: CatalogStatus; label: string }[] = [
  { value: 'ACTIVE', label: '启用' },
  { value: 'DISABLED', label: '停用' },
]
