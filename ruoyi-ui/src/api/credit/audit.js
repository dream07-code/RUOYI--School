import { http } from '@/api/credit/http'

export function teacherQueue(params) {
  return http.getPage('/credit/audits/teacher/queue', params)
}

export function teacherBatch(payload) {
  return http.post('/credit/audits/teacher/batch', payload)
}

export function teacherSubmit(semesterId) {
  return http.post('/credit/audits/teacher/submit', { semesterId })
}

export function collegeQueue(params) {
  return http.getPage('/credit/audits/college/queue', params)
}

export function collegeStats(semesterId) {
  return http.get('/credit/audits/college/stats', semesterId ? { semesterId } : undefined)
}

export function collegeAnomalies(params) {
  return http.getPage('/credit/audits/college/anomalies', params)
}

export function collegeProgress(semesterId) {
  return http.get('/credit/audits/college/progress', semesterId ? { semesterId } : undefined)
}

export function collegeBatch(payload) {
  return http.post('/credit/audits/college/batch', payload)
}

export function collegeConfirmSemester(semesterId) {
  return http.post('/credit/audits/college/confirm-semester', { semesterId })
}

export function affairsQueue(params) {
  return http.getPage('/credit/audits/affairs/queue', params)
}

export function affairsStats(semesterId) {
  return http.get('/credit/audits/affairs/stats', semesterId ? { semesterId } : undefined)
}

export function affairsBatch(payload) {
  return http.post('/credit/audits/affairs/batch', payload)
}
