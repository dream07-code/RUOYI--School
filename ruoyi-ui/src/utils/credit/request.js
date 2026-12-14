/**
 * 学分申报模块的请求封装。
 *
 * <p>上游工程（wfit-credit）自带一套 axios 封装，页面与 api 层完全按它的契约书写：
 *   - `request(config)`    → 返回 AjaxResult.data，非 200 抛 ApiError；
 *   - `requestRaw(config)` → 返回完整响应体（/login、/getInfo 等顶层字段接口）；
 *   - `requestPage(config)`→ 把 TableDataInfo{rows,total} 转成 {list,total,page,size}；
 *   - `download(url, params)` → 返回 { blob, fileName }；
 *   - `http.get/getPage(url, params)`、`post/put/patch(url, data)`、`delete(url, params)`。
 *
 * <p>接入若依后早期版本直接复用了 @/utils/request 的实例，导致四处不兼容：
 * http 缺 getPage/patch、get/delete 的第二个参数被当成 axios config（查询参数全丢）、
 * download 返回值形状不符、FormData 被默认的 application/json 头破坏。
 * 这里改为模块自持实例，仅复用若依的 token 存取（@/utils/auth）与 baseURL 环境变量，
 * 错误统一转成 ApiError（带后端业务码与 msg），页面 errText() 才能给出可读提示。
 */
import axios from 'axios'
import { getToken, removeToken, setToken } from '@/utils/auth'

export const TOKEN_KEY = 'Admin-Token'

const CODE_SUCCESS = 200
const CODE_UNAUTHORIZED = 401
const CODE_UNAUTHORIZED_ALT = 40101
const CODE_PASSWORD_CHANGE_REQUIRED = 40305

export class ApiError extends Error {
  constructor(code, message) {
    super(message)
    this.code = code
    this.name = 'ApiError'
  }
}

const instance = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API ?? '/dev-api',
  timeout: 15000,
})

instance.interceptors.request.use(
  (config) => {
    const token = getToken()
    if (token) {
      config.headers.Authorization = `Bearer ${token}`
    }
    return config
  },
  (error) => Promise.reject(error),
)

function redirectToLogin() {
  const target = `${import.meta.env.BASE_URL || '/'}login`
  if (window.location.pathname !== target) {
    window.location.assign(target)
  }
}

/** 后端偶尔以字符串形式返回数字码，统一成数字再比较。 */
function normalizeCode(code) {
  if (typeof code === 'string' && code.trim() !== '' && !Number.isNaN(Number(code))) {
    return Number(code)
  }
  return code
}

function unauthorized(message) {
  removeToken()
  redirectToLogin()
  return new ApiError(CODE_UNAUTHORIZED, message || '登录已失效，请重新登录')
}

/** 校验若依标准响应体；非 200 一律抛 ApiError。 */
function assertSuccess(body, fallbackMessage) {
  if (!body || typeof body !== 'object' || !('code' in body)) {
    // 非标准响应体（无 code），按成功处理，由调用方自行消费
    return
  }
  const code = normalizeCode(body.code)
  if (code === CODE_SUCCESS) return
  if (code === CODE_PASSWORD_CHANGE_REQUIRED) {
    throw new ApiError(code, body.msg || '首次登录须修改初始密码')
  }
  if (code === CODE_UNAUTHORIZED || code === CODE_UNAUTHORIZED_ALT) {
    throw unauthorized(body.msg)
  }
  throw new ApiError(code, body.msg || body.message || fallbackMessage)
}

async function readErrorBody(data) {
  if (typeof Blob !== 'undefined' && data instanceof Blob) {
    if (!data.type || !data.type.includes('json')) return undefined
    try {
      return JSON.parse(await data.text())
    } catch {
      return undefined
    }
  }
  return data
}

instance.interceptors.response.use(
  (response) => response,
  async (error) => {
    const body = await readErrorBody(error?.response?.data)
    const status = error?.response?.status
    if (body && typeof body === 'object' && 'code' in body) {
      const code = normalizeCode(body.code)
      if (code === CODE_PASSWORD_CHANGE_REQUIRED) {
        return Promise.reject(new ApiError(code, body.msg || '首次登录须修改初始密码'))
      }
      if (status === 401 || code === CODE_UNAUTHORIZED || code === CODE_UNAUTHORIZED_ALT) {
        return Promise.reject(unauthorized(body.msg))
      }
      return Promise.reject(new ApiError(code, body.msg || body.message || '操作失败'))
    }
    if (status === 401) {
      return Promise.reject(unauthorized())
    }
    const message = error?.message || '网络异常，请稍后重试'
    return Promise.reject(new ApiError(status ?? -1, message))
  },
)

/** 发起请求并返回完整响应体（/login、/getInfo 等顶层字段接口）。 */
export async function requestRaw(config) {
  const response = await instance.request(config)
  const body = response.data
  assertSuccess(body, '操作失败')
  return body
}

/**
 * 发起请求并返回 AjaxResult.data。
 *
 * <p>注意：标准响应体必须只取 data。若在没有 data 时把整个 body 返回，
 * 页面会把 { code, msg } 当成业务对象（例如把空学期当成「学期 undefined」）。
 */
export async function request(config) {
  const body = await requestRaw(config)
  if (body && typeof body === 'object' && 'code' in body) {
    return body.data
  }
  return body
}

/** 发起分页请求（TableDataInfo: { rows, total }）并转换为 { list, total, page, size }。 */
export async function requestPage(config) {
  const response = await instance.request(config)
  const body = response.data
  assertSuccess(body, '查询失败')
  const rows = Array.isArray(body?.rows)
    ? body.rows
    : Array.isArray(body?.data?.list)
      ? body.data.list
      : Array.isArray(body?.data)
        ? body.data
        : []
  return {
    list: rows,
    total: body?.total ?? body?.data?.total ?? rows.length,
    page: body?.page ?? body?.data?.page ?? 1,
    size: body?.size ?? body?.data?.size ?? 20,
  }
}

function parseFileName(disposition) {
  if (!disposition) return '导出.xlsx'
  const star = /filename\*=UTF-8''([^;]+)/i.exec(disposition)
  if (star) {
    try {
      return decodeURIComponent(star[1])
    } catch {
      /* 落到 filename= 兜底 */
    }
  }
  return /filename="?([^";]+)"?/i.exec(disposition)?.[1] ?? '导出.xlsx'
}

/** 下载二进制文件，返回 { blob, fileName }。 */
export async function download(url, params) {
  const response = await instance.request({
    method: 'GET',
    url,
    params,
    responseType: 'blob',
  })
  const blob = response.data
  if (typeof Blob !== 'undefined' && blob instanceof Blob && blob.type?.includes('json')) {
    // 导出失败时后端仍返回 JSON
    let body
    try {
      body = JSON.parse(await blob.text())
    } catch {
      body = undefined
    }
    if (body) {
      assertSuccess(body, '导出失败')
    }
    throw new ApiError(-1, '导出失败')
  }
  return {
    blob,
    fileName: parseFileName(response.headers?.['content-disposition']),
  }
}

export const http = {
  get: (url, params) => request({ method: 'GET', url, params }),
  getPage: (url, params) => requestPage({ method: 'GET', url, params }),
  post: (url, data) => request({ method: 'POST', url, data }),
  put: (url, data) => request({ method: 'PUT', url, data }),
  patch: (url, data) => request({ method: 'PATCH', url, data }),
  delete: (url, params) => request({ method: 'DELETE', url, params }),
}

export { getToken, removeToken, setToken }
