/**
 * 科创中枢前端路由（挂载在若依 Layout 下，全部 hidden: true；
 * 侧边栏菜单入口由 sql/kechuang/02_ruoyi_menu.sql 注入 sys_menu 统一管理）。
 */
import Layout from '@/layout'

export const kechuangRoutes = [
  {
    path: '/kechuang',
    component: Layout,
    hidden: true,
    children: [
      // 个人区域
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('@/views/kechuang/member/DashboardView.vue'),
        meta: { title: '科创首页' },
      },
      {
        path: 'tutor',
        name: 'tutor',
        component: () => import('@/views/kechuang/tutor/TutorChatView.vue'),
        meta: { title: 'AI 助教' },
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('@/views/kechuang/member/ProfileView.vue'),
        meta: { title: '科创档案' },
      },
      {
        path: 'reports/daily',
        name: 'daily-reports',
        component: () => import('@/views/kechuang/member/DailyReportListView.vue'),
        meta: { title: '我的日报' },
      },
      {
        path: 'reports/daily/new',
        name: 'daily-report-new',
        component: () => import('@/views/kechuang/member/DailyReportEditView.vue'),
        meta: { title: '写日报', activeMenu: '/kechuang/reports/daily' },
      },
      {
        path: 'reports/daily/:reportId',
        name: 'daily-report-detail',
        component: () => import('@/views/kechuang/member/DailyReportEditView.vue'),
        meta: { title: '日报详情', activeMenu: '/kechuang/reports/daily' },
      },
      {
        path: 'reports/weekly',
        name: 'weekly-reports',
        component: () => import('@/views/kechuang/member/WeeklyReportListView.vue'),
        meta: { title: '我的周报' },
      },
      {
        path: 'reports/weekly/new',
        name: 'weekly-report-new',
        component: () => import('@/views/kechuang/member/WeeklyReportEditView.vue'),
        meta: { title: '写周报', activeMenu: '/kechuang/reports/weekly' },
      },
      {
        path: 'reports/weekly/:reportId',
        name: 'weekly-report-detail',
        component: () => import('@/views/kechuang/member/WeeklyReportEditView.vue'),
        meta: { title: '周报详情', activeMenu: '/kechuang/reports/weekly' },
      },
      {
        path: 'points',
        name: 'my-points',
        component: () => import('@/views/kechuang/member/MyPointsView.vue'),
        meta: { title: '我的积分' },
      },
      {
        path: 'rankings',
        name: 'rankings',
        component: () => import('@/views/kechuang/shared/RankingsView.vue'),
        meta: { title: '积分排行榜' },
      },

      // OJ 考核与题库
      {
        path: 'oj/assessments',
        name: 'oj-assessments',
        component: () => import('@/views/kechuang/oj/AssessmentListView.vue'),
        meta: { title: 'OJ 考核' },
      },
      {
        path: 'oj/assessments/new',
        name: 'oj-assessment-new',
        component: () => import('@/views/kechuang/oj/AssessmentEditView.vue'),
        meta: { title: '创建 OJ 考核', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/assessments/:assessmentId',
        name: 'oj-assessment-detail',
        component: () => import('@/views/kechuang/oj/AssessmentDetailView.vue'),
        meta: { title: 'OJ 考核详情', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/assessments/:assessmentId/edit',
        name: 'oj-assessment-edit',
        component: () => import('@/views/kechuang/oj/AssessmentEditView.vue'),
        meta: { title: '编辑 OJ 考核', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/assessments/:assessmentId/results',
        name: 'oj-assessment-results',
        component: () => import('@/views/kechuang/oj/AssessmentResultsView.vue'),
        meta: { title: 'OJ 考核结果', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/assessments/:assessmentId/quiz-review',
        name: 'oj-assessment-quiz-review',
        component: () => import('@/views/kechuang/oj/QuizReviewView.vue'),
        meta: { title: '填空阅卷', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/assessments/:assessmentId/paper',
        name: 'oj-assessment-paper',
        component: () => import('@/views/kechuang/oj/ExamPaperView.vue'),
        meta: { title: '考试试卷', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/problems',
        name: 'oj-problems',
        component: () => import('@/views/kechuang/oj/ProblemListView.vue'),
        meta: { title: 'OJ 题库' },
      },
      {
        path: 'oj/top100',
        name: 'oj-top100',
        component: () => import('@/views/kechuang/oj/LeetcodeTop100View.vue'),
        meta: { title: '力扣 Top 100', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/mistakes',
        name: 'oj-mistakes',
        component: () => import('@/views/kechuang/oj/MistakeBookView.vue'),
        meta: { title: '错题本' },
      },
      {
        path: 'oj/problems/new',
        name: 'oj-problem-new',
        component: () => import('@/views/kechuang/oj/ProblemEditView.vue'),
        meta: { title: '创建 OJ 题目', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/problems/:problemId',
        name: 'oj-problem-detail',
        component: () => import('@/views/kechuang/oj/ProblemDetailView.vue'),
        meta: { title: 'OJ 题目详情', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/problems/:problemId/edit',
        name: 'oj-problem-edit',
        component: () => import('@/views/kechuang/oj/ProblemEditView.vue'),
        meta: { title: '编辑 OJ 题目', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/problems/:problemId/practice',
        name: 'oj-practice-code',
        component: () => import('@/views/kechuang/oj/CodeSubmitView.vue'),
        meta: { title: 'OJ 题库练习', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/assessments/:assessmentId/problems/:problemId/solve',
        name: 'oj-submit-code',
        component: () => import('@/views/kechuang/oj/CodeSubmitView.vue'),
        meta: { title: 'OJ 代码提交', activeMenu: '/kechuang/oj/assessments' },
      },
      {
        path: 'oj/submissions',
        name: 'oj-submissions',
        component: () => import('@/views/kechuang/oj/SubmissionListView.vue'),
        meta: { title: 'OJ 提交记录' },
      },
      {
        path: 'oj/submissions/:submissionId',
        name: 'oj-submission-detail',
        component: () => import('@/views/kechuang/oj/SubmissionDetailView.vue'),
        meta: { title: 'OJ 提交详情', activeMenu: '/kechuang/oj/submissions' },
      },
      {
        path: 'oj/submissions/:submissionId/review',
        name: 'oj-submission-review',
        component: () => import('@/views/kechuang/oj/ReviewSubmissionView.vue'),
        meta: { title: 'OJ 人工批阅', activeMenu: '/kechuang/oj/submissions' },
      },
      {
        path: 'oj/submissions/:submissionId/report',
        name: 'oj-submission-report',
        component: () => import('@/views/kechuang/oj/SubmissionReportView.vue'),
        meta: { title: 'AI 批改报告', activeMenu: '/kechuang/oj/submissions' },
      },
      {
        // 题库练习的批改报告：仅学生本人，别人的练习记录后端返回 404（与不存在一致）。
        path: 'oj/practice-attempts/:attemptId/report',
        name: 'oj-practice-report',
        component: () => import('@/views/kechuang/oj/SubmissionReportView.vue'),
        meta: { title: 'AI 批改报告', activeMenu: '/kechuang/oj/problems' },
      },
      {
        path: 'oj/quiz-bank',
        name: 'oj-quiz-bank',
        component: () => import('@/views/kechuang/oj/QuizQuestionListView.vue'),
        meta: { title: '客观题库' },
      },
      {
        path: 'oj/quiz-bank/new',
        name: 'oj-quiz-new',
        component: () => import('@/views/kechuang/oj/QuizQuestionEditView.vue'),
        meta: { title: '创建客观题', activeMenu: '/kechuang/oj/quiz-bank' },
      },
      {
        path: 'oj/quiz-bank/:questionId/edit',
        name: 'oj-quiz-edit',
        component: () => import('@/views/kechuang/oj/QuizQuestionEditView.vue'),
        meta: { title: '编辑客观题', activeMenu: '/kechuang/oj/quiz-bank' },
      },

      // 管理端
      {
        path: 'admin',
        name: 'admin-dashboard',
        component: () => import('@/views/kechuang/admin/AdminDashboardView.vue'),
        meta: { title: '科创管理看板' },
      },
      {
        path: 'admin/announcements',
        name: 'admin-announcements',
        component: () => import('@/views/kechuang/admin/AnnouncementsManageView.vue'),
        meta: { title: '公告管理' },
      },
      {
        path: 'admin/members',
        name: 'admin-members',
        component: () => import('@/views/kechuang/admin/MemberListView.vue'),
        meta: { title: '成员管理' },
      },
      {
        path: 'admin/members/new',
        name: 'admin-member-create',
        component: () => import('@/views/kechuang/admin/MemberCreateView.vue'),
        meta: { title: '添加成员', activeMenu: '/kechuang/admin/members' },
      },
      {
        path: 'admin/members/batch-import',
        name: 'admin-member-batch-import',
        component: () => import('@/views/kechuang/admin/MemberBatchImportView.vue'),
        meta: { title: '批量导入成员', activeMenu: '/kechuang/admin/members' },
      },
      {
        path: 'admin/members/:memberId',
        name: 'admin-member-detail',
        component: () => import('@/views/kechuang/admin/MemberDetailView.vue'),
        meta: { title: '成员详情', activeMenu: '/kechuang/admin/members' },
      },
      {
        path: 'admin/leaders',
        name: 'admin-leaders',
        component: () => import('@/views/kechuang/admin/LeaderListView.vue'),
        meta: { title: '方向负责人管理' },
      },
      {
        path: 'admin/reports/daily',
        name: 'admin-daily-reports',
        component: () => import('@/views/kechuang/admin/ReportManageView.vue'),
        props: { reportType: 'DAILY' },
        meta: { title: '日报管理' },
      },
      {
        path: 'admin/reports/daily/review',
        name: 'admin-daily-report-review',
        component: () => import('@/views/kechuang/admin/ReportReviewView.vue'),
        props: { reportType: 'DAILY' },
        meta: { title: '日报批阅', activeMenu: '/kechuang/admin/reports/daily' },
      },
      {
        path: 'admin/reports/weekly',
        name: 'admin-weekly-reports',
        component: () => import('@/views/kechuang/admin/ReportManageView.vue'),
        props: { reportType: 'WEEKLY' },
        meta: { title: '周报管理' },
      },
      {
        path: 'admin/reports/weekly/review',
        name: 'admin-weekly-report-review',
        component: () => import('@/views/kechuang/admin/ReportReviewView.vue'),
        props: { reportType: 'WEEKLY' },
        meta: { title: '周报批阅', activeMenu: '/kechuang/admin/reports/weekly' },
      },
      {
        path: 'admin/points',
        name: 'admin-points',
        component: () => import('@/views/kechuang/admin/PointLedgerView.vue'),
        meta: { title: '积分流水管理' },
      },
      {
        path: 'admin/audits',
        name: 'admin-audits',
        component: () => import('@/views/kechuang/admin/AuditListView.vue'),
        meta: { title: '操作审计记录' },
      },
    ],
  },
]
