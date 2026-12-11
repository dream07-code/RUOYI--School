/**
 * 科创中枢业务身份 Store（基于若依登录态自动桥接 GET /kechuang/me）。
 *
 * 登录、退出、改密全部由若依框架管理；本 Store 仅缓存当前若依账号在科创模块中的
 * 业务身份（role / memberId / directionId / managedDirectionIds）。
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { get, API_PREFIX } from '@/api/kechuang/client'
import useUserStore from '@/store/modules/user'

export const useAuthStore = defineStore('kechuangAuth', () => {
  const user = ref(null)
  const loaded = ref(false)
  const loading = ref(false)
  const loadError = ref(null)
  let inFlight = null

  const isAuthenticated = computed(() => Boolean(user.value))
  const role = computed(() => user.value?.role ?? null)
  const isAdmin = computed(() => role.value === 'COLLEGE_ADMIN')
  const isLeader = computed(() => role.value === 'DIRECTION_LEADER')
  const isStudent = computed(() => role.value === 'STUDENT')
  const hasMemberIdentity = computed(
    () => user.value?.memberId !== null && user.value?.memberId !== undefined,
  )
  const managedDirectionIds = computed(() =>
    (user.value?.managedDirectionIds ?? []).map((id) => String(id)),
  )
  const canAuthorReports = computed(() => isStudent.value || isLeader.value)
  const displayName = computed(() => {
    if (user.value?.displayName) return user.value.displayName
    const ruoyiUser = useUserStore()
    return ruoyiUser.nickName || ruoyiUser.name || ''
  })
  const profile = computed(() => user.value)
  const homeRouteName = computed(() =>
    isAdmin.value ? 'admin-dashboard' : 'dashboard',
  )

  async function ensureLoaded(force = false) {
    if (loaded.value && !force) return user.value
    if (inFlight && !force) return inFlight
    loading.value = true
    loadError.value = null
    inFlight = get(`${API_PREFIX}/me`)
      .then((data) => {
        user.value = data
        loaded.value = true
        return data
      })
      .catch((err) => {
        loadError.value = err
        return null
      })
      .finally(() => {
        loading.value = false
        inFlight = null
      })
    return inFlight
  }

  function reset() {
    user.value = null
    loaded.value = false
    loadError.value = null
    inFlight = null
  }

  // 自动触发一次身份拉取，确保组件首次挂载即可拿到 role/memberId
  void ensureLoaded()

  return {
    user,
    profile,
    loaded,
    loading,
    loadError,
    isAuthenticated,
    role,
    isAdmin,
    isLeader,
    isStudent,
    hasMemberIdentity,
    managedDirectionIds,
    canAuthorReports,
    displayName,
    homeRouteName,
    ensureLoaded,
    refreshMe: () => ensureLoaded(true),
    reset,
  }
})
