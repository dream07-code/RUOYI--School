/** 角色中文标签 */
export const ROLE_LABELS = {
  STUDENT: '学生',
  TEACHER: '班主任',
  COLLEGE_ADMIN: '学院管理员',
  STUDENT_AFFAIRS_ADMIN: '学生处管理员',
  SYSTEM_ADMIN: '系统管理员',
}

export function roleLabel(role) {
  return role ? (ROLE_LABELS[role] ?? role) : ''
}
