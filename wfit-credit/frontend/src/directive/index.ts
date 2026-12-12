import type { App } from 'vue'
import { hasPermi } from '@/directive/permission/hasPermi'
import { hasRole } from '@/directive/permission/hasRole'

export function registerDirectives(app: App): void {
  app.directive('hasPermi', hasPermi)
  app.directive('hasRole', hasRole)
}
