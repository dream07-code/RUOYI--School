import type { Role } from '@/types/api'

/** 角色中文标签（SPEC.md 3.1） */
export const ROLE_LABELS: Record<Role, string> = {
  STUDENT: '学生',
  TEACHER: '班主任',
  COLLEGE_ADMIN: '学院管理员',
  STUDENT_AFFAIRS_ADMIN: '学生处管理员',
  SYSTEM_ADMIN: '系统管理员',
}

export function roleLabel(role?: Role | null): string {
  return role ? (ROLE_LABELS[role] ?? role) : ''
}
