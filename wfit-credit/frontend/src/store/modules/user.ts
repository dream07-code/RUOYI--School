import { computed, ref } from 'vue'
import { defineStore } from 'pinia'

import * as loginApi from '@/api/login'
import { usePermissionStore } from '@/store/modules/permission'
import { getToken, removeToken, setToken as persistToken } from '@/utils/auth'
import type { CurrentUser, LoginPayload, Role } from '@/types/api'

export const useUserStore = defineStore('user', () => {
  const token = ref<string>(getToken())
  const user = ref<CurrentUser | null>(null)
  const roles = ref<string[]>([])
  const permissions = ref<string[]>([])
  const profileLoaded = ref(false)

  const isLoggedIn = computed(() => Boolean(token.value))
  const role = computed<Role | undefined>(() => user.value?.role)
  const displayName = computed(() => user.value?.name ?? '')
  const mustChangePassword = computed(() => user.value?.mustChangePassword ?? false)

  function setToken(value: string): void {
    token.value = value
    persistToken(value)
  }

  async function login(payload: LoginPayload): Promise<CurrentUser> {
    const result = await loginApi.login(payload.account, payload.password)
    setToken(result.token)
    usePermissionStore().reset()
    return getInfo()
  }

  async function getInfo(): Promise<CurrentUser> {
    const res = await loginApi.getInfo()
    const sysUser = res.user
    const resolvedRole = (res.role ?? (res.roles?.[0] as Role | undefined) ?? 'STUDENT') as Role
    const current: CurrentUser = {
      id: sysUser.userId,
      account: sysUser.userName,
      name: sysUser.nickName || sysUser.userName,
      role: resolvedRole,
      mustChangePassword: Boolean(res.mustChangePassword),
      profile: res.profile ?? undefined,
    }
    user.value = current
    roles.value = res.roles ?? []
    permissions.value = res.permissions ?? []
    profileLoaded.value = true
    return current
  }

  async function ensureLoaded(): Promise<CurrentUser | null> {
    if (!isLoggedIn.value) {
      return null
    }
    if (user.value) {
      return user.value
    }
    return getInfo()
  }

  async function logout(): Promise<void> {
    try {
      if (isLoggedIn.value) {
        await loginApi.logout()
      }
    } finally {
      token.value = ''
      removeToken()
      user.value = null
      roles.value = []
      permissions.value = []
      profileLoaded.value = false
    }
  }

  return {
    token,
    user,
    roles,
    permissions,
    profileLoaded,
    isLoggedIn,
    role,
    displayName,
    mustChangePassword,
    setToken,
    login,
    loadMe: getInfo,
    getInfo,
    ensureLoaded,
    logout,
  }
})
