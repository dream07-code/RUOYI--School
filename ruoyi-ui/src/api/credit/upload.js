import { request } from '@/api/credit/http'

export function uploadAttachment(file) {
  const data = new FormData()
  data.append('file', file)
  return request({ method: 'POST', url: '/credit/uploads', data, timeout: 60_000 })
}
