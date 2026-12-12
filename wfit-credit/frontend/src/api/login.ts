import { request, requestRaw, type RuoYiAjaxResult } from '@/utils/request'
import type { Profile, Role } from '@/types/api'

export interface RuoYiLoginResponse extends RuoYiAjaxResult {
  token: string
  mustChangePassword?: boolean
}

export interface RuoYiSysUser {
  userId: number
  userName: string
  nickName: string
  status: string
}

export interface RuoYiGetInfoResponse extends RuoYiAjaxResult {
  user: RuoYiSysUser
  roles: string[]
  permissions: string[]
  role?: Role
  mustChangePassword?: boolean
  profile?: Profile | null
}

export interface RuoYiRouterItem {
  name: string
  path: string
  hidden: boolean
  component?: string
  query?: string
  meta?: {
    title?: string
    icon?: string
    noCache?: boolean
  }
  children?: RuoYiRouterItem[]
}

export function login(username: string, password: string): Promise<RuoYiLoginResponse> {
  return requestRaw<RuoYiLoginResponse>({
    method: 'POST',
    url: '/login',
    data: { username, password },
  })
}

export function logout(): Promise<void> {
  return request<void>({ method: 'POST', url: '/logout' })
}

export function getInfo(): Promise<RuoYiGetInfoResponse> {
  return requestRaw<RuoYiGetInfoResponse>({ method: 'GET', url: '/getInfo' })
}

export function getRouters(): Promise<RuoYiRouterItem[]> {
  return request<RuoYiRouterItem[]>({ method: 'GET', url: '/getRouters' })
}

export function updateUserPwd(oldPassword: string, newPassword: string): Promise<void> {
  return request<void>({
    method: 'PUT',
    url: '/system/user/profile/updatePwd',
    data: { oldPassword, newPassword },
  })
}
