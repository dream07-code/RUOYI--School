import { request, requestRaw } from '@/utils/credit/request'

export function login(username, password) {
  return requestRaw({
    method: 'POST',
    url: '/login',
    data: { username, password },
  })
}

export function logout() {
  return request({ method: 'POST', url: '/logout' })
}

export function getInfo() {
  return requestRaw({ method: 'GET', url: '/getInfo' })
}

export function getRouters() {
  return request({ method: 'GET', url: '/getRouters' })
}

export function updateUserPwd(oldPassword, newPassword) {
  return request({
    method: 'PUT',
    url: '/system/user/profile/updatePwd',
    data: { oldPassword, newPassword },
  })
}
