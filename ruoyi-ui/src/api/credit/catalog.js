import { http, request } from '@/api/credit/http'

const IMPORT_TIMEOUT = 120_000

export function applicationScoringOptions() {
  return http.get('/credit/options/application-scoring')
}

export function pageCompetitions(params) {
  return http.getPage('/credit/competitions', params)
}

export function createCompetition(payload) {
  return http.post('/credit/competitions', payload)
}

export function updateCompetition(id, payload) {
  return http.put(`/credit/competitions/${id}`, payload)
}

export function disableCompetition(id, reason) {
  return http.delete(`/credit/competitions/${id}`, reason ? { reason } : undefined)
}

export function importCompetitions(file) {
  const form = new FormData()
  form.append('file', file)
  return request({
    method: 'POST',
    url: '/credit/competitions/import',
    data: form,
    timeout: IMPORT_TIMEOUT,
  })
}

export function listCompetitionOptions(params) {
  return http.get('/credit/options/competitions', params)
}

export function competitionTypeOf(name) {
  return http.get('/credit/options/competition-type', { name })
}

export function listProjectTypeOptions(includeTraining = false) {
  return http.get('/credit/options/project-types', includeTraining ? { includeTraining } : undefined)
}

export function listPositionOptions() {
  return http.get('/credit/options/positions')
}

export function currentSemester() {
  return http.get('/credit/options/semester')
}

export function listSemesterOptions(status) {
  return http.get('/credit/options/semesters', status ? { status } : undefined)
}

export function listSemesters(status) {
  return http.get('/credit/semesters', status ? { status } : undefined)
}

export function createSemester(payload) {
  return http.post('/credit/semesters', payload)
}

export function updateSemester(id, payload) {
  return http.put(`/credit/semesters/${id}`, payload)
}

export function switchSemesterChannel(id, channelStatus, reason) {
  return http.patch(`/credit/semesters/${id}/channel`, { channelStatus, reason })
}

export function reopenSemester(id, reason) {
  return http.patch(`/credit/semesters/${id}/reopen`, { reason })
}

export function archiveSemester(id) {
  return http.patch(`/credit/semesters/${id}/archive`)
}

export const SEMESTER_STATUS_OPTIONS = [
  { value: 'ACTIVE', label: '进行中' },
  { value: 'LOCKED', label: '已锁定' },
  { value: 'ARCHIVED', label: '已归档' },
]

export const COMPETITION_LEVELS = ['A+', 'A1', 'A2', 'A3', 'B1', 'B2']

export const STATUS_OPTIONS = [
  { value: 'ACTIVE', label: '启用' },
  { value: 'DISABLED', label: '停用' },
]
