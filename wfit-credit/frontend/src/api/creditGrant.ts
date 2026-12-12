import { request } from '@/api/http'
import type { CreditGrantPreview, CreditGrantReceipt } from '@/types/api'

export function previewCreditGrant(file: File, semesterId: number): Promise<CreditGrantPreview> {
  const data = new FormData()
  data.append('file', file)
  return request<CreditGrantPreview>({
    method: 'POST',
    url: '/credit/credit-grants/preview',
    params: { semesterId },
    data,
    timeout: 90_000,
  })
}

export function confirmCreditGrant(batchId: string): Promise<CreditGrantReceipt> {
  return request<CreditGrantReceipt>({
    method: 'POST',
    url: `/credit/credit-grants/${batchId}/confirm`,
    timeout: 90_000,
  })
}
