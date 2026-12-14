/**
 * 学分申报模块的请求封装（桥接到若依 @/utils/request）。
 *
 * <p>上游工程自带一套 axios 封装（返回业务数据、code!==200 抛 ApiError）；
 * 这里在模块内保持同一接口，内部复用若依请求实例，从而：
 *   - 鉴权（token 头）与 401 处理沿用若依；
 *   - 页面里 `http.get('/credit/xxx')` / `request({...})` 的写法无需改动。
 */
import service, { download as ruoyiDownload } from '@/utils/request'
import { getToken } from '@/utils/auth'

export const TOKEN_KEY = 'Admin-Token'

export class ApiError extends Error {
  constructor(code, message) {
    super(message)
    this.code = code
    this.name = 'ApiError'
  }
}

function unwrap(body) {
  if (body && typeof body === 'object' && 'code' in body && body.code !== 200) {
    throw new ApiError(body.code, body.msg || '请求失败')
  }
  // 若依：表格接口把 rows/total 放在 body 顶层；普通接口放 data
  if (body && typeof body === 'object' && body.data !== undefined) {
    return body.data
  }
  return body
}

export async function request(config) {
  const body = await service(config)
  return unwrap(body)
}

export async function requestRaw(config) {
  return service(config)
}

export async function requestPage(config) {
  return request(config)
}

export async function download(url, params, filename) {
  return ruoyiDownload(url, params, filename)
}

export const http = {
  get: (url, config) => request({ url, method: 'get', ...config }),
  post: (url, data, config) => request({ url, method: 'post', data, ...config }),
  put: (url, data, config) => request({ url, method: 'put', data, ...config }),
  delete: (url, config) => request({ url, method: 'delete', ...config }),
}

export { getToken }
