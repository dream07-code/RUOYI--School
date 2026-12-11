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
