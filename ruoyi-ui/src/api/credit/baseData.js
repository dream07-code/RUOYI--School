import { http, request } from '@/api/credit/http'

const IMPORT_TIMEOUT = 120_000

function upload(url, file) {
  const form = new FormData()
  form.append('file', file)
  return request({ method: 'POST', url, data: form, timeout: IMPORT_TIMEOUT })
}

export function listColleges() {
  return http.get('/credit/colleges')
}

export function createCollege(payload) {
  return http.post('/credit/colleges', payload)
}

export function updateCollege(id, payload) {
  return http.put(`/credit/colleges/${id}`, payload)
}

export function deleteCollege(id) {
  return http.delete(`/credit/colleges/${id}`)
}

export function listClasses(params) {
  return http.get('/credit/classes', params)
}

export function createClass(payload) {
  return http.post('/credit/classes', payload)
}

export function updateClass(id, payload) {
  return http.put(`/credit/classes/${id}`, payload)
}

export function deleteClass(id) {
  return http.delete(`/credit/classes/${id}`)
}

export function pageTeachers(params) {
  return http.getPage('/credit/teachers', params)
}

export function createTeacher(payload) {
  return http.post('/credit/teachers', payload)
}

export function importTeachers(file) {
  return upload('/credit/teachers/import', file)
}

export function pageStudents(params) {
  return http.getPage('/credit/students', params)
}

export function studentClassOptions() {
  return http.get('/credit/students/class-options')
}

export function studentCredits(id, semesterId) {
  return http.get(`/credit/students/${id}/credits`, { semesterId })
}

export function importStudents(file) {
  return upload('/credit/students/import', file)
}
