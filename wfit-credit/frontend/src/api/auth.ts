import * as loginApi from '@/api/login'

export function changePassword(payload: { oldPassword: string; newPassword: string }): Promise<void> {
  return loginApi.updateUserPwd(payload.oldPassword, payload.newPassword)
}

export const logout = loginApi.logout
