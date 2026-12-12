import type { Directive } from 'vue'
import { useUserStore } from '@/store/modules/user'

const SUPER_ADMIN = 'SYSTEM_ADMIN'

export const hasRole: Directive<HTMLElement, string[]> = {
  mounted(el, binding) {
    const { value } = binding
    if (Array.isArray(value) && value.length > 0) {
      const roles = useUserStore().roles
      const hasRoleFlag = roles.some(
        (role) => role === SUPER_ADMIN || value.includes(role),
      )
      if (!hasRoleFlag) {
        el.parentNode?.removeChild(el)
      }
    }
  },
}
