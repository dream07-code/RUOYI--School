/**
 * 科创中枢 HTTP 客户端（复用若依登录态与代理配置）。
 *
 * - baseURL 复用若依的 import.meta.env.VITE_APP_BASE_API；
 * - 认证头自动读取若依 getToken() 注入 Authorization: Bearer <token>；
 * - 保留科创接口的 Idempotency-Key 头、{ code: 'OK', data } 解包与 ApiError 归一化。
 */
import axios from 'axios'
import { ElMessageBox } from 'element-plus'
import { getToken } from '@/utils/auth'
import useUserStore from '@/store/modules/user'
import { ApiError, toApiError } from './errors'
import { API_PREFIX } from './constants'

let reloginDialogOpen = false

export const http = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API,
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' },
})

http.interceptors.request.use((config) => {
  const token = getToken()
  if (token) {
    config.headers.set('Authorization', `Bearer ${token}`)
  }
  if (config.idempotencyKey) {
    config.headers.set('Idempotency-Key', config.idempotencyKey)
  }
  return config
})

http.interceptors.response.use(
  (response) => {
    const body = response.data
    // 若依网关/拦截器可能返回 { code: 401, msg: '...' }
    if (body && typeof body === 'object' && body.code === 401) {
      handleUnauthorized()
      return Promise.reject(
        new ApiError({
          status: 401,
          code: 'UNAUTHORIZED',
          message: body.msg || '登录状态已过期，请重新登录',
        }),
      )
    }
    if (body && typeof body === 'object' && 'code' in body && 'data' in body) {
      if (body.code === 'OK' || body.code === 200) {
        response.data = body.data
        return response
      }
      return Promise.reject(
        new ApiError({
          status: response.status,
          code: String(body.code),
          message: body.message || body.msg || '请求失败',
        }),
      )
    }
    return response
  },
  (error) => {
    const apiErr = toApiError(error)
    if (apiErr.status === 401) {
      handleUnauthorized()
    }
    return Promise.reject(apiErr)
  },
)

function handleUnauthorized() {
  if (reloginDialogOpen) return
  reloginDialogOpen = true
  ElMessageBox.confirm(
    '登录状态已过期，您可以继续留在该页面，或者重新登录',
    '系统提示',
    { confirmButtonText: '重新登录', cancelButtonText: '取消', type: 'warning' },
  )
    .then(() => {
      reloginDialogOpen = false
      useUserStore()
        .logOut()
        .then(() => {
          location.href = import.meta.env.BASE_URL + 'index'
        })
    })
    .catch(() => {
      reloginDialogOpen = false
    })
}

export async function request(config) {
  const response = await http.request(config)
  return response.data
}

export function get(url, config = {}) {
  return request({ ...config, method: 'GET', url })
}

export function post(url, data, config = {}) {
  if (!config.idempotencyKey) {
    throw new Error(`POST ${url} 缺少 idempotencyKey`)
  }
  return request({ ...config, method: 'POST', url, data })
}

export function postWithoutIdempotency(url, data, config = {}) {
  return request({ ...config, method: 'POST', url, data })
}

export function patch(url, data, config = {}) {
  return request({ ...config, method: 'PATCH', url, data })
}

export function put(url, data, config = {}) {
  return request({ ...config, method: 'PUT', url, data })
}

export function del(url, config = {}) {
  return request({ ...config, method: 'DELETE', url })
}

export { API_PREFIX }
