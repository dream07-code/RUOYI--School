/**
 * 学分申报业务身份（桥接后端 GET /credit/me）。
 *
 * <p>若依 /getInfo 只给通用账号信息；学分模块的角色、强制改密标记、学生/教师档案
 * 由 /credit/me 提供（上游通过若依 SPI 挂到 /getInfo，本仓库零改动若依核心）。
 */
import { computed, ref } from 'vue'
import { defineStore } from 'pinia'
import { request } from '@/utils/credit/request'

export const useAuthStore = defineStore('creditAuth', () => {
  const me = ref(null)
  const loaded = ref(false)
  const loading = ref(false)
  let inflight = null

  const role = computed(() => me.value?.role ?? null)
  const displayName = computed(() => me.value?.name ?? '')
  const account = computed(() => me.value?.account ?? '')
  const profile = computed(() => me.value?.profile ?? null)
  const mustChangePassword = computed(() => Boolean(me.value?.mustChangePassword))
  const isStudent = computed(() => role.value === 'STUDENT')
  const isTeacher = computed(() => role.value === 'TEACHER')
  const isCollegeAdmin = computed(() => role.value === 'COLLEGE_ADMIN')
  const isAffairsAdmin = computed(() => role.value === 'STUDENT_AFFAIRS_ADMIN')
  const isSystemAdmin = computed(() => role.value === 'SYSTEM_ADMIN')

  async function ensureLoaded(force = false) {
    if (loaded.value && !force) return me.value
    if (inflight && !force) return inflight
    loading.value = true
    inflight = request({ url: '/credit/me', method: 'get' })
      .then((data) => {
        me.value = data
        loaded.value = true
        return data
      })
      .catch(() => {
        me.value = null
        return null
      })
      .finally(() => {
        loading.value = false
        inflight = null
      })
    return inflight
  }

  /** 若依侧改密成功后调用，清掉模块内的强制改密标记。 */
  async function markPasswordChanged() {
    await request({ url: '/credit/me/password-changed', method: 'post' })
    if (me.value) me.value.mustChangePassword = false
  }

  function reset() {
    me.value = null
    loaded.value = false
    inflight = null
  }

  return {
    me, loaded, loading, role, displayName, account, profile, mustChangePassword,
    isStudent, isTeacher, isCollegeAdmin, isAffairsAdmin, isSystemAdmin,
    ensureLoaded, markPasswordChanged, reset,
  }
})

export default useAuthStore
