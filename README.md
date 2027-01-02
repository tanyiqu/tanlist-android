# TanList Android（一曲清单）

「一曲清单」的安卓客户端，Kotlin + Jetpack Compose 实现。与 Web 端共用同一套 `/api/v1` 接口和账号体系，单用户自用、服务端多账号隔离，本地只保留只读缓存。

> 完整的产品与技术设计以工作区根目录的 `AGENTS.md` 为准，本仓库只做安卓端的实现。

## 环境要求

| 项目 | 要求 |
| --- | --- |
| Android Studio | 需安装 SDK Platform 37 与对应 Build-Tools |
| JDK | 17+（可直接用 Android Studio 自带的 JBR） |
| 构建工具 | Gradle 9.5.1（Wrapper 自带）+ AGP 9.3.1 |
| 设备 | minSdk 26（Android 8.0+），target/compileSdk 37 |

主要依赖：Kotlin 2.3.21、Compose BOM 2026.06.00 + Material 3、Navigation Compose 2.10、Hilt 2.61（KSP）、Room 2.8、DataStore Preferences 1.3、WorkManager 2.12、Retrofit 3.0 + OkHttp 5.5 + kotlinx.serialization 1.13。

## 快速开始

```bash
# 1. 在仓库根目录创建 local.properties（不提交），指定本机 SDK 路径
#    sdk.dir=C\:\\Users\\<用户名>\\AppData\\Local\\Android\\Sdk

# 2. 构建调试包（产物在 app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug          # Windows 用 gradlew.bat

# 3. 跑单元测试
./gradlew :app:testDebugUnitTest
```

### API 地址注入

后端地址通过 Gradle 属性注入，见 `app/build.gradle.kts`：

| 场景 | 命令 | 说明 |
| --- | --- | --- |
| 模拟器联调 | 不传参 | 默认 `http://10.0.2.2:8000/api/v1`（模拟器访问宿主机） |
| 真机联调 | `-PAPI_BASE_URL=http://192.168.x.x:8000/api/v1` | debug 允许 `http://` 或 `https://` |
| 正式发布 | `-PAPI_BASE_URL_RELEASE=https://your-domain.example/api/v1` | release 强制 `https://`，否则构建直接失败 |

规则细节：`API_BASE_URL` 同时作用于 debug 和 release；若它配的是 `http://` 地址，release 会忽略并回退到占位域名；release 地址必须单独用 `API_BASE_URL_RELEASE` 指定。

### 发布签名

`app/build.gradle.kts` 未内置签名配置。发布前自行配置 keystore（可放本机 `~/.gradle/gradle.properties`，口令不得提交，仓库已忽略 `*.jks`、`*.keystore`）。当前 release 未开启混淆（`isMinifyEnabled = false`），`proguard-rules.pro` 已预留序列化保留规则。

## 目录结构

```
app/src/main/java/com/tanyiqu/tanlist/
├── TanListApp.kt              # @HiltAndroidApp 入口，创建通知渠道与周期同步
├── MainActivity.kt            # @AndroidEntryPoint，通知权限请求、提醒点击跳转
├── di/AppModule.kt            # Hilt 依赖装配
├── data/
│   ├── api/                   # Retrofit 接口定义、统一错误解析、认证拦截器与 Authenticator
│   ├── local/                 # Room 实体 / DAO / 数据库（任务、清单、标签、视图缓存、KV）
│   ├── model/                 # DTO、请求体、优先级 / 提醒 / 颜色 / 图标常量
│   ├── repository/            # TanListRepository：网络读写 → 缓存落库 → 提醒重排
│   └── session/               # SessionManager（登录态）、TokenStore（Keystore 加密刷新令牌）
├── domain/                    # 上海时区日期工具、分组逻辑、请求体构造、令牌单飞刷新、表单校验
├── reminder/                  # ReminderScheduler（AlarmManager）、AlarmReceiver、BootReceiver、Notifications
├── work/                      # SyncWorker 与 WorkScheduler（15 分钟周期 + 立即同步）
└── ui/
    ├── theme/                 # 浅色主题：蓝色主色、浅灰蓝背景、白色圆角卡片
    ├── components/            # 通用组件：按钮、输入框、任务行、空/错/加载态、胶囊筛选等
    ├── auth/                  # 登录、注册
    ├── home/                  # 四页签容器 + 待办列表（范围筛选、日期分组、分页、完成）
    ├── calendar/              # 月历（周一起始）+ 所选日期任务
    ├── lists/                 # 清单网格、新建/编辑弹窗、清单内任务
    ├── tags/                  # 标签管理
    ├── taskedit/              # 任务新建/编辑、重复规则对话框、日期时间选择
    ├── search/                # 搜索（待办 / 已完成两个页签）
    ├── completed/             # 已完成列表（可取消完成）
    └── profile/               # 我的：显示名称、改密码、通知设置、退出登录
app/src/test/java/com/tanyiqu/tanlist/domain/   # JVM 单元测试
```

页面导航入口在 `ui/AppRoot.kt`：未登录进 `login` / `register`，登录后进入 `home`（底部四页签：待办、日历、清单、我的），其余路由为任务编辑、清单任务、搜索、已完成、标签管理。

## 功能一览（v1.0）

- **账号**：登录、注册（失败直接展示服务端中文提示）、退出登录；修改显示名称、修改密码（成功后清除本地登录态与缓存，回到登录页）。
- **待办**：全部 / 今天 / 明天 / 本周 / 本月 / 未安排六个范围；按 Asia/Shanghai 自然日分组（今天以前 → 今天 → 明天 → 未来 → 未安排），组可折叠；下拉刷新 + 滚动分页。
- **日历**：周一起始的月视图，按 `from/to` 拉取当月任务并标记有任务的日期；点日期看当天任务；右下角 `+` 以所选日期新建全天任务。
- **清单**：两列网格；收集箱带「默认」标记、不可编辑删除；普通清单支持新建、编辑（名称、8 色、16 个 emoji 图标）、删除（其下任务自动迁入收集箱）；点进清单可查看与新建任务。
- **标签**：新建、编辑（名称、8 色）、删除（解除关联不删任务）；单个任务最多绑定 10 个标签。
- **任务编辑**：标题、纯文本备注、所属清单、截止日期、全天开关、时间、提醒偏移、重复规则（不重复 / 按时间 / 完成后 / 固定日）、优先级、标签；未保存返回会弹「放弃修改？」；删除前有不可恢复确认。
- **重复任务**：完成后提示「已完成本次，下次：…」，缓存与本地提醒同步推进；不支持取消完成（服务端 409，客户端提示中文原因）。
- **已完成 / 搜索**：已完成列表可取消完成恢复待办；搜索按标题/备注匹配，待办与已完成两个页签，分页加载。
- **提醒**：到点前由 `AlarmManager` 触发本地通知，点通知打开对应任务编辑页；Android 13+ 首次启动请求通知权限，未授权时「我的」页提供跳系统设置的入口。
- **离线**：只读缓存。断网时顶部显示「当前离线，仅显示上次同步的内容」，写操作失败提示「网络不可用，请检查连接后重试」；不做离线写入与冲突合并。

## 提醒与同步机制

- **服务端不推送**，提醒全靠本地闹钟。用户在系统里「强行停止」应用会取消全部闹钟，需重新打开应用才会重新注册。
- 精确闹钟：Android 12+ 拥有 `SCHEDULE_EXACT_ALARM` 权限时用 `setExactAndAllowWhileIdle`，否则降级 `setAndAllowWhileIdle`（提醒可能略有延迟）。
- 设备重启后由 `BootReceiver` 重新注册周期同步与闹钟。
- 同步策略：登录或操作成功时刷新清单、标签、统计与相关任务缓存；`WorkManager` 每 15 分钟（联网时）触发 `SyncWorker` 刷新元数据并重排提醒；闹钟触发时再次校验任务仍是待处理且截止时间未变。
- 令牌安全：刷新令牌经 Android Keystore 的 AES-256-GCM 加密后存 DataStore；401 时由 OkHttp Authenticator 通过单飞刷新器换新令牌并重试，网络错误不会导致登出。

## 单元测试

`app/src/test/java/com/tanyiqu/tanlist/domain/` 下共 22 项 JVM 测试，覆盖：上海时区与全天/定时/未安排/跨年显示、日期分组顺序、提醒触发时间、重复摘要、请求体构造（全天任务、清空可空字段、完成后 anchor 为空、固定日星期排序、标签去重与上限）、令牌刷新单飞与失效/网络失败处理、表单校验。

```bash
./gradlew :app:testDebugUnitTest
```
