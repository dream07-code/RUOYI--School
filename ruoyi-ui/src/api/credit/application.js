import { http } from '@/api/credit/http'

export function pageMyApplications(params) {
  return http.getPage('/credit/applications/my', params)
}

export function mySummary() {
  return http.get('/credit/applications/my/summary')
}

export function getApplication(id) {
  return http.get(`/credit/applications/${id}`)
}

export function createApplication(payload) {
  return http.post('/credit/applications', payload)
}

export function updateApplication(id, payload) {
  return http.put(`/credit/applications/${id}`, payload)
}

export function resubmitApplication(id, resubmitRemark) {
  return http.post(`/credit/applications/${id}/resubmit`, { resubmitRemark })
}

export function deleteApplication(id) {
  return http.delete(`/credit/applications/${id}`)
}

export const MAX_UPLOAD_SIZE = 20 * 1024 * 1024
export const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'pdf']
export const ACCEPT_ATTR = '.jpg,.jpeg,.png,.pdf'

export function extensionOf(filename) {
  const index = filename.lastIndexOf('.')
  return index < 0 ? '' : filename.slice(index + 1).toLowerCase()
}
