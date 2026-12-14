/**
 * 学分申报前端路由（挂载在若依 Layout 下，全部 hidden: true）。
 *
 * <p>侧边栏入口由 sql/credit/02_ruoyi_menu.sql 注入 sys_menu 统一管理（3100~3199）；
 * 这里只登记需要动态参数、无法用菜单表达的详情页路由。
 */
import Layout from '@/layout'

export const creditRoutes = [
  {
    path: '/credit',
    component: Layout,
    hidden: true,
    children: [
      {
        path: 'my-applications/new',
        name: 'CreditApplicationNew',
        component: () => import('@/views/credit/student/ApplicationFormView.vue'),
        meta: { title: '新建申报', activeMenu: '/credit/my-applications' },
      },
      {
        path: 'my-applications/:id/edit',
        name: 'CreditApplicationEdit',
        component: () => import('@/views/credit/student/ApplicationFormView.vue'),
        meta: { title: '修改申报', activeMenu: '/credit/my-applications' },
      },
    ],
  },
]
