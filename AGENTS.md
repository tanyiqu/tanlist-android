# tanlist-android 开发指引

完整设计以工作区根目录 `AGENTS.md` 为准，本文件只记录本仓库专属命令与约定。

- 常用命令（Windows 使用 `gradlew.bat`，JDK 17+）：
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:assembleDebug`
  - `./gradlew :app:assembleRelease -PAPI_BASE_URL_RELEASE=https://<域名>/api/v1`（release 必须为 https；`API_BASE_URL` 为 http 时仅作用于 debug）
- `local.properties`、keystore、签名口令不提交到仓库。
- 业务日期时间一律按 Asia/Shanghai 处理（见 `domain/TimeUtils.kt`）；提醒只由本地闹钟与通知实现。
- 离线只读缓存，不实现离线写入；写操作失败时展示中文提示。
- 只实现 v1.0 范围；界面文案使用简体中文。
