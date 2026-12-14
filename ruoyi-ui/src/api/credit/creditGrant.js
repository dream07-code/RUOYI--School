import { request } from '@/api/credit/http'

export function previewCreditGrant(file, semesterId) {
  const data = new FormData()
  data.append('file', file)
  return request({
    method: 'POST',
    url: '/credit/credit-grants/preview',
    params: { semesterId },
    data,
    timeout: 90_000,
  })
}

export function confirmCreditGrant(batchId) {
  return request({
    method: 'POST',
    url: `/credit/credit-grants/${batchId}/confirm`,
    timeout: 90_000,
  })
}
