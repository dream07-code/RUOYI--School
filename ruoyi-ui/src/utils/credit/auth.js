/** 学分模块沿用的 token 帮助函数（实际存储由若依 @/utils/auth 管理）。 */
import { getToken, removeToken, setToken } from '@/utils/auth'

export const TOKEN_KEY = 'Admin-Token'
export { getToken, removeToken, setToken }
