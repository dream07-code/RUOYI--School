import { request } from '@/api/http'

export function uploadAttachment(file: File): Promise<string> {
  const data = new FormData()
  data.append('file', file)
  return request<string>({ method: 'POST', url: '/credit/uploads', data, timeout: 60_000 })
}
