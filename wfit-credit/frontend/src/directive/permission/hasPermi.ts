import type { Directive } from 'vue'
import { useUserStore } from '@/store/modules/user'

const ALL_PERMISSION = '*:*:*'

export const hasPermi: Directive<HTMLElement, string[]> = {
  mounted(el, binding) {
    const { value } = binding
    if (Array.isArray(value) && value.length > 0) {
      const permissions = useUserStore().permissions
      const hasPermission = permissions.some(
        (permission) => permission === ALL_PERMISSION || value.includes(permission),
      )
      if (!hasPermission) {
        el.parentNode?.removeChild(el)
      }
    }
  },
}
