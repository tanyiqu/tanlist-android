# tanlist-android

「一曲清单」（TanList）安卓客户端：Kotlin + Jetpack Compose（Material 3），四个底部页签（待办、日历、清单、我的），与 Web 共用同一套 `/api/v1` 接口与账号数据。完整设计以工作区根目录 `AGENTS.md` 为准。

## 技术栈

- Kotlin 2.3.21、Jetpack Compose（BOM 2026.06.00）、Material 3、Navigation Compose 2.10
- Hilt 2.61（KSP）、Room 2.8、DataStore Preferences 1.3、WorkManager 2.12
- Retrofit 3.0 + OkHttp 5.5 + kotlinx.serialization 1.13
- AGP 9.3.1、Gradle 9.5.1、JDK 17 字节码目标、minSdk 26、compileSdk / targetSdk 37

> 关于 SDK 版本：设计文档写作时 targetSdk 为 35；本机 Android SDK 只安装了 `android-37.0` 平台与对应 build-tools，因此本项目 `compileSdk` 与 `targetSdk` 使用 37（`compileSdk { version = release(37) { minorApiLevel = 0 } }`）。在装有平台 35 的机器上可自行改回，但需同步调整 AGP/Compose 依赖版本。

## 目录结构

```
app/src/main/java/com/tanyiqu/tanlist/
  TanListApp.kt            # @HiltAndroidApp，创建通知渠道与周期同步
  MainActivity.kt          # @AndroidEntryPoint，请求通知权限、处理提醒点击跳转
  data/
    api/                   # Retrofit 接口、统一错误、认证拦截器与 Authenticator
    local/                 # Room 实体、DAO、数据库（只读缓存 + 视图缓存 + KV）
    model/                 # DTO、请求体、优先级/提醒/颜色/图标常量
    session/               # SessionManager（登录态）、TokenStore（Keystore 加密保存刷新令牌）
    repository/            # TanListRepository：网络读写、缓存落库、提醒重排
  domain/                  # 上海时区与日期工具、分组、重复摘要、请求体构造、令牌单飞刷新、表单校验
  reminder/                # ReminderScheduler（AlarmManager）、AlarmReceiver、BootReceiver、Notifications
  work/                    # SyncWorker 与 WorkScheduler（15 分钟周期 + 立即同步）
  ui/
    theme/                 # 浅色主题（蓝色主色、浅灰蓝背景、白色圆角卡片）
    components/            # 通用按钮、输入框、下拉框、任务行、空/错/加载态、离线条、确认弹窗、胶囊筛选
    auth/                  # 登录、注册
    home/                  # 四页签容器 + 待办列表（胶囊筛选、日期分组、分页、完成）
    calendar/              # 月历（周一起始）+ 所选日期任务
    lists/                 # 清单网格、新建/编辑弹窗、清单内任务
    tags/                  # 标签管理
    taskedit/              # 新建/编辑任务、重复规则对话框、日期/时间选择
    search/                # 搜索（待办 / 已完成）
    completed/             # 已完成列表（取消完成恢复待办）
    profile/               # 我的（显示名称、修改密码、通知设置、关于、退出登录）
app/src/test/...           # JVM 单元测试（时区/分组/请求体/令牌刷新/校验）
```

## 配置与构建

1. 安装 Android Studio（含 Android SDK Platform 37、Build-Tools 37）与 JDK 17+（可直接使用 Android Studio 自带的 JBR）。
2. 在仓库根目录创建 `local.properties`（已在 `.gitignore` 中，不得提交）：
   ```properties
   sdk.dir=C\:\\Users\\<用户名>\\AppData\\Local\\Android\\Sdk
   ```
3. 构建调试包：
   ```bash
   ./gradlew :app:assembleDebug        # Windows 下为 gradlew.bat :app:assembleDebug
   ./gradlew :app:testDebugUnitTest
   ```
   产物：`app/build/outputs/apk/debug/app-debug.apk`。
4. API 地址通过 Gradle 属性 `API_BASE_URL` 注入（见 `app/build.gradle.kts`）：

   | 构建类型 | 默认 `API_BASE_URL` | 说明 |
   | --- | --- | --- |
   | debug | `http://10.0.2.2:8000/api/v1` | 模拟器访问宿主机后端；真机可改为局域网 IP |
   | release | `https://your-domain.example/api/v1` | 正式部署域名；release 强制要求 `https://`，否则构建直接失败 |

   ```bash
   ./gradlew :app:assembleDebug -PAPI_BASE_URL=http://192.168.1.10:8000/api/v1
   ./gradlew :app:assembleRelease -PAPI_BASE_URL=https://your-domain.example/api/v1
   ```
5. 发布配置：`app/build.gradle.kts` 未内置签名配置。发布前请在 `app/build.gradle.kts` 或本机 `~/.gradle/gradle.properties` / `local.properties` 中配置正式签名 keystore（keystore 与口令不得提交到仓库，仓库已忽略 `*.jks`、`*.keystore`）。当前 release 未开启代码压缩（`isMinifyEnabled = false`），`proguard-rules.pro` 已预留序列化保留规则。

## 功能说明（v1.0）

- 账号：登录、注册（提交失败直接展示服务端中文提示）、退出登录；修改显示名称、修改密码（成功后清除本地登录态与缓存并回到登录页）。
- 待办：全部 / 今天 / 明天 / 本周 / 本月 / 未安排 六个范围；按 Asia/Shanghai 自然日分组（今天以前 → 今天 → 明天 → 未来日期升序 → 未安排），组可折叠；支持下拉刷新与滚动到底分页加载。
- 日历：以周一为一周起始的月视图，切换月份按 `from/to` 拉取当月任务并标记有任务日期；点击日期查看当天任务；右下角 `+` 以所选日期新建全天任务。
- 清单：两列网格展示，收集箱带“默认”标记且不可编辑/删除；普通清单可新建、编辑（名称、8 色、16 个 emoji 图标）、删除（任务移动到收集箱）；点开清单查看该清单任务并可在其中新建任务。
- 标签管理：新建、编辑（名称、8 色）、删除（解除与任务的关联，不删除任务）；任务编辑页最多绑定 10 个标签。
- 任务编辑：标题、纯文本备注、所属清单、截止日期、全天开关、时间、提醒偏移、重复规则（不重复 / 按时间 / 完成后 / 固定日）、优先级、标签；未保存返回时弹出“放弃修改？”；保存失败保留输入并提示；删除前确认“删除后不会出现在任何列表中，且无法恢复”。
- 重复任务：完成后提示“已完成本次，下次：…”，本地缓存与提醒随之推进；重复任务不支持取消完成（服务端返回 409，客户端展示中文提示）。
- 已完成：查看已完成任务，可取消完成恢复到待办。
- 搜索：按标题/备注搜索，切换“待办 / 已完成”页签，分页加载。
- 提醒：到点前由 `AlarmManager` 触发本地通知；点击通知打开对应任务编辑页。Android 13+ 首次启动会请求通知权限，未授权时“我的”页提供跳转系统设置的入口。
- 离线：只读缓存。网络不可用时显示“当前离线，仅显示上次同步的内容”横幅，写操作失败并提示“网络不可用，请检查连接后重试”；网络恢复后回到前台/手动刷新会重新同步。不做离线写入与冲突合并。

## 提醒与同步机制（已知限制）

- 服务端不推送。App 在前台或后台被系统正常调度时，由本地闹钟提醒；如果用户在系统里“强行停止”应用，Android 会取消其全部闹钟，需要重新打开应用才会重新注册提醒。
- `SCHEDULE_EXACT_ALARM` 在 Android 12+ 可能被系统回收：可精确定时时使用 `setExactAndAllowWhileIdle`，否则降级为 `setAndAllowWhileIdle`（提醒可能略有延迟）。
- 设备重启后由 `BootReceiver` 重新注册周期同步与本地闹钟。
- 同步策略：登录/操作成功时刷新清单、标签、统计与相关任务缓存；`WorkManager` 每 15 分钟（联网时）调用 `SyncWorker` 刷新元数据并拉取全部待办以重排本地提醒；提醒触发时还会再次校验任务仍为待处理且截止时间未变。
- 刷新令牌使用 Android Keystore 的 AES-256-GCM 加密后保存在 DataStore；收到 401 时由 OkHttp Authenticator 通过单飞刷新器换新令牌并重试，网络错误不会导致登出。
- 本地缓存仅用于离线查看与提醒调度，不提供离线写入。

## 单元测试

`app/src/test/java/com/tanyiqu/tanlist/domain/` 下包含 22 项 JVM 单元测试：上海时区与全天/定时/未安排/跨年显示、日期分组顺序、提醒触发时间、重复摘要、请求体构造（全天、清空可空字段、完成后 anchor 为空、固定日星期排序、标签去重与上限 10）、令牌刷新单飞与失效/网络失败处理、表单校验。

```bash
./gradlew :app:testDebugUnitTest
```
