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
├── ruoyi-ui/                         # 若依 Vue 3 (JS) 前端
│   ├── package.json
│   └── src/
│       ├── api/kechuang/             # 科创中枢前端接口（统一请求 /kechuang/*）
│       ├── components/kechuang/      # 科创中枢业务组件
│       ├── router/modules/kechuang.js# 科创中枢详情/子页面路由
│       ├── store/modules/            # kechuangAuth.js / kechuangDirections.js
│       ├── utils/kechuang/           # 科创中枢工具函数与静态数据
│       └── views/kechuang/           # 科创中枢全部页面（纯 JS，已从 TS 完整转换）
└── sql/
    ├── ry_20261117.sql               # 若依基础表结构与初始化数据
    ├── quartz.sql                    # 若依定时任务表
    └── kechuang/
        ├── 01_schema.sql             # 科创中枢完整表结构（原表结构零改动）
        └── 02_ruoyi_menu.sql         # 科创中枢若依菜单脚本（menu_id 3000~3099）
```

---

## 二、快速启动

### 1. 环境要求
- **JDK**：21+（若依底座兼容 JDK 17+，`ruoyi-kechuang` 使用 JDK 21 语法）
- **Node.js**：18+ / 20+ / 24+
- **MySQL**：8.0+
- **Redis**：6.0+（若依登录会话与缓存依赖）

### 2. 初始化数据库
创建数据库（如 `ry-vue`，字符集 `utf8mb4`），按顺序执行 SQL：
1. `sql/ry_20261117.sql`（若依基础表）
2. `sql/quartz.sql`（若依定时任务表）
3. `sql/kechuang/01_schema.sql`（科创中枢业务表，原表结构未作任何修改）
4. `sql/kechuang/02_ruoyi_menu.sql`（科创中枢侧边栏菜单）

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

## 六、WFIT-credit（学分申报）接入现状 —— **阶段一，尚未达到模块标准**

> 仓库：https://github.com/Epiphany0130/WFIT-credit
> 本节如实记录与《四、其他同学如何新增自己的 ruoyi-xxx 模块》标准的差异，供老师合并前评估。

### 6.1 当前形态

| 项 | 现状 |
| --- | --- |
| 代码位置 | `wfit-credit/`（整仓并入，保留其 `backend/`、`frontend/`、`docs/` 结构） |
| 后端 | 独立 Spring Boot 进程，端口 **8081**，父 POM 为 **`com.ruoyi:ruoyi:3.8.9`** / Spring Boot 3.5.3 |
| 前端 | 独立 Vite 工程，端口 **5174**，**Ant Design Vue 4 + TypeScript** |
| 数据库 | 独立库 `wfit_stusys`，由它自带的 Flyway（V1~V8）管理 |
| 统一平台入口 | 菜单 `3100`（目录）+ `3101`（子菜单），`component = credit/WfitCreditFrame`，iframe 内嵌 5174 |
| 建表/菜单脚本 | `sql/credit/01_schema.sql`、`sql/credit/02_ruoyi_menu.sql`（ID 取 **3100~3199** 段） |

### 6.2 与标准不一致之处（未完成项）

| README 要求 | 现状 | 计划 |
| --- | --- | --- |
| 第 1 步：新建 Maven 模块 `ruoyi-xxx`，继承父 POM `3.9.3`，登记根 `pom.xml` + `ruoyi-admin` 依赖 | 未做，仍是独立工程（父 POM 3.8.9） | 阶段二 |
| 第 1 步：MyBatis-Plus Mapper 放 `com.ruoyi.xxx.dao` + 独立 `SqlSessionFactory` | credit 有 11 个 `BaseMapper`，当前走它自己的 3.8.9 配置 | 阶段二（需解决与若依 `@MapperScan("com.ruoyi.**.mapper")` 的冲突） |
| 第 1 步：模块配置放 `application-xxx.yml` + `@PropertySource` | credit 用自己的 `application.yml` / `-prod.yml` | 阶段二 |
| 第 2 步：前端**纯 Vue 3 JS**，页面放 `ruoyi-ui/src/views/xxx/` | 独立 AntD + TS 工程（23 个 `.ts`、17 个页面用 AntD） | 阶段二（需重写 22 个页面） |
| 第 2 步：接口前缀 `/xxx/*` | ✅ 本来就是 `/credit/*` | 已符合 |
| 第 3 步：菜单 ID 取 3100~3199 | ✅ 已从误用的 3030/3031 迁移到 3100/3101 | 已修正 |

### 6.3 阶段二（合并为 `ruoyi-credit` 模块）的已知阻塞

1. **框架版本**：3.8.9 → 3.9.3、Spring Boot 3.5.3 → 4.1.2；credit 依赖若依 3.8.9 才有的
   `UserProfileExtProvider`、`PasswordChangePolicy`、`SecurityUtils.getUserIdOrNull()`，本仓库 3.9.3 **不存在**这三个 API。
2. **Spring Security 冲突**：credit 自带 `SecurityConfig`（在其 `ruoyi-framework` 内），与统一平台的若依 3.9.3 安全链只能保留一套。
3. **依赖兼容**：easyexcel、腾讯云 COS/OCR SDK、pdfbox、Spring AI 在 Spring Boot 4.1.2 下未验证。
4. **账号体系**：credit 登录校验走它自己库里的 `sys_user`（V8 建表），与统一平台 `sys_user` 是两套；合并需做账号映射/迁移。
5. **前端重写**：22 个页面从 AntD + TS 改写为 Element Plus + JS，并接入若依动态路由。

### 6.4 阶段一如何使用

```bash
# 1) 建库（独立库，Flyway 会自动执行 V1~V8）
mysql -uroot -p -e "CREATE DATABASE IF NOT EXISTS wfit_stusys DEFAULT CHARSET utf8mb4"

# 2) 启动 credit 后端（8081）
cd wfit-credit/backend && ./mvnw -DskipTests package
SPRING_PROFILES_ACTIVE=prod DB_USERNAME=root DB_PASSWORD=*** \
  INIT_ADMIN_PASSWORD=*** java -jar ruoyi-admin/target/ruoyi-admin-3.8.9.jar --server.port=8081

# 3) 启动 credit 前端（5174，代理指向 8081）
cd wfit-credit/frontend && npm install && npx vite --port 5174

# 4) 统一平台侧菜单（在 ry-vue 库执行，ID 取 3100~3199）
mysql -uroot -p ry-vue < sql/credit/02_ruoyi_menu.sql
```

默认账号：`admin` / 由 `INIT_ADMIN_PASSWORD` 决定（首次登录强制改密）。两套系统目前是**各自登录**，
统一平台菜单点击后是在内容区 iframe 内嵌，仍需要在子项目里登录一次。
