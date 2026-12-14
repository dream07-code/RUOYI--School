import * as loginApi from '@/api/credit/login'

export function changePassword(payload) {
  return loginApi.updateUserPwd(payload.oldPassword, payload.newPassword)
}

export const logout = loginApi.logout
