import { download } from '@/api/http'

function saveFile(blob: Blob, fileName: string): void {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 0)
}

export async function exportCollege(semesterId?: number): Promise<void> {
  const { blob, fileName } = await download('/credit/exports/college', semesterId ? { semesterId } : undefined)
  saveFile(blob, fileName)
}

export async function exportAffairs(semesterId?: number): Promise<void> {
  const { blob, fileName } = await download('/credit/exports/affairs', semesterId ? { semesterId } : undefined)
  saveFile(blob, fileName)
}

export async function exportAffairsSummary(semesterId?: number): Promise<void> {
  const { blob, fileName } = await download(
    '/credit/exports/affairs/summary',
    semesterId ? { semesterId } : undefined,
  )
  saveFile(blob, fileName)
}

export async function exportAffairsAcademicSummary(semesterId?: number): Promise<void> {
  const { blob, fileName } = await download(
    '/credit/exports/affairs/academic-summary',
    semesterId ? { semesterId } : undefined,
  )
  saveFile(blob, fileName)
}

export async function downloadCreditGrantTemplate(): Promise<void> {
  const { blob } = await download('/credit/credit-grants/template')
  saveFile(blob, '学生处批量加分模板.xlsx')
}
