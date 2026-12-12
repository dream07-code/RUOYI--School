# WFIT 创新创业学分申报审核系统 — 若依（RuoYi）重构设计文档

## 1. 背景与目标

### 1.1 业务意图（Why）
本项目为潍坊理工学院「创新创业实践学分申报审核系统」，目前为独立前后端分离项目（Spring Boot 3.5 + MyBatis-Plus + Sa-Token + Vue 3 + Ant Design Vue 4）。
学校学院现有的智慧管理系统基于 **若依（RuoYi）** 框架建设，本项目后续需要作为业务模块并入该智慧管理系统。因此需要在当前仓库原地完成若依架构重构，并在重构后可直接编译运行。

### 1.2 核心目标
1. **后端对齐标准官方若依多模块架构**：拆分为 `ruoyi-common`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-credit`（独立学分业务模块）、`ruoyi-admin`，采用 Spring Security + JWT、`sys_user`/`sys_role`/`sys_menu`/`sys_oper_log` 权限与日志体系、`@PreAuthorize("@ss.hasPermi(...)")`、`@Log`、`AjaxResult`/`TableDataInfo`。后期接入学校系统时，可将 `ruoyi-credit` 模块与菜单初始化 SQL 直接迁入。
2. **业务功能与现有数据 100% 无损保留**：五类角色（学生、班主任、学院管理员、学工处管理员、系统管理员）、三级审核流、AI 审核（本地启发式 / 腾讯云 OCR + Spring AI 大模型）、COS/本地附件存储、批量加分、Excel 导入导出、数据权限隔离（`DataScope`）和已有 MySQL 数据库记录全部保留。
3. **前端视觉与交互效果尽可能 100% 一致**：保留现有 Ant Design Vue 4 页面组件与布局样式（`#001529` 顶栏、200px 浅色侧边栏、移动端抽屉、各页面表格/抽屉/表单），同时底层接入若依的 Bearer Token 鉴权、`/getInfo` + `/getRouters` 动态菜单、权限指令（`v-hasPermi` / `v-hasRole`）与标准响应协议。
4. **重构后本地可一键启动并完成全链路验证**：后端与前端均能正常构建、启动并通过核心流程验收。

### 1.3 非目标（Non-Goals）
- 不将前端 UI 组件库从 Ant Design Vue 4 重写为 Element Plus。
- 不引入若依代码生成器（`ruoyi-generator`）或定时任务调度模块（`ruoyi-quartz`），避免无用依赖膨胀。
- 不修改现有业务表（`student`、`teacher`、`college`、`class`、`semester`、`competition`、`credit_rule`、`application`、`audit_record`、`ai_audit_result`、`student_credit_grant`）的既有业务语义与数据。

### 1.4 反目标（Anti-Goals）
- 不能因为重构导致现有 `application-local.yml` 中的 MySQL 库数据丢失或无法登录。
- 不能强依赖本地必须手动启动 Redis 才能运行开发模式（应兼容 Redis 与内存降级双模式，与当前 `app.session.store` 保持一致）。
- 不能改变前端现有页面的视觉布局、文案和交互流程。

---

## 2. 方案选型（Approaches）

在确定重构路线前评估了 3 个方案：

| 方案 | 说明 | 权衡 |
|------|------|------|
| **方案 A（已选）**：标准官方若依后端底座 + 前端保留 Ant Design Vue 视觉层 | 后端按官方若依多模块（Spring Security + JWT + `sys_*` 表 + 独立 `ruoyi-credit` 模块）重构，底层保留 Spring Boot 3 + JDK 21；前端保留 Ant Design Vue 4 视图，接入若依鉴权/动态菜单/指令规范。 | 后端契合高校最主流的官方若依底座且 `ruoyi-credit` 可直接拔插；前端视觉几乎 100% 还原当前效果；后期若学校前端为 Element Plus 仅需处理前端挂接。 |
| 方案 B：全量官方 RuoYi-Vue3（Element Plus 1:1 复刻前端） | 后端同方案 A，前端全部用 Element Plus 重写 15 个页面和 3 个组件。 | 与 RuoYi-Vue3 前端 100% 同源，但改动面极大，且组件差异导致外观只能做到高度相似而非一模一样。 |
| 方案 C：RuoYi-Vue-Plus 5.x（Sa-Token + MyBatis-Plus） | 后端按 RuoYi-Vue-Plus 5.x 多模块重构，沿用 Sa-Token。 | 与现有代码最同源，但如果学校采用经典官方若依（Spring Security），后期接入仍需二次改造鉴权与基类。 |

用户确认采用 **方案 A**。

---

## 3. 架构设计

### 3.1 后端多模块结构（`backend/`）

保留 Spring Boot `3.5.3` + JDK `21` + MyBatis-Plus `3.5.7` + Flyway + EasyExcel + 腾讯云 COS/OCR + Spring AI，将原单模块 `backend/` 重构为标准若依 5 模块 Maven 聚合工程：

```text
backend/
├── pom.xml                        # 父工程 POM（依赖版本集中管理）
├── ruoyi-common/                  # 公共基础模块（com.ruoyi.common.*）
│   ├── annotation/                # @Log 等注解
│   ├── constant/                  # Constants, HttpStatus, CacheConstants
│   ├── core/
│   │   ├── controller/            # BaseController
│   │   ├── domain/                # AjaxResult, BaseEntity, LoginUser, SysUser, SysRole, SysMenu
│   │   ├── page/                  # TableDataInfo, PageDomain
│   │   └── redis/                 # CacheStore 接口 + RedisCache + InMemoryCache（本地降级）
│   ├── enums/                     # BusinessType, OperatorType
│   ├── exception/                 # ServiceException
│   └── utils/                     # SecurityUtils, StringUtils, ServletUtils
├── ruoyi-framework/               # 框架核心模块（com.ruoyi.framework.*）
│   ├── aspectj/                   # LogAspect（@Log 切面写入 sys_oper_log）
│   ├── config/                    # SecurityConfig, MybatisPlusConfig, AsyncConfig, ResourcesConfig
│   ├── security/
│   │   ├── filter/                # JwtAuthenticationTokenFilter, MustChangePasswordFilter
│   │   └── handle/                # AuthenticationEntryPointImpl, LogoutSuccessHandlerImpl
│   └── web/
│       ├── exception/             # GlobalExceptionHandler（统一返回 AjaxResult）
│       └── service/               # SysLoginService, TokenService, SysPermissionService,
│                                  # UserDetailsServiceImpl, PermissionService(@ss)
├── ruoyi-system/                  # 系统管理模块（com.ruoyi.system.*）
│   ├── domain/                    # SysOperLog, SysLogininfor, SysUserRole, SysRoleMenu, RouterVo, MetaVo
│   ├── mapper/                    # SysUserMapper, SysRoleMapper, SysMenuMapper, SysOperLogMapper, SysLogininforMapper
│   └── service/                   # ISysUserService, ISysRoleService, ISysMenuService, ISysOperLogService, ISysLogininforService
├── ruoyi-credit/                  # 独立学分业务模块（com.ruoyi.credit.*）
│   ├── ai/                        # OCR / LLM 审核流水线（原 com.wfit.stusys.ai）
│   ├── bootstrap/                 # SystemAdminInitializer（同步初始化 sys_user 与 user）
│   ├── common/                    # ErrorCode, BizException, ExcelSupport, PageSupport, TemplateImportListener
│   ├── config/                    # AppProperties, LocalStorageWebConfig, OpenAiConfig
│   ├── controller/                # 14 个业务 Controller（继承 BaseController，使用 @PreAuthorize + @Log）
│   ├── domain/                    # entity / dto / vo / enums
│   ├── mapper/                    # 业务 Mapper（沿用 MyBatis-Plus BaseMapper）
│   ├── security/                  # DataScope, DataScopeContext, DataScopeResolver, DataScopeSqlHandler, DataScopeClearFilter
│   ├── service/                   # 全部业务 Service 及 Impl（AccountService 同步维护 sys_user 与 sys_user_role）
│   └── storage/                   # StorageProvider, LocalDiskStorageProvider, CosStorageProvider
└── ruoyi-admin/                   # 启动入口模块（com.ruoyi.*）
    ├── src/main/java/com/ruoyi/
    │   ├── RuoYiApplication.java
    │   └── web/controller/system/ # SysLoginController, SysProfileController, SysOperlogController
    └── src/main/resources/
        ├── application.yml
        ├── application-prod.yml
        ├── application-local.yml.example
        ├── application-local.yml  # (.gitignore 忽略，保留用户原本地配置)
        └── db/migration/          # V1~V7 原脚本保留 + 新增 V8__ruoyi_system_tables.sql
```

### 3.2 认证、权限与数据隔离设计

#### 3.2.1 认证（Spring Security + JWT）
- 使用 `jjwt`（`io.jsonwebtoken`）生成和校验 JWT，令牌以 `Authorization: Bearer <token>` 请求头传递。
- `TokenService` 将 `LoginUser` 缓存至 `CacheStore`：
  - `app.session.store=memory`（开发默认）：使用内存 `ConcurrentHashMap`（带过期清理），本地无需额外启动 Redis 即可运行。
  - `app.session.store=redis`（生产默认）：使用 `RedisTemplate`，支持重启不掉线与多实例部署。
- 登录失败限流复用现有 `LoginAttemptLimiter`（内存 / Redis 双实现），并记录登录日志到 `sys_logininfor`。
- **首次登录强制修改密码（`mustChangePassword`）**：
  - `MustChangePasswordFilter`（位于 `JwtAuthenticationTokenFilter` 之后）通过 `ruoyi-common` 中的轻量 SPI 接口 `PasswordChangePolicy`（由 `ruoyi-credit` 实现并读取 `user.must_change_password`）判断当前用户是否须强制改密，使 `ruoyi-framework` 保持纯官方通用结构。
  - 为 `true` 时仅放行 `/getInfo`、`/logout`、`/system/user/profile/updatePwd`，其余请求返回 `code = 40305` 的 `AjaxResult`，与前端强制改密跳转无缝衔接。
  - 注：当前密码哈希已使用 BCrypt（`spring-security-crypto`），与若依 `BCryptPasswordEncoder` 完全兼容，老账号密码无需重置。

#### 3.2.2 角色、菜单权限与双表同步策略（`sys_user` / `sys_role` / `sys_menu`）
在 Flyway 迁移 `V8__ruoyi_system_tables.sql` 中创建**严格遵循官方标准 DDL** 的若依系统表：`sys_user`、`sys_role`、`sys_menu`、`sys_user_role`、`sys_role_menu`、`sys_oper_log`、`sys_logininfor`（不在 `sys_user` 上私自加业务字段，避免后期并入学校数据库时需改动学校既有 `sys_user` 表结构），并内置：

1. **5 个标准角色（`sys_role`）**：
   - `role_id=1`, `role_key='SYSTEM_ADMIN'`, `role_name='系统管理员'`（权限 `*:*:*`）
   - `role_id=2`, `role_key='STUDENT_AFFAIRS_ADMIN'`, `role_name='学工处管理员'`
   - `role_id=3`, `role_key='COLLEGE_ADMIN'`, `role_name='学院管理员'`
   - `role_id=4`, `role_key='TEACHER'`, `role_name='班主任'`
   - `role_id=5`, `role_key='STUDENT'`, `role_name='学生'`

2. **菜单与权限标识（`sys_menu`）**：
   - 首页（所有角色可见）
   - 学生：`我的申报`（`credit:application:list`、`credit:application:add`、`credit:application:edit`、`credit:application:remove`、`credit:upload:use`）
   - 班主任：`审核中心`（`credit:audit:teacher`）、`学生与学分`（`credit:student:list`、`credit:student:import`）
   - 学院管理员：`学院审核`（`credit:audit:college`）、`异常与不通过`（`credit:audit:college`）、`学生与学分`（`credit:student:list`）、学院导出（`credit:export:college`）
   - 学工处管理员：`学分认定终审`（`credit:audit:affairs`）、`批量加分`（`credit:grant:list`、`credit:grant:add`、`credit:grant:remove`）、`学院管理`（`credit:college:*`）、`班级管理`（`credit:class:*`）、`教师管理`（`credit:teacher:*`）、`学生与学分`（`credit:student:*`）、`学期管理`（`credit:semester:*`）、`竞赛目录`（`credit:competition:*`）、导出（`credit:export:affairs`）、AI 审核触发（`credit:ai:manage`）
   - 系统管理员：隐性配置（不渲染任何侧栏业务入口，保持与原 `BasicLayout.vue` 一致，通过直连 URL 访问管理页与操作日志 `system:operlog:list`）。

3. **鉴权注解分层策略（防止超管误入强档案依赖的工作流接口）**：
   - **基础数据与管理类接口**（学院、班级、教师、学生、学期常规维护、竞赛目录、AI 审核管理、操作日志）：统一使用 `@PreAuthorize("@ss.hasPermi('credit:...')")`，`SYSTEM_ADMIN`（`*:*:*`）按标准若依语义天然放行。
   - **强角色/档案专属工作流接口**（学生申报 `ApplicationController`、附件上传 `UploadController`、三级审核队列 `AuditController`、按角色导出 `ExportController`、批量加分 `CreditGrantController`、学期重开 `SemesterController#reopen`）：保留严格角色隔离，使用 `@PreAuthorize("@ss.hasExactRole('STUDENT') and @ss.hasPermi('credit:application:list')")`（`hasExactRole` 严格校验真实角色、不被 `*:*:*` 绕过），防止没有学生/班主任/学院档案的 `SYSTEM_ADMIN` 误触导致业务异常。

4. **现有 `user` 表与 `sys_user` 表的职责划分与双写同步**：
   - `sys_user` + `sys_role` + `sys_user_role` 作为**登录认证与菜单/按钮权限的唯一真源**；原 `user` 表作为 `ruoyi-credit` 的扩展档案表，保留 `college_id`、`must_change_password`、`role` 等业务元数据，并与 `sys_user` 保持相同主键（`sys_user.user_id = user.id`）。
   - `V8__ruoyi_system_tables.sql` 自动将现有 `user` 表中的全部存量用户同步写入 `sys_user` 和 `sys_user_role`，确保现有数据库中的全部账号立即可用且所有业务外键（`student.user_id`、`teacher.user_id`、`audit_record.auditor_id` 等）完全对齐。
   - `AccountServiceImpl`、`SysProfileController`、`SystemAdminInitializer` 在创建/修改/停用账号或修改密码时，同步维护 `sys_user`、`sys_user_role` 与 `user` 表，确保主键一致、无数据漂移。

5. **操作日志并行策略**：
   - 引入标准若依 `@Log` 注解 + `LogAspect`，将 Controller 层 HTTP 操作日志写入 `sys_oper_log`（通过 `GET /system/operlog/list` 查询）。
   - 保留原有 `OperationLogService` 与 `operation_log` 表（通过 `GET /credit/logs` 查询），继续记录 `AUDIT_TEACHER_SUBMIT`、`STUDENT_CREDIT_GRANT`、`DATA_SCOPE_DENIED` 等细粒度领域审计事件，互不覆盖。

#### 3.2.3 数据权限（`DataScope`）
- 保留现有的 MyBatis-Plus 拦截器 `DataScopeSqlHandler` 与 `DataScopeResolver`（按 `STUDENT`=`SELF`、`TEACHER`=`CLASS`、`COLLEGE_ADMIN`=`COLLEGE`、`STUDENT_AFFAIRS_ADMIN`/`SYSTEM_ADMIN`=`ALL` 进行 SQL 级行过滤）。
- 将其内部对 `Sa-Token` 的调用切换为 `com.ruoyi.common.utils.SecurityUtils.getUserId()`（非 Web 线程安全返回 `null`）。

### 3.3 接口规范与响应协议

> **直接切换策略**：本次为原地彻底若依化重构，直接切换为标准若依路径（`/login`、`/getInfo`、`/getRouters`、`/system/**`、`/credit/**`）、Bearer Token 与 `AjaxResult`/`TableDataInfo`，不保留旧版 `/api/**` 与 `satoken` 兼容层。

#### 3.3.1 统一响应格式（标准若依）
- 单对象/操作响应：`AjaxResult`
  ```json
  { "code": 200, "msg": "操作成功", "data": { ... } }
  ```
- 分页响应：`TableDataInfo`
  ```json
  { "code": 200, "msg": "查询成功", "rows": [ ... ], "total": 128 }
  ```
- 错误响应：HTTP 200 或对应状态码 + `{ "code": 401/403/500/业务码, "msg": "错误说明" }`；`40305` 专门用于首次登录强制修改密码。

#### 3.3.2 接口路径规范
- **系统认证与菜单（`ruoyi-admin`）**：
  - `POST /login`（兼容 `account` 或 `username` 字段入参）
  - `POST /logout`
  - `GET /getInfo`（返回 `user`、`roles`、`permissions`、`profile`、`mustChangePassword`）
  - `GET /getRouters`（返回基于 `sys_menu` 的动态路由树）
  - `PUT /system/user/profile/updatePwd`
  - `GET /system/operlog/list`
- **学分业务模块（`ruoyi-credit`）**：统一使用 `/credit/**` 前缀：
  - `/credit/applications/**`
  - `/credit/audits/**`
  - `/credit/credit-grants/**`
  - `/credit/colleges/**`
  - `/credit/classes/**`
  - `/credit/teachers/**`
  - `/credit/students/**`
  - `/credit/semesters/**`
  - `/credit/competitions/**`
  - `/credit/options/**`
  - `/credit/exports/**`
  - `/credit/uploads/**`（含本地上传 `/credit/uploads/local/**`）
  - `/credit/ai-audit/**`

### 3.4 前端重构设计（`frontend/`）

#### 3.4.1 视觉 100% 保留策略
- 继续使用 **Vue 3.5 + TypeScript + Vite 7 + Pinia 3 + Ant Design Vue 4**。
- 原有 15 个页面视图、3 个业务组件（`AiReasonList.vue`、`ApplicationDetailDrawer.vue`、`ExcelImporter.vue`）、`BasicLayout.vue` 的 DOM 结构、CSS 样式、配色（`#001529` 顶栏、200px 浅色侧边栏、移动端抽屉）、文案和交互逻辑**不做视觉改动**。

#### 3.4.2 若依前端规范改造
- **目录按若依约定重组**：
  - `src/utils/auth.ts`：Token 管理（`Admin-Token`）。
  - `src/utils/request.ts`：若依 Axios 封装（`baseURL: import.meta.env.VITE_APP_BASE_API` 默认 `/dev-api`；自动附带 `Authorization: Bearer <token>`；统一解析 `code === 200`、`TableDataInfo` 的 `rows`/`total`、Blob 下载错误体、`401` 跳转登录、`40305` 跳转改密）。
  - `src/directive/permission/hasPermi.ts` 与 `hasRole.ts`：注册 `v-hasPermi` 和 `v-hasRole` 指令。
  - `src/store/modules/user.ts`：对接 `/login`、`/logout`、`/getInfo`，保存 `token`、`user`、`roles`、`permissions`、`profile`、`mustChangePassword`。
  - `src/store/modules/permission.ts`：对接 `/getRouters`，将后端返回的 `sys_menu` 树映射为侧边栏导航项与路由权限。
  - `src/api/login.ts` 与 `src/api/credit/*.ts`：全部请求切换到 `/credit/**` 与若依标准响应结构。
  - `src/views/credit/**`：归类放置学分业务页面（`student/`、`teacher/`、`college/`、`affairs/`、`admin/`），保持原路由路径（`/my-applications`、`/audits/teacher`、`/admin/colleges` 等）不变，确保书签与页面内跳转完全兼容。
- **Vite 代理（`vite.config.ts`）**：
  - `/dev-api` -> `http://localhost:8080`（`rewrite: path => path.replace(/^\/dev-api/, '')`）
  - `/files` -> `http://localhost:8080`（保留本地附件预览代理）

---

## 4. 验证与运行计划

重构完成后必须完成以下验证，确保前后端真实可用：
1. **后端编译与打包**：`cd backend && mvn clean compile` 零错误。
2. **前端类型检查与构建**：`cd frontend && npm run build` 零错误。
3. **本地启动运行**：
   - 启动后端 `ruoyi-admin`（端口 `8080`），确认 Flyway `V8__ruoyi_system_tables.sql` 自动执行成功、Spring Security 正常初始化、无启动异常。
   - 启动前端 Vite 开发服务（端口 `5173`）。
4. **端到端冒烟验证**：
   - 使用已有账号或初始化管理员账号调用 `/login` -> `/getInfo` -> `/getRouters`，验证 JWT 鉴权、动态菜单返回及页面渲染。
   - 抽检核心业务接口（列表分页返回 `TableDataInfo`、单条操作返回 `AjaxResult`、权限拦截生效）。
   - 在浏览器/界面层确认登录页、首页、侧栏菜单和核心管理/审核页面的视觉外观与原版一致。

---

## 5. 留给实现阶段的决策
- `ruoyi-common` / `ruoyi-framework` / `ruoyi-system` 的具体内部工具类拆分细节（遵循官方若依类名与方法签名即可）。
- `V8__ruoyi_system_tables.sql` 中 `sys_menu` 的具体 `menu_id` 编号段规划（建议 2000+ 号段，避免与学校既有若依 `sys_menu` 冲突，方便后期直接导入）。
- 单元测试适配（同步更新包名与 Security 上下文 mock）。
