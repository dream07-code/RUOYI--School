import { http } from '@/api/http'
import type {
  Application,
  ApplicationDetail,
  ApplicationPayload,
  ApplicationQuery,
  ApplicationSummary,
  PageResult,
} from '@/types/api'

export function pageMyApplications(params: ApplicationQuery): Promise<PageResult<Application>> {
  return http.getPage<Application>('/credit/applications/my', params)
}

export function mySummary(): Promise<ApplicationSummary> {
  return http.get<ApplicationSummary>('/credit/applications/my/summary')
}

export function getApplication(id: number): Promise<ApplicationDetail> {
  return http.get<ApplicationDetail>(`/credit/applications/${id}`)
}

export function createApplication(payload: ApplicationPayload): Promise<Application> {
  return http.post<Application>('/credit/applications', payload)
}

export function updateApplication(id: number, payload: ApplicationPayload): Promise<Application> {
  return http.put<Application>(`/credit/applications/${id}`, payload)
}

export function resubmitApplication(id: number, resubmitRemark?: string): Promise<Application> {
  return http.post<Application>(`/credit/applications/${id}/resubmit`, { resubmitRemark })
}

export function deleteApplication(id: number): Promise<void> {
  return http.delete<void>(`/credit/applications/${id}`)
}

export const MAX_UPLOAD_SIZE = 20 * 1024 * 1024
export const ALLOWED_EXTENSIONS = ['jpg', 'jpeg', 'png', 'pdf'] as const
export const ACCEPT_ATTR = '.jpg,.jpeg,.png,.pdf'

export function extensionOf(filename: string): string {
  const index = filename.lastIndexOf('.')
  return index < 0 ? '' : filename.slice(index + 1).toLowerCase()
}
