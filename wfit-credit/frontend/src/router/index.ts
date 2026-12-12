import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'

import { usePermissionStore } from '@/store/modules/permission'
import { useUserStore } from '@/store/modules/user'
import type { Role } from '@/types/api'

declare module 'vue-router' {
  interface RouteMeta {
    /** 免登录访问 */
    public?: boolean
    /** 允许访问的角色；不填表示任何已登录角色 */
    roles?: Role[]
    title?: string
  }
}

const routes: RouteRecordRaw[] = [
  {
    path: '/login',
    name: 'login',
    component: () => import('@/views/LoginView.vue'),
    meta: { public: true, title: '登录' },
  },
  {
    path: '/change-password',
    name: 'change-password',
    component: () => import('@/views/ChangePasswordView.vue'),
    meta: { title: '修改密码' },
  },
  {
    path: '/',
    component: () => import('@/layouts/BasicLayout.vue'),
    children: [
      {
        path: '',
        name: 'home',
        component: () => import('@/views/HomeView.vue'),
        meta: { title: '首页' },
      },
      {
        path: '403',
        name: 'forbidden',
        component: () => import('@/views/ForbiddenView.vue'),
        meta: { title: '无权限' },
      },
      {
        path: 'my-applications',
        name: 'my-applications',
        component: () => import('@/views/credit/student/MyApplicationsView.vue'),
        meta: { title: '我的申报', roles: ['STUDENT'] },
      },
      {
        path: 'my-applications/new',
        name: 'my-application-new',
        component: () => import('@/views/credit/student/ApplicationFormView.vue'),
        meta: { title: '新建申报', roles: ['STUDENT'] },
      },
      {
        path: 'my-applications/:id/edit',
        name: 'my-application-edit',
        component: () => import('@/views/credit/student/ApplicationFormView.vue'),
        meta: { title: '修改申报', roles: ['STUDENT'] },
      },
      {
        path: 'audits/teacher',
        name: 'teacher-audits',
        component: () => import('@/views/credit/teacher/TeacherAuditView.vue'),
        meta: { title: '审核中心', roles: ['TEACHER'] },
      },
      {
        path: 'audits/college',
        name: 'college-audits',
        component: () => import('@/views/credit/college/CollegeAuditView.vue'),
        meta: { title: '学院审核', roles: ['COLLEGE_ADMIN'] },
      },
      {
        path: 'audits/college/anomalies',
        name: 'college-anomalies',
        component: () => import('@/views/credit/college/CollegeAuditView.vue'),
        props: { abnormalOnly: true },
        meta: { title: '异常与不通过', roles: ['COLLEGE_ADMIN'] },
      },
      {
        path: 'audits/affairs',
        name: 'affairs-audits',
        component: () => import('@/views/credit/affairs/AffairsAuditView.vue'),
        meta: { title: '学分认定终审', roles: ['STUDENT_AFFAIRS_ADMIN'] },
      },
      {
        path: 'audits/affairs/credit-grants',
        name: 'credit-grants',
        component: () => import('@/views/credit/affairs/CreditGrantView.vue'),
        meta: { title: '批量加分', roles: ['STUDENT_AFFAIRS_ADMIN'] },
      },
      {
        path: 'admin/colleges',
        name: 'admin-colleges',
        component: () => import('@/views/credit/admin/CollegeView.vue'),
        meta: { title: '学院管理', roles: ['STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
      {
        path: 'admin/classes',
        name: 'admin-classes',
        component: () => import('@/views/credit/admin/ClassView.vue'),
        meta: { title: '班级管理', roles: ['STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
      {
        path: 'admin/teachers',
        name: 'admin-teachers',
        component: () => import('@/views/credit/admin/TeacherView.vue'),
        meta: { title: '教师管理', roles: ['STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
      {
        path: 'admin/students',
        name: 'admin-students',
        component: () => import('@/views/credit/admin/StudentView.vue'),
        meta: { title: '学生与学分', roles: ['TEACHER', 'COLLEGE_ADMIN', 'STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
      {
        path: 'admin/semesters',
        name: 'admin-semesters',
        component: () => import('@/views/credit/admin/SemesterView.vue'),
        meta: { title: '学期管理', roles: ['STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
      {
        path: 'admin/competitions',
        name: 'admin-competitions',
        component: () => import('@/views/credit/admin/CompetitionView.vue'),
        meta: { title: '竞赛目录', roles: ['STUDENT_AFFAIRS_ADMIN', 'SYSTEM_ADMIN'] },
      },
    ],
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'not-found',
    component: () => import('@/views/NotFoundView.vue'),
    meta: { public: true, title: '页面不存在' },
  },
]

const router = createRouter({
  history: createWebHistory(import.meta.env.BASE_URL),
  routes,
})

router.beforeEach(async (to) => {
  const userStore = useUserStore()
  const permissionStore = usePermissionStore()

  if (to.meta.public) {
    return true
  }
  if (!userStore.isLoggedIn) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }

  let current
  try {
    current = await userStore.ensureLoaded()
  } catch {
    return false
  }
  if (!current) {
    return { name: 'login' }
  }

  if (!permissionStore.loaded) {
    try {
      await permissionStore.generateRoutes()
    } catch {
      /* 若菜单拉取失败，由 request 拦截器处理或继续放行 */
    }
  }

  if (current.mustChangePassword && to.name !== 'change-password') {
    return { name: 'change-password' }
  }
  if (!current.mustChangePassword && to.name === 'change-password' && !to.query.forced) {
    return true
  }
  if (to.meta.roles && current.role && !to.meta.roles.includes(current.role)) {
    return { name: 'forbidden' }
  }
  return true
})

router.afterEach((to) => {
  const title = to.meta.title
  document.title = title ? `${title} · 创新创业工程学分申报审核系统` : '创新创业工程学分申报审核系统'
})

export default router
