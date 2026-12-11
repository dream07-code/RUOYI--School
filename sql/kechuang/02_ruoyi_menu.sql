-- =============================================================================
-- 科创中枢（ruoyi-kechuang）若依菜单初始化脚本
-- 菜单 ID 区间：3000 ~ 3099（与若依自带菜单及同学其他模块互不冲突）
-- 请在导入若依基础库脚本（sql/ry_*.sql）之后执行本脚本。
-- =============================================================================

-- 一级目录：科创中枢
INSERT INTO sys_menu VALUES (3000, '科创中枢', 0, 5, 'kechuang', NULL, '', '', 1, 0, 'M', '0', '0', '', 'education', 'admin', sysdate(), '', NULL, '科创中枢业务模块目录');

-- 二级菜单：个人与学习
INSERT INTO sys_menu VALUES (3001, '科创首页', 3000, 1, 'dashboard', 'kechuang/member/DashboardView', '', '', 1, 0, 'C', '0', '0', '', 'dashboard', 'admin', sysdate(), '', NULL, '学员/负责人科创首页');
INSERT INTO sys_menu VALUES (3002, 'AI 助教', 3000, 2, 'tutor', 'kechuang/tutor/TutorChatView', '', '', 1, 0, 'C', '0', '0', '', 'message', 'admin', sysdate(), '', NULL, 'AI 编程学习助教');
INSERT INTO sys_menu VALUES (3003, '我的日报', 3000, 3, 'reports/daily', 'kechuang/member/DailyReportListView', '', '', 1, 0, 'C', '0', '0', '', 'edit', 'admin', sysdate(), '', NULL, '每日学习日报');
INSERT INTO sys_menu VALUES (3004, '我的周报', 3000, 4, 'reports/weekly', 'kechuang/member/WeeklyReportListView', '', '', 1, 0, 'C', '0', '0', '', 'documentation', 'admin', sysdate(), '', NULL, '每周学习周报');
INSERT INTO sys_menu VALUES (3005, '我的积分', 3000, 5, 'points', 'kechuang/member/MyPointsView', '', '', 1, 0, 'C', '0', '0', '', 'star', 'admin', sysdate(), '', NULL, '个人积分明细');
INSERT INTO sys_menu VALUES (3006, '积分排行榜', 3000, 6, 'rankings', 'kechuang/shared/RankingsView', '', '', 1, 0, 'C', '0', '0', '', 'chart', 'admin', sysdate(), '', NULL, '科创空间积分排行榜');

-- 二级菜单：OJ 实训与考核
INSERT INTO sys_menu VALUES (3010, 'OJ 考核', 3000, 10, 'oj/assessments', 'kechuang/oj/AssessmentListView', '', '', 1, 0, 'C', '0', '0', '', 'skill', 'admin', sysdate(), '', NULL, '在线编程考核');
INSERT INTO sys_menu VALUES (3011, 'OJ 题库', 3000, 11, 'oj/problems', 'kechuang/oj/ProblemListView', '', '', 1, 0, 'C', '0', '0', '', 'code', 'admin', sysdate(), '', NULL, '在线编程题库');
INSERT INTO sys_menu VALUES (3012, '提交记录', 3000, 12, 'oj/submissions', 'kechuang/oj/SubmissionListView', '', '', 1, 0, 'C', '0', '0', '', 'list', 'admin', sysdate(), '', NULL, 'OJ 代码提交记录');
INSERT INTO sys_menu VALUES (3013, '错题本', 3000, 13, 'oj/mistakes', 'kechuang/oj/MistakeBookView', '', '', 1, 0, 'C', '0', '0', '', 'bug', 'admin', sysdate(), '', NULL, '个人编程错题本');
INSERT INTO sys_menu VALUES (3014, '客观题库', 3000, 14, 'oj/quiz-bank', 'kechuang/oj/QuizQuestionListView', '', '', 1, 0, 'C', '0', '0', '', 'form', 'admin', sysdate(), '', NULL, '客观题库管理');

-- 二级菜单：空间管理
INSERT INTO sys_menu VALUES (3020, '管理看板', 3000, 20, 'admin', 'kechuang/admin/AdminDashboardView', '', '', 1, 0, 'C', '0', '0', '', 'monitor', 'admin', sysdate(), '', NULL, '学院管理员总览看板');
INSERT INTO sys_menu VALUES (3021, '成员管理', 3000, 21, 'admin/members', 'kechuang/admin/MemberListView', '', '', 1, 0, 'C', '0', '0', '', 'peoples', 'admin', sysdate(), '', NULL, '科创空间成员管理');
INSERT INTO sys_menu VALUES (3022, '负责人管理', 3000, 22, 'admin/leaders', 'kechuang/admin/LeaderListView', '', '', 1, 0, 'C', '0', '0', '', 'user', 'admin', sysdate(), '', NULL, '方向负责人授权管理');
INSERT INTO sys_menu VALUES (3023, '公告管理', 3000, 23, 'admin/announcements', 'kechuang/admin/AnnouncementsManageView', '', '', 1, 0, 'C', '0', '0', '', 'guide', 'admin', sysdate(), '', NULL, '科创空间公告管理');
INSERT INTO sys_menu VALUES (3024, '日报管理', 3000, 24, 'admin/reports/daily', 'kechuang/admin/ReportManageView', '{"reportType":"DAILY"}', '', 1, 0, 'C', '0', '0', '', 'date', 'admin', sysdate(), '', NULL, '日报统计与批阅');
INSERT INTO sys_menu VALUES (3025, '周报管理', 3000, 25, 'admin/reports/weekly', 'kechuang/admin/ReportManageView', '{"reportType":"WEEKLY"}', '', 1, 0, 'C', '0', '0', '', 'date-range', 'admin', sysdate(), '', NULL, '周报统计与批阅');
INSERT INTO sys_menu VALUES (3026, '积分流水', 3000, 26, 'admin/points', 'kechuang/admin/PointLedgerView', '', '', 1, 0, 'C', '0', '0', '', 'money', 'admin', sysdate(), '', NULL, '全量积分流水查询');
INSERT INTO sys_menu VALUES (3027, '审计记录', 3000, 27, 'admin/audits', 'kechuang/admin/AuditListView', '', '', 1, 0, 'C', '0', '0', '', 'log', 'admin', sysdate(), '', NULL, '科创模块操作审计日志');
