import { ref } from 'vue'
import { defineStore } from 'pinia'

import { getRouters, type RuoYiRouterItem } from '@/api/login'

export const usePermissionStore = defineStore('permission', () => {
  const sidebarRoutes = ref<RuoYiRouterItem[]>([])
  const loaded = ref(false)

  async function generateRoutes(): Promise<RuoYiRouterItem[]> {
    const routers = await getRouters()
    sidebarRoutes.value = (routers ?? []).filter((r) => !r.hidden)
    loaded.value = true
    return sidebarRoutes.value
  }

  function reset(): void {
    sidebarRoutes.value = []
    loaded.value = false
  }

  return {
    sidebarRoutes,
    loaded,
    generateRoutes,
    reset,
  }
})
