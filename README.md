# 学院若依多模块融合平台（含科创中枢 `ruoyi-kechuang`）

基于开源 **RuoYi-Vue**（Spring Boot 4 + Vue 3 JS 前后端分离）构建的学院级多业务模块仓库。

本仓库严格遵循 **“零改动若依原有核心代码”** 原则：
- 底座完整保留官方 `RuoYi-Vue`（后端 Spring Boot 4.1.2）与 `RuoYi-Vue3`（前端 Vue 3 + Vite + Element Plus 纯 JS 版）；
- 学院各业务子系统以独立模块 `ruoyi-xxx` 方式挂接，互不侵入；
- 首个接入的完整业务模块为 **科创中枢（`ruoyi-kechuang`）**；
- 后续同学可直接按本说明新增自己的 `ruoyi-xxx` 模块，老师最终可按合并清单直接将各模块无痛合入学校正式若依系统。

---

## 一、仓库目录结构

```text
.
├── pom.xml                           # 父 POM（仅在 <modules> 与 <dependencyManagement> 登记业务模块）
├── mvnw / mvnw.cmd / .mvn/           # Maven Wrapper（无需本机预装 mvn）
├── ruoyi-admin/                      # 若依启动入口（仅在 pom.xml 引入各业务模块依赖，不改 Java 代码）
├── ruoyi-common/                     # 若依通用模块（原封不动）
├── ruoyi-framework/                  # 若依核心框架（原封不动）
├── ruoyi-system/                     # 若依系统管理（原封不动）
├── ruoyi-quartz/                     # 若依定时任务（原封不动）
├── ruoyi-generator/                  # 若依代码生成（原封不动）
├── ruoyi-kechuang/                   # 【业务模块】科创中枢后端（包名 com.ruoyi.kechuang）
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/ruoyi/kechuang/  # 控制器(/kechuang/*)、服务、DAO(MyBatis-Plus 隔离)、认证桥接
│       └── resources/
│           ├── application-kechuang.yml  # 模块默认配置（自动加载，不改 ruoyi-admin/application.yml）
│           └── kechuang-mapper/          # MyBatis XML 映射文件
├── ruoyi-credit/                     # 【业务模块】学分申报后端（包名 com.ruoyi.credit）
│   └── src/main/
│       ├── java/com/ruoyi/credit/     # 控制器(/credit/*)、服务、DAO(MyBatis-Plus 隔离 com.ruoyi.credit.dao)
│       └── resources/
│           ├── application-credit.yml # 模块默认配置（@PropertySource 加载）
│           └── META-INF/spring.factories # 自动配置排除（Spring AI 无密钥时不启动失败）
├── ruoyi-ui/                         # 若依 Vue 3 (JS) 前端
│   ├── package.json
│   └── src/
│       ├── api/kechuang/             # 科创中枢前端接口（统一请求 /kechuang/*）
│       ├── components/kechuang/      # 科创中枢业务组件
│       ├── router/modules/kechuang.js# 科创中枢详情/子页面路由
│       ├── store/modules/            # kechuangAuth.js / kechuangDirections.js
│       ├── utils/kechuang/           # 科创中枢工具函数与静态数据
│       ├── views/kechuang/           # 科创中枢全部页面（纯 JS，已从 TS 完整转换）
│       └── views/credit/             # 学分申报 iframe 容器（WfitCreditFrame.vue，阶段一）
└── sql/
    ├── ry_20261117.sql               # 若依基础表结构与初始化数据
    ├── quartz.sql                    # 若依定时任务表
    ├── kechuang/
    │   ├── 01_schema.sql             # 科创中枢完整表结构（原表结构零改动）
    │   ├── 02_ruoyi_menu.sql         # 科创中枢菜单脚本（menu_id 3000~3099）
    │   └── 03_ruoyi_roles.sql        # 科创角色与菜单授权（kechuang_student/leader）
    └── credit/
        ├── 01_schema.sql             # 学分申报业务表（汇总自子项目 Flyway V1~V7）
        └── 02_ruoyi_menu.sql         # 学分申报菜单（menu_id 3100~3199）
```

---

## 二、快速启动

### 1. 环境要求
- **JDK**：21+（若依底座兼容 JDK 17+，`ruoyi-kechuang` 使用 JDK 21 语法）
- **Node.js**：18+ / 20+ / 24+
- **MySQL**：8.0+
- **Redis**：6.0+（若依登录会话与缓存依赖）

### 2. 初始化数据库
创建数据库（如 `ry-vue`，字符集 `utf8mb4`），**按顺序**执行下列 SQL（缺一步就会出现「账号能登录但侧边栏空白」）：

```bash
mysql -uroot -p ry-vue < sql/ry_20261117.sql          # 1. 若依基础表
mysql -uroot -p ry-vue < sql/quartz.sql               # 2. 若依定时任务表
mysql -uroot -p ry-vue < sql/kechuang/01_schema.sql   # 3. 科创业务表（原表结构未作任何修改）
mysql -uroot -p ry-vue < sql/kechuang/02_ruoyi_menu.sql # 4. 科创侧边栏菜单
mysql -uroot -p ry-vue < sql/kechuang/03_ruoyi_roles.sql # 5. 科创角色与菜单授权（**不可省略**）
mysql -uroot -p ry-vue < sql/credit/01_schema.sql     # 6. 学分申报业务表
mysql -uroot -p ry-vue < sql/credit/02_ruoyi_menu.sql # 7. 学分申报角色、菜单与超管业务身份
```

> **第 5 步最容易被漏掉**：它创建 `kechuang_student(100)` / `kechuang_leader(101)` 两个角色，
> 并把科创菜单按角色授权（`sys_role_menu`）。不执行时：成员能创建、能登录，但 `getRouters`
> 返回空数组 → **侧边栏一个菜单都没有**。
> 所有脚本都是幂等的，漏了随时可以补跑；补跑后**用户需重新登录**（权限缓存在登录态里）。

修改 `ruoyi-admin/src/main/resources/application-druid.yml` 中的数据库连接信息以及 `application.yml` 中的 Redis 连接信息。

### 3. 启动后端
```bash
# 编译全部模块（含 ruoyi-kechuang）
./mvnw compile -DskipTests

# 启动主服务（默认端口 8080）
./mvnw -pl ruoyi-admin spring-boot:run
```

### 4. 启动前端
```bash
cd ruoyi-ui
npm install
npm run dev
```
默认使用若依管理员账号 `admin` / `admin123` 登录，侧边栏即可看到 **科创中枢** 菜单。

---

## 三、`ruoyi-kechuang` 模块接入说明

1. **统一接口前缀**：所有科创接口已统一迁移至 `/kechuang/*`（如 `/kechuang/me`、`/kechuang/members`、`/kechuang/daily-reports`、`/kechuang/assessments` 等）。
2. **认证切入若依（零改表结构）**：
   - 登录、JWT 签发与校验、退出、修改密码全部由若依框架处理；
   - `KechuangIdentityResolver` 按若依当前登录名（`sys_user.user_name`）自动匹配 `app_user.account` 解析科创业务身份（`COLLEGE_ADMIN` / `DIRECTION_LEADER` / `STUDENT`、`member_id` 及方向权限）；
   - 若依超级管理员（`admin`）首次访问 `/kechuang/*` 时自动在 `app_user` 懒建档为 `COLLEGE_ADMIN`；
   - 在科创模块内新增成员或重置密码时，自动同步维护若依 `sys_user` 账号，确保成员可直接通过若依登录页登录。
3. **ORM 与异常完全隔离**：
   - 若依底座使用原生 MyBatis（`@MapperScan("com.ruoyi.**.mapper")`）；
   - `ruoyi-kechuang` 的 MyBatis-Plus Mapper 放在 `com.ruoyi.kechuang.dao`，通过模块内独立的 `KechuangMybatisPlusConfiguration`（`kechuangSqlSessionFactory`）挂载，与若依 `MyBatisConfig` 零冲突；
   - `KechuangExceptionHandler` 限定仅拦截 `com.ruoyi.kechuang.controller`，不影响若依原有的 `GlobalExceptionHandler`。
4. **业务规则调整**：
   - 已移除“不写日报自动移出成员”的定时任务与相关策略代码；
   - 保留原有全部数据库表结构与字段约束不动；
   - 前端已完整由 TypeScript 转为纯 JavaScript，兼容 `RuoYi-Vue3` JS 版构建。

---

## 四、其他同学如何新增自己的 `ruoyi-xxx` 模块

> **核心红线：严禁修改 `ruoyi-common`、`ruoyi-framework`、`ruoyi-system`、`ruoyi-quartz`、`ruoyi-generator` 及 `ruoyi-admin` 中的任何若依原有 Java 源码！**

假设你要接入的新项目代号为 `xxx`（例如 `ruoyi-lab`、`ruoyi-contest`），请严格按以下 4 步操作：

### 第 1 步：新建后端 Maven 模块 `ruoyi-xxx`
1. 在仓库根目录创建 `ruoyi-xxx/` 目录，新增 `ruoyi-xxx/pom.xml`（继承父 POM `com.ruoyi:ruoyi:3.9.3`，依赖 `ruoyi-common` 等所需模块）。
2. 在根目录 `pom.xml` 中只增加两处登记：
   - `<dependencyManagement>` 中登记 `com.ruoyi:ruoyi-xxx`；
   - `<modules>` 中追加 `<module>ruoyi-xxx</module>`。
3. 在 `ruoyi-admin/pom.xml` 的 `<dependencies>` 中追加 `com.ruoyi:ruoyi-xxx`。
4. **包名与路径规范**：
   - Java 包名统一为 `com.ruoyi.xxx`（位于 `com.ruoyi` 下，会被 `RuoYiApplication` 自动扫描，无需改动启动类）；
   - 接口路径统一使用 `/xxx/*` 前缀，避免与其他模块冲突；
   - 如使用原生 MyBatis，Mapper 放 `com.ruoyi.xxx.mapper`，XML 放 `src/main/resources/mapper/xxx/`，可自动被若依扫描；
   - 如使用 MyBatis-Plus，请参考 `ruoyi-kechuang`：Mapper 放 `com.ruoyi.xxx.dao` 并自行声明独立 `SqlSessionFactory`，**不要**放在 `mapper` 包下以免与若依原生 MyBatis 冲突；
   - 如需模块自定义配置，请在模块内放置 `application-xxx.yml` 并通过 `@PropertySource` 加载，不要直接修改 `ruoyi-admin/application.yml`；
   - 如需自定义全局异常处理，必须加 `@RestControllerAdvice(basePackages = "com.ruoyi.xxx.controller")`。
5. **认证与权限**：直接通过若依 `SecurityUtils.getLoginUser()` / `SecurityUtils.getUserId()` / `SecurityUtils.getUsername()` 获取当前登录用户，可使用 `@PreAuthorize("@ss.hasPermi('xxx:...')")` 接入若依按钮权限。

### 第 2 步：新增前端代码（纯 Vue 3 JS）
按模块名隔离存放，**不修改若依原有页面与公共组件**：
- 页面：`ruoyi-ui/src/views/xxx/`
- 接口：`ruoyi-ui/src/api/xxx/`（直接复用 `@/utils/request` 或封装独立客户端读取 `getToken()`）
- 业务组件：`ruoyi-ui/src/components/xxx/`
- 状态管理（可选）：`ruoyi-ui/src/store/modules/xxx.js`
- 隐藏详情/子路由（如有动态参数路由）：新建 `ruoyi-ui/src/router/modules/xxx.js`，在 `ruoyi-ui/src/router/index.js` 中导入并展开 `...xxxRoutes`（普通侧边栏菜单直接走 `sys_menu` SQL，无需改路由文件）。
- 如引入了若依未内置的第三方 npm 包，在 `ruoyi-ui/package.json` 中注明并在本 README 备注。

### 第 3 步：提供独立 SQL 脚本
在 `sql/xxx/` 下放置：
- `sql/xxx/01_schema.sql`：本模块建表与初始数据（表名建议带 `xxx_` 前缀或确保不与 `sys_*` / 已有模块重名）；
- `sql/xxx/02_ruoyi_menu.sql`：若依 `sys_menu` 菜单初始化 SQL。

**菜单 ID 分配约定（防止多模块合并主键冲突）：**

| 模块名 | `sys_menu.menu_id` 分配区间 | 接口前缀 |
| :--- | :--- | :--- |
| 若依系统内置 | `1` ~ `2999` | `/system/*`, `/monitor/*`, `/tool/*` |
| `ruoyi-kechuang` | `3000` ~ `3099` | `/kechuang/*` |
| 下一模块（预留） | `3100` ~ `3199` | `/xxx/*` |
| 以此类推 | 每模块预留 100 个 ID | `/yyy/*` |

### 附：科创账号怎么建（重要）

科创中枢的账号由**两张表**组成，缺一不可：

| 表 | 作用 | 谁写 |
| --- | --- | --- |
| `sys_user` + `sys_user_role` | 若依的登录账号与角色（决定能否登录、侧边栏有没有菜单） | 若依「用户管理」，或 Members 建档时自动创建 |
| `member` + `app_user` | 科创成员档案与业务身份（决定 `/kechuang/**` 接口能不能用） | **只能由「成员管理」创建**（添加学生 / 批量导入 / 任命负责人） |

因此：

- ✅ **正确方式**：`科创中枢 → 成员管理 → 添加学生`（或批量导入）。系统会自动建 `sys_user`、绑 `kechuang_student` 角色、建 `member` + `app_user`。
- ❌ **不要**在若依「用户管理」里直接建科创账号。那样能登录、侧边栏也有菜单（因为角色绑上了），
  但**没有成员档案**，每个 `/kechuang/**` 都会返回
  `403 {"code":"IDENTITY_NOT_PROVISIONED","message":"科创成员档案未建立: ..."}`，
  前端表现为首页空白、各页面「暂无数据」、反复弹提示。
- 🔧 **已经建错了**：不必删号。在「成员管理 → 添加学生」用**同一个学号**建档即可——
  系统会复用已有登录账号（密码不变），并补上成员档案与角色；建完刷新页面就能用。

> 若成员档案是批量导入/手写 SQL 建的、而登录账号后建，系统会按「学号 = 登录名」自动接上业务身份，
> 无需额外操作。

### 附：常见问题

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| 新建的成员/负责人**能登录，但侧边栏空白**、`getRouters` 返回 `[]` | 未执行 `sql/kechuang/03_ruoyi_roles.sql`（缺角色与菜单授权） | 补跑该脚本，然后**重新登录**；后端日志会打印 `若依角色 [100] 不存在...` 明确提示 |
| 学分申报菜单不显示 | 未执行 `sql/credit/02_ruoyi_menu.sql` | 补跑后重新登录 |
| 打开学分申报提示 `40301 尚未开通学分申报身份` | 同上脚本第 4 段（超管业务身份）未执行 | 补跑该脚本，无需重登 |
| 成员创建后立刻用学号登录失败 | 初始密码由 `app.auth.initial-password` 决定（默认 `Kechuang@123`），未配置时创建会直接 503 | 配置该值或联系管理员重置密码 |
| 每个科创页面都提示「没有权限执行该操作」，接口返回 403 `FORBIDDEN` / `IDENTITY_NOT_PROVISIONED` | 账号是在若依「用户管理」里建的：只有 `sys_user` + 角色，没有科创成员档案（`app_user` / `member`） | 在「科创中枢 → 成员管理 → 添加学生」用**同一学号**建档（会复用原账号、密码不变），刷新即可 |
| 改角色后菜单没变化 | 若依把权限缓存在登录态 | 退出重新登录 |

### 第 4 步：提交前自检
```bash
# 1. 后端整库编译通过
./mvnw compile -DskipTests

# 2. 前端生产构建通过
cd ruoyi-ui && npm run build:prod

# 3. 确认未改动若依原有核心源码
git status
```

---

## 五、老师如何将各模块合并进学校正式若依系统

由于学校正式系统未改动若依源码，且本仓库所有业务模块均与若依核心完全解耦，合并单个或多个 `ruoyi-xxx` 模块只需以下 **4 步**（以 `ruoyi-kechuang` 为例，其他模块同理）：

### 1. 合并后端模块
1. 将本仓库中的 `ruoyi-kechuang/` 整个目录复制到学校正式系统的项目根目录；
2. 在学校系统的根 `pom.xml` 中：
   - `<dependencyManagement>` 添加 `com.ruoyi:ruoyi-kechuang`（版本号与学校系统 `${ruoyi.version}` 一致，或同步修改 `ruoyi-kechuang/pom.xml` 中的 `<parent><version>`）；
   - `<modules>` 添加 `<module>ruoyi-kechuang</module>`；
3. 在学校系统的 `ruoyi-admin/pom.xml` 的 `<dependencies>` 中添加：
   ```xml
   <dependency>
       <groupId>com.ruoyi</groupId>
       <artifactId>ruoyi-kechuang</artifactId>
   </dependency>
   ```
4. （可选）如需自定义科创模块的 AI 接口密钥、OJ 判题地址或图片存储目录，直接通过环境变量或学校系统 `application.yml` 覆盖 `app.*` 配置项即可。

### 2. 合并前端代码
1. 将本仓库 `ruoyi-ui/src/` 下的以下模块目录/文件直接复制到学校系统前端对应位置：
   - `src/views/kechuang/`
   - `src/api/kechuang/`
   - `src/components/kechuang/`
   - `src/utils/kechuang/`
   - `src/store/modules/kechuangAuth.js`、`src/store/modules/kechuangDirections.js`
   - `src/router/modules/kechuang.js`
2. 在学校系统前端 `src/router/index.js` 中增加 2 行（引入并展开详情页路由）：
   ```js
   import { kechuangRoutes } from '@/router/modules/kechuang'
   // 在 constantRoutes 数组末尾追加：
   ...kechuangRoutes
   ```
3. 在学校系统前端 `package.json` 中补充 `ruoyi-kechuang` 新增的依赖（`codemirror`、`@codemirror/*`、`@lezer/highlight`、`xlsx`），执行 `npm install`。

### 3. 执行数据库脚本
在学校正式库中依次执行：
1. `sql/kechuang/01_schema.sql`（若学校库中已存在科创历史表数据，则跳过此步，直接复用现有表）；
2. `sql/kechuang/02_ruoyi_menu.sql`（若菜单 ID `3000~3099` 与学校现有自定义菜单冲突，批量平移 ID 后执行即可）。

### 4. 编译与上线验证
```bash
# 后端打包
./mvnw clean package -DskipTests

# 前端构建
cd ruoyi-ui && npm run build:prod
```
启动后使用学校若依账号登录，在左侧菜单点击 **科创中枢** 验证页面加载与 `/kechuang/me` 接口响应正常即可。

---

## 六、ruoyi-credit（学分申报）模块接入说明

> 上游仓库：https://github.com/Epiphany0130/WFIT-credit
> 状态：**已按第四节《其他同学如何新增自己的 ruoyi-xxx 模块》标准接入**，与 `ruoyi-kechuang` 同级。

### 6.1 落位

| 项 | 位置 / 值 |
| --- | --- |
| 后端模块 | `ruoyi-credit/`（`com.ruoyi:ruoyi-credit:3.9.3`，继承父 POM；已在根 `pom.xml` 的 `<modules>`、`<dependencyManagement>` 与 `ruoyi-admin/pom.xml` 登记） |
| 包名 / 接口前缀 | `com.ruoyi.credit` / `/credit/*` |
| ORM 隔离 | Mapper 全部在 `com.ruoyi.credit.dao`（MyBatis-Plus），由 `CreditMybatisPlusConfiguration` 的 `creditSqlSessionFactory` 独占扫描；未占用若依 `@MapperScan("com.ruoyi.**.mapper")` |
| 模块配置 | `application-credit.yml` + `CreditPropertySourceConfiguration`（自定义 YAML 工厂），不改 `ruoyi-admin/application.yml` |
| 异常处理 | `CreditExceptionHandler` 限定 `basePackages = "com.ruoyi.credit.controller"`，不影响若依 `GlobalExceptionHandler` |
| 前端页面 | `ruoyi-ui/src/views/credit/`（12 个页面，Element Plus + JS） |
| 前端接口 | `ruoyi-ui/src/api/credit/`（10 个模块） |
| 前端组件 / 工具 / 状态 | `components/credit/`、`utils/credit/`、`store/modules/creditAuth.js` |
| 详情页路由 | `ruoyi-ui/src/router/modules/credit.js`（申报新建/编辑，侧栏入口仍走 `sys_menu`） |
| SQL | `sql/credit/01_schema.sql`（业务表）、`sql/credit/02_ruoyi_menu.sql`（角色 + 菜单，**menu_id 3100~3199**） |

### 6.2 为适配本仓库所做的改造（业务代码侧，未改若依核心）

上游虽然对齐了若依 3.9.3 / Spring Boot 4.1.2 / Element Plus，但仍依赖它对若依框架的**私有改动**。
本仓库红线是「零改动若依核心」，因此以下能力都在模块内重新实现：

| 上游依赖 | 本仓库处理 |
| --- | --- |
| `ISysUserService.syncUserWithRole(...)`（上游改过 ruoyi-system） | 新增 `CreditSysUserSync`：用若依现有 `insertUser/updateUserProfile` + `SysUserRoleMapper` 实现同语义，按 `role_key` 绑定 |
| `UserProfileExtProvider` / `PasswordChangePolicy` SPI（上游改过 ruoyi-common） | 改为 `GET /credit/me`（角色/档案/强制改密标记）与 `POST /credit/me/password-changed` |
| `SecurityUtils.getUserIdOrNull()` | 模块内 `com.ruoyi.credit.security.SecurityUtils` 自行实现 |
| `BizException extends ServiceException`（上游把若依异常类改成非 final） | 改为继承 `RuntimeException` + 模块内 `CreditExceptionHandler` 转若依风格响应 |
| `TableDataInfo.of(...)`（上游加过静态工厂） | 新增 `common/util/PageTables.of(...)` 桥接 |
| `FileUploadUtils.assertAllowedExtension/assertSafeContent`（上游扩展过） | `storage/AttachmentRules` 内实现同规则（白名单 + 伪装内容拦截） |
| MyBatis-Plus Mapper 放在 `mapper` 包 | 全部迁到 `com.ruoyi.credit.dao`（35 处引用同步替换） |
| 依赖版本靠上游根 POM 管理 | 6 个第三方依赖（easyexcel 4.0.3 / cos 5.6.279 / tencentcloud-sdk 3.2.27 / pdfbox 3.0.8 / spring-ai 2.0.2 / spring-boot-starter-test）在模块 pom 内显式声明 |
| Spring AI OpenAI 自动配置在上游 `application.yml` 排除 | 用 `CreditEnvironmentPostProcessor`（`META-INF/spring.factories`）在**自动配置决策前**排除，保持主配置零改动 |
| 自建超管（`app.init-admin`） | 增加 `enabled` 开关并默认 **false**：统一平台由若依 `admin` 承担，避免覆盖其密码 |
| 控制器/服务 Bean 与 kechuang 重名（`AuditController` / `AuditServiceImpl`） | 显式指定 Bean 名（`creditAuditController` / `creditAuditServiceImpl` 等） |

### 6.3 启动与初始化

```bash
# 1) 基础库 + 科创 + 学分脚本（ry-vue）
mysql -uroot -p ry-vue < sql/ry_20261117.sql
mysql -uroot -p ry-vue < sql/quartz.sql
mysql -uroot -p ry-vue < sql/kechuang/01_schema.sql
mysql -uroot -p ry-vue < sql/kechuang/02_ruoyi_menu.sql
mysql -uroot -p ry-vue < sql/kechuang/03_ruoyi_roles.sql
mysql -uroot -p ry-vue < sql/credit/01_schema.sql
mysql -uroot -p ry-vue < sql/credit/02_ruoyi_menu.sql

# 2) 打包（7 个模块，含 ruoyi-credit）
./mvnw -DskipTests package

# 3) 启动（默认 8080）
java -jar ruoyi-admin/target/ruoyi-admin.jar

# 4) 前端
cd ruoyi-ui && npm install && npm run dev
```

学分模块的业务身份（自有 `user` 表，与若依 `sys_user` 为 1:1，`id = user_id`）**全部由脚本自动建立**，无需手工 SQL：

- 若依超管 `admin` → `SYSTEM_ADMIN`：由 `sql/credit/02_ruoyi_menu.sql` 第 4 段按 `role_key='admin'` 自动写入（幂等）
- 学生 / 班主任 / 学院管理员 / 学工处管理员：由模块内的账号同步在创建账号时自动写入 `user` + `sys_user` + `sys_user_role`

> 若遗漏 `sql/credit/02_ruoyi_menu.sql`，`admin` 打开「学分申报」会得到
> `40301 当前账号尚未开通学分申报身份`；补跑该脚本即可，无需重登。

### 6.4 已知限制

1. **强制改密**：若依改密后需要前端调用 `POST /credit/me/password-changed` 清除标记（上游用 SPI 自动完成）；当前页面登录流程未内置该调用，标记可能残留，属功能待完善项。
2. **AI 审核**：默认 `app.ai.provider=local`（规则校验）；要接腾讯云 OCR/大模型需配置凭据并调整 `application-credit.yml`。
3. **菜单授权**：`02_ruoyi_menu.sql` 按上游 V8 的授权关系映射；若上游后续调整角色可见范围，需同步维护该脚本。
