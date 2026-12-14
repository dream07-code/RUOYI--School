import { download } from '@/api/credit/http'

function saveFile(blob, fileName) {
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = fileName
  document.body.appendChild(a)
  a.click()
  a.remove()
  setTimeout(() => URL.revokeObjectURL(url), 0)
}

export async function exportCollege(semesterId) {
  const { blob, fileName } = await download('/credit/exports/college', semesterId ? { semesterId } : undefined)
  saveFile(blob, fileName)
}

export async function exportAffairs(semesterId) {
  const { blob, fileName } = await download('/credit/exports/affairs', semesterId ? { semesterId } : undefined)
  saveFile(blob, fileName)
}

export async function exportAffairsSummary(semesterId) {
  const { blob, fileName } = await download(
    '/credit/exports/affairs/summary',
    semesterId ? { semesterId } : undefined,
  )
  saveFile(blob, fileName)
}

export async function exportAffairsAcademicSummary(semesterId) {
  const { blob, fileName } = await download(
    '/credit/exports/affairs/academic-summary',
    semesterId ? { semesterId } : undefined,
  )
  saveFile(blob, fileName)
}

export async function downloadCreditGrantTemplate() {
  const { blob } = await download('/credit/credit-grants/template')
  saveFile(blob, '学生处批量加分模板.xlsx')
}
