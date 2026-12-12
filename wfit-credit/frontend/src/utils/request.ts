import axios, { type AxiosRequestConfig } from 'axios'

import type { PageResult } from '@/types/api'
import { getToken, removeToken, TOKEN_KEY } from '@/utils/auth'

export { TOKEN_KEY }

/** 若依标准响应体 */
export interface RuoYiAjaxResult<T = unknown> {
  code: number
  msg: string
  data?: T
  [key: string]: unknown
}

/** 若依标准分页表格响应体 */
export interface RuoYiTableDataInfo<T = unknown> {
  code: number
  msg: string
  rows: T[]
  total: number
  page?: number
  size?: number
}

/** 业务错误：携带后端错误码 */
export class ApiError extends Error {
  constructor(
    public readonly code: number,
    message: string,
  ) {
    super(message)
    this.name = 'ApiError'
  }
}

const CODE_SUCCESS = 200
const CODE_UNAUTHORIZED = 401
const CODE_PASSWORD_CHANGE_REQUIRED = 40305

const instance = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API ?? '/dev-api',
  timeout: 15000,
})

instance.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  return config
})

function redirectTo(path: string): void {
  if (window.location.pathname !== path) {
    window.location.assign(path)
  }
}

async function readErrorBody(data: unknown): Promise<RuoYiAjaxResult | undefined> {
  if (data instanceof Blob) {
    if (!data.type.includes('json')) {
      return undefined
    }
    try {
      return JSON.parse(await data.text()) as RuoYiAjaxResult
    } catch {
      return undefined
    }
  }
  return data as RuoYiAjaxResult | undefined
}

instance.interceptors.response.use(
  (response) => response,
  async (error) => {
    const body = await readErrorBody(error?.response?.data)
    const status = error?.response?.status
    const code = typeof body?.code === 'number' ? body.code : undefined
    const msg = typeof body?.msg === 'string' ? body.msg : undefined

    if (code === CODE_PASSWORD_CHANGE_REQUIRED) {
      redirectTo('/change-password')
      return Promise.reject(new ApiError(code, msg ?? '首次登录须修改初始密码'))
    }
    if (status === 401 || code === CODE_UNAUTHORIZED || code === 40101) {
      removeToken()
      redirectTo('/login')
      return Promise.reject(new ApiError(CODE_UNAUTHORIZED, msg ?? '登录已失效，请重新登录'))
    }
    if (body && typeof body.code === 'number') {
      return Promise.reject(new ApiError(body.code, msg ?? '操作失败'))
    }
    return Promise.reject(new ApiError(-1, error?.message ?? '网络异常，请稍后重试'))
  },
)

/** 发起请求并返回完整若依响应对象（用于 /login、/getInfo 等顶层字段接口） */
export async function requestRaw<T extends RuoYiAjaxResult = RuoYiAjaxResult>(
  config: AxiosRequestConfig,
): Promise<T> {
  const response = await instance.request<T>(config)
  const body = response.data
  if (body.code === CODE_PASSWORD_CHANGE_REQUIRED) {
    redirectTo('/change-password')
    throw new ApiError(body.code, body.msg ?? '首次登录须修改初始密码')
  }
  if (body.code === CODE_UNAUTHORIZED) {
    removeToken()
    redirectTo('/login')
    throw new ApiError(body.code, body.msg ?? '登录已失效，请重新登录')
  }
  if (body.code !== CODE_SUCCESS) {
    throw new ApiError(body.code, body.msg ?? '操作失败')
  }
  return body
}

/** 发起请求并直接返回 AjaxResult.data */
export async function request<T>(config: AxiosRequestConfig): Promise<T> {
  const body = await requestRaw<RuoYiAjaxResult<T>>(config)
  return body.data as T
}

/** 发起若依分页请求（TableDataInfo: { rows, total }）并转换为前端 PageResult */
export async function requestPage<T>(config: AxiosRequestConfig): Promise<PageResult<T>> {
  const response = await instance.request<RuoYiTableDataInfo<T>>(config)
  const body = response.data
  if (body.code === CODE_PASSWORD_CHANGE_REQUIRED) {
    redirectTo('/change-password')
    throw new ApiError(body.code, body.msg ?? '首次登录须修改初始密码')
  }
  if (body.code === CODE_UNAUTHORIZED) {
    removeToken()
    redirectTo('/login')
    throw new ApiError(body.code, body.msg ?? '登录已失效，请重新登录')
  }
  if (body.code !== CODE_SUCCESS) {
    throw new ApiError(body.code, body.msg ?? '查询失败')
  }
  return {
    list: body.rows ?? [],
    total: body.total ?? 0,
    page: body.page ?? 1,
    size: body.size ?? 20,
  }
}

function parseFileName(disposition: string | undefined): string {
  if (!disposition) {
    return '导出.xlsx'
  }
  const star = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  if (star) {
    try {
      return decodeURIComponent(star[1])
    } catch {
      /* fallback */
    }
  }
  return /filename="?([^";]+)"?/i.exec(disposition)?.[1] ?? '导出.xlsx'
}

export async function download(
  url: string,
  params?: object,
): Promise<{ blob: Blob; fileName: string }> {
  const response = await instance.request<Blob>({
    method: 'GET',
    url,
    params,
    responseType: 'blob',
  })
  return {
    blob: response.data,
    fileName: parseFileName(response.headers['content-disposition'] as string | undefined),
  }
}

export const http = {
  get: <T>(url: string, params?: object) => request<T>({ method: 'GET', url, params }),
  getPage: <T>(url: string, params?: object) => requestPage<T>({ method: 'GET', url, params }),
  post: <T>(url: string, data?: unknown) => request<T>({ method: 'POST', url, data }),
  put: <T>(url: string, data?: unknown) => request<T>({ method: 'PUT', url, data }),
  patch: <T>(url: string, data?: unknown) => request<T>({ method: 'PATCH', url, data }),
  delete: <T>(url: string, params?: object) => request<T>({ method: 'DELETE', url, params }),
}
