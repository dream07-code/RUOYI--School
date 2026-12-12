# WFIT 学分系统若依（RuoYi）重构实施计划

> **For agentic workers:** Executing inline in this session task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将现有 WFIT 创新创业学分申报审核系统原地重构为标准官方若依（RuoYi）多模块后端 + 对接若依协议的前端，保留 100% 业务功能、既有数据库数据与前端 Ant Design Vue 4 视觉效果，并启动运行通过端到端验证。

**Architecture:** 后端拆分为 5 模块 Maven 聚合工程（`ruoyi-common`、`ruoyi-system`、`ruoyi-framework`、`ruoyi-credit`、`ruoyi-admin`），使用 Spring Boot 3.5.3 + JDK 21 + Spring Security + JWT + MyBatis-Plus + Flyway（`V8__ruoyi_system_tables.sql` 创建标准 `sys_*` 表并同步存量 `user`）。前端保留 Ant Design Vue 4 页面样式与交互，底层切换为若依 `Authorization: Bearer` 鉴权、`/getInfo` + `/getRouters` 动态菜单、`v-hasPermi`/`v-hasRole` 权限指令及 `/credit/**` 接口。

**Tech Stack:** Java 21, Spring Boot 3.5.3, Spring Security, JJWT 0.12.6, MyBatis-Plus 3.5.7, Flyway, EasyExcel 4.0.3, Tencent COS/OCR, Spring AI 1.0.9, Vue 3.5, TypeScript 5.9, Vite 7, Pinia 3, Ant Design Vue 4.

**Spec:** `docs/superpowers/specs/2026-12-11-ruoyi-refactor-design.md`

## Global Constraints
- JDK 21 + Spring Boot 3.5.3（兼容现有 Spring AI / EasyExcel / COS / OCR 依赖）
- `sys_user` 严格保持官方若依 DDL，不新增私有业务列；与原 `user` 表按同主键（`sys_user.user_id = user.id`）双写同步
- 开发环境默认 `app.session.store=memory`（无需强依赖 Redis 启动），生产档 `app.session.store=redis`
- 强角色专属工作流接口使用 `@PreAuthorize("@ss.hasExactRole(...)")` 保持严格角色隔离；基础数据与管理接口使用 `@PreAuthorize("@ss.hasPermi(...)")`
- 保留原 `application-local.yml` 本地凭据文件不被破坏
- 前端页面视觉布局、文案、Ant Design Vue 组件与原版保持一致

---

### Task 1: 搭建父工程 POM 与 `ruoyi-common`、`ruoyi-system`、`ruoyi-framework` 核心模块

**Files:**
- Create: `backend/pom.xml`（重写为聚合父 POM）
- Create: `backend/ruoyi-common/pom.xml` 及 `com.ruoyi.common.*` 核心类（`AjaxResult`, `TableDataInfo`, `BaseController`, `LoginUser`, `SysUser`, `SysRole`, `SysMenu`, `SecurityUtils`, `PasswordChangePolicy`, `CacheStore`, `InMemoryCacheStore`, `RedisCacheStore`, `@Log`, `BusinessType`, `ServiceException`, `HttpStatus`, `Constants`, `ServletUtils`）
- Create: `backend/ruoyi-system/pom.xml` 及 `com.ruoyi.system.*`（`SysOperLog`, `SysLogininfor`, `SysUserRole`, `SysRoleMenu`, `RouterVo`, `MetaVo`, 对应 Mapper 与 Service）
- Create: `backend/ruoyi-framework/pom.xml` 及 `com.ruoyi.framework.*`（`SecurityConfig`, `JwtAuthenticationTokenFilter`, `MustChangePasswordFilter`, `AuthenticationEntryPointImpl`, `LogoutSuccessHandlerImpl`, `TokenService`, `SysLoginService`, `SysPermissionService`, `UserDetailsServiceImpl`, `PermissionService(@ss)`, `LogAspect`, `GlobalExceptionHandler`, `AsyncConfig`）

- [ ] **Step 1:** 备份原 `backend/src` 到临时迁移路径（确保 `application-local.yml` 安全保留），创建 5 个子模块目录。
- [ ] **Step 2:** 编写聚合 `backend/pom.xml` 和 `ruoyi-common` 模块全部代码。
- [ ] **Step 3:** 编写 `ruoyi-system` 模块实体、Mapper（MyBatis-Plus / 注解 SQL）、Service（含动态路由构建 `buildMenus`）。
- [ ] **Step 4:** 编写 `ruoyi-framework` 模块（Spring Security + JWT + `@ss` 权限校验 + 强制改密拦截 + `@Log` 切面 + 全局异常）。

---

### Task 2: 迁移全部学分业务至独立模块 `ruoyi-credit`

**Files:**
- Create: `backend/ruoyi-credit/pom.xml`
- Migrate & Refactor: 原 `com.wfit.stusys.*` -> `backend/ruoyi-credit/src/main/java/com/ruoyi/credit/**`

- [ ] **Step 1:** 将原业务代码迁入 `ruoyi-credit`，统一包名为 `com.ruoyi.credit.*`，移除原 Sa-Token 相关类（`SaTokenConfigure`, `StpInterfaceImpl`, `SessionStoreConfig`, `AuthController`, `AuthService`, `AuthServiceImpl`, `SecurityUtils`, `R`, `PageResult`, `GlobalExceptionHandler`, `StuSysApplication`）。
- [ ] **Step 2:** 改造全部 14 个业务 Controller：
  - 继承 `com.ruoyi.common.core.controller.BaseController`
  - 路由前缀统一为 `/credit/**`
  - 返回值统一为 `AjaxResult`（单对象/操作）与 `TableDataInfo`（分页，含 `rows` / `total` / `code: 200`）
  - 权限注解替换：`@SaCheckRole` -> `@PreAuthorize("@ss.hasPermi(...)")` 或 `@PreAuthorize("@ss.hasExactRole(...) and @ss.hasPermi(...)")`
  - 关键写操作补充 `@Log(title = "...", businessType = BusinessType.*)`
- [ ] **Step 3:** 改造 `DataScopeResolver`、`DataScopeSqlHandler`、`AccountServiceImpl`、`SystemAdminInitializer`、实现 `PasswordChangePolicy` 和 `UserProfileExtProvider`（在 `/getInfo` 中返回 `profile`、`mustChangePassword`、`role`），确保 `user` 与 `sys_user`/`sys_user_role` 双向同步。
- [ ] **Step 4:** 清理无用旧类，检查无任何 `cn.dev33.satoken` 或 `com.wfit.stusys` 残留引用。

---

### Task 3: 创建 `ruoyi-admin` 启动模块与 `V8__ruoyi_system_tables.sql`

**Files:**
- Create: `backend/ruoyi-admin/pom.xml`
- Create: `backend/ruoyi-admin/src/main/java/com/ruoyi/RuoYiApplication.java`
- Create: `backend/ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/SysLoginController.java`
- Create: `backend/ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/SysProfileController.java`
- Create: `backend/ruoyi-admin/src/main/java/com/ruoyi/web/controller/system/SysOperlogController.java`
- Migrate: `application.yml`, `application-prod.yml`, `application-local.yml.example`, `application-local.yml`, `db/migration/V1..V7`
- Create: `backend/ruoyi-admin/src/main/resources/db/migration/V8__ruoyi_system_tables.sql`

- [ ] **Step 1:** 编写 `ruoyi-admin` 启动类与系统控制器（`/login`, `/logout`, `/getInfo`, `/getRouters`, `/system/user/profile/updatePwd`, `/system/operlog/list`）。
- [ ] **Step 2:** 迁移并更新 `application.yml` / `application-prod.yml`（新增 `token` JWT 配置，移除 Sa-Token 配置，保留原有 MySQL / Flyway / COS / OCR / LLM 配置）。
- [ ] **Step 3:** 编写 `V8__ruoyi_system_tables.sql`：创建官方 `sys_user`、`sys_role`、`sys_menu`、`sys_user_role`、`sys_role_menu`、`sys_oper_log`、`sys_logininfor` 表，初始化 5 个角色、2000+ 号段菜单/按钮权限及角色菜单映射，并自动将存量 `user` 表数据同步到 `sys_user` 与 `sys_user_role`。
- [ ] **Step 4:** 执行 `cd backend && mvn clean compile -DskipTests` 验证全模块编译通过。

---

### Task 4: 前端若依化改造（100% 保留 Ant Design Vue 4 视觉与交互）

**Files:**
- Modify: `frontend/vite.config.ts`（代理 `/dev-api` -> `http://localhost:8080` 重写前缀，保留 `/files`）
- Create: `frontend/src/utils/auth.ts`, `frontend/src/utils/request.ts`
- Create: `frontend/src/directive/permission/hasPermi.ts`, `hasRole.ts`, `index.ts`
- Create: `frontend/src/store/modules/user.ts`, `permission.ts`
- Create: `frontend/src/api/login.ts`
- Refactor: `frontend/src/api/*.ts` -> 适配 `/credit/**` 与 `AjaxResult`/`TableDataInfo`
- Refactor: `frontend/src/layouts/BasicLayout.vue`, `frontend/src/router/index.ts`, `frontend/src/main.ts`, `frontend/src/views/LoginView.vue`, `frontend/src/views/ChangePasswordView.vue`
- Move/Keep: 业务视图归入 `frontend/src/views/credit/**`（保持所有模板/样式/交互原样）

- [ ] **Step 1:** 创建若依规范工具层（`auth.ts`, `request.ts`）、权限指令（`v-hasPermi`, `v-hasRole`）与 Pinia store（`user.ts`, `permission.ts`）。
- [ ] **Step 2:** 更新全部业务 API 调用路径为 `/credit/**`，将分页返回值 `TableDataInfo`（`rows`/`total`）统一适配为页面所需结构（零改动页面表格绑定）。
- [ ] **Step 3:** 将 `BasicLayout.vue` 侧边栏菜单改为由 `permissionStore`（`/getRouters`）驱动，视觉 DOM 与 CSS 100% 保持原样；更新路由守卫与图标映射。
- [ ] **Step 4:** 执行 `cd frontend && npm run build` 验证 TypeScript 类型检查与打包零错误。

---

### Task 5: 启动运行与端到端验证

- [ ] **Step 1:** 启动后端 `ruoyi-admin`（8080），确认 Flyway `V8` 迁移成功、无报错。
- [ ] **Step 2:** 启动前端 Vite（5173）。
- [ ] **Step 3:** 接口冒烟测试：`/login` -> `/getInfo` -> `/getRouters` -> 核心 `/credit/**` 分页/查询接口。
- [ ] **Step 4:** 浏览器验证登录、首页、侧栏菜单、业务页面视觉效果与原版一致，确认控制台无错误。
