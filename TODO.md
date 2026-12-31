# TODO

## 功能取舍与降级

- [x] **基于定位的自动磁偏角**：接入离线 WMM2025 纯 Kotlin 移植（有效 2025.0–2030.0），由本机定位自动计算磁偏角并叠加到显示航向；已移除手动磁偏角与真北开关设置。`Wmm2025Test` 7 项通过（Seattle 官方示例点误差 < 0.001°）。
- [x] **旋转矢量融合航向**：优先读取系统 `TYPE_ROTATION_VECTOR` 四元数解算磁航向（平放取顶部投影、竖持自动切背面投影，兼容 3 元素向量并归一化），设备不支持或读数无效时回退加速度计 + 磁力计叉积法；`RotationVectorMathTest` 8 项与 ViewModel 相关单测已通过。
- [ ] **厂商传感器校准 API**：不调用任何厂商校准接口，仍仅根据系统 `onAccuracyChanged` 展示精度并在低 / 不可靠时提示 8 字校准（无公开 Android API，暂不做）。
- [x] **磁干扰检测与主界面告警**：新增 `MagneticFieldMath`（磁场强度 µT、20–80 µT 正常范围、格式化）与带迟滞的 `MagneticDisturbanceDetector`（连续 8 次异常才判定、连续 4 次正常才解除）；ViewModel 输出 `fieldStrengthMicroTesla` / `magneticDisturbed`。0.0.3 起主界面新增「检测到磁场干扰」告警卡与「去校准」入口（优先级次于数据异常、高于低精度校准），校准弹窗显示远离磁铁 / 磁吸配件提示，顶部状态胶囊同步显示「磁场受干扰」；磁场强度等进阶信息仍保留在只读的「传感器诊断」弹层。提示优先级与迟滞单测通过。
- [x] **顶部传感器状态与精度变化提示**：新增 `CompassSensorStatus.kt` 纯逻辑：`SensorStatusResolver` 解析顶部状态胶囊（正常 / 正在读取 / 精度偏低 / 磁场受干扰 / 数据异常 / 未收到数据 / 传感器不可用），`AccuracyNoticeTracker` 在精度跨入或离开「低 / 不可靠」边界时各提示一次，约 3.2 秒自动收起，同级精度变化不重复弹出；新增 `CompassSensorStatusTest` 12 项与 `CompassHintResolverTest` 8 项。
- [x] **方向锁定与目标方位（0.0.4）**：新增 `AzimuthLockMath.kt`（锁定归一化、最短偏离角、±2° 进入 / ±4° 退出回差、偏离文本），主界面点击表盘锁定当前航向并显示目标方位与偏离卡片，支持再次点击表盘或按钮解锁；`AzimuthLockMathTest` 5 项与 ViewModel 单测通过。
- [x] **竖持瞄准模式（0.0.4）**：新增 `AimModeMath.kt`（前后倾角 ≥ 60° 进入、< 50° 退出，10° 回差，缺失 / 非法读数退出），表盘叠加准星与「竖持瞄准 · 顶部指向即为朝向」徽标并更新读屏描述；无相机实景。`AimModeMathTest` 5 项与 ViewModel 单测通过。
- [x] **离线 EGM96 正高换算（0.0.4）**：内置 15 角分 EGM96 网格资源（NGA 公共领域，经 PROJ-data 分发，来源与校验值见 `docs/EGM96.md`），新增 `Egm96Geoid` / `AltitudeConverter` 与 `Egm96GeoidProvider`，把 GPS 椭球高换算为正高显示；加载失败或坐标异常时降级显示「椭球高」并提示未应用修正。`Egm96GeoidTest` 7 项、`LocationHintResolverTest` 5 项与 ViewModel 单测通过。
- [x] **8 字校准分步引导升级（0.0.4）**：`CalibrationTracker` 输出「准备（远离磁干扰）→ 画 8 字 → 验证精度」三步状态、当前精度与历史；弹窗显示步骤状态、精度记录与「校准完成」恢复反馈，磁干扰优先停留在准备步骤；`CalibrationGuideTest` 6 项通过。
- [x] **触感、无障碍与多尺寸打磨（0.0.4）**：新增可持久化的「触感反馈」开关，统一控制按钮 / 标签 / 方向锁定与水平仪对准触感（`AlignmentHapticTracker` 上升沿触发，`HapticCuesTest` 3 项）；标题两行省略、最小点击尺寸、校准弹窗与双栏水平仪滚动、live region 与步骤状态描述、定位信息合并语义。
- [x] **纯逻辑抽取与单测补齐（0.0.4）**：新增 `LocationHintResolver`（权限 / 缺海拔 / 椭球高 / 定位中 / 失败映射）与 `mergeAccuracyHistory`，补齐 `LocationHintResolverTest` 5 项、`CalibrationGuideTest` 历史合并、`CompassViewModelTest` 新增 8 项与 `CompassSettingsTest` 新增 1 项；单测总数 166 → 206。
- [x] **EGM96 异步就绪重算与权限降级监听（0.0.5）**：`GeoidUndulationSource` 增加默认空的就绪监听，`Egm96GeoidProvider` 解码成功后通知监听并处理注册竞态；ViewModel 缓存最近一次原始定位并在网格就绪后自动重算正高与磁偏角，权限撤销 / 缺失时清理缓存并忽略通知；精确→大致权限降级时重启定位监听以重新选择 provider。`CompassViewModelTest` 新增 5 项，单测总数 206 → 211。
- [x] **设置开关整行无障碍语义（0.0.5）**：`SettingsRow` 支持 `toggleState` / `onToggleChange`，触感反馈行使用 `toggleable` 与 `Role.Switch` 整行可点切换并带点击触感，开关仅展示避免重复读屏节点。
- [x] **工程基线刷新（0.0.5）**：重跑 `:app:koverXmlReportDebug` 并更新 `docs/ENGINEERING.md` 的 211 项单测 / APK / Kover 覆盖率基线。
- [x] **水平仪**：新增 `TiltMath` / `TiltReading`（前后顶部抬起为正、左右右侧偏低为正，两轴 ±1° 内判定水平）；本轮改版为独立「水平仪」页：顶部 `水平 xx°`、中央同心圆环表盘与橙色发光气泡环、下方 `垂直 xx°`，通过底部胶囊 Tab 与指南针切换。`TiltMathTest` 已更新为无符号角度格式化并通过。
- [x] **经纬度与海拔**：接入系统 `LocationManager`（优先 GPS，缺失或无精确权限时回退已授权 provider），主界面三行显示北纬 / 南纬、东经 / 西经（DMS）与海拔（米，1 位小数）；无权限 / 定位中 / 失败 / 无海拔显示 `--` 并给出说明与「开启定位权限」/「重试定位」入口；仅页面可见时监听，退后台立即停止。未申请 `INTERNET`、无第三方 SDK、数据仅在本机使用。`GeoFormatTest` 7 项、`LocationModelsTest` 6 项与 ViewModel 定位相关单测通过。
- [ ] **地图**：经纬度与海拔已支持，但仍不提供地图 / 瓦片展示；ColorOS 扩展地图需要定位权限与网络地图数据，与「不申请网络权限、纯离线」定位冲突，不在当前范围内。

## 0.2.0 已补掉的历史待办

- [x] **横屏 / 平板 / 折叠屏专门布局**：新增 `CompassLayout` 响应式规则（可用宽度 ≥ 600dp 切左右双栏，竖屏表盘上限 308dp、双栏表盘上限 360dp 且受高度约束），主界面双栏左表盘右读数 / 状态卡片，窄屏自动收窄表盘；规则由 6 项 JVM 单测覆盖。仅完成代码与单测，尚未上机核验各尺寸。
- [x] **独立「磁北 / 真北」快捷切换**：0.2.0 曾提供主界面胶囊分段开关；本轮改版后已按需求移除，真北改由离线 WMM2025 依据本机定位自动修正，不再提供手动切换与步进设置。

## 工程与质量

- [ ] **UI 层自动化测试**：当前 211 个 JVM 单测覆盖领域层（方位 / 平滑 / 旋转矢量 / 磁场干扰 / 倾角 / 方向锁定 / 竖持瞄准 / EGM96 换算 / 主题与触感配置 / 地理坐标格式化 / 定位状态、provider 选择与最新定位选择 / 离线 WMM2025）、传感器精度映射、响应式布局规则、界面状态派生、主界面提示优先级、顶部传感器状态解析与精度提示去重、校准分步引导与精度历史合并、定位提示映射、触感上升沿逻辑、ViewModel（含定位权限与精度切换、自动磁偏角、EGM96 异步就绪重算、方向锁定、竖持瞄准、精度历史与触感开关、重试定位），均已通过；Compose UI 与真机传感器 / 定位链路仍无仪器测试，需模拟器或真机运行。
- [x] **单测 / 构建 / 覆盖率 CI 流水线（0.0.6）**：`.cnb.yml` 的 `main.push` 作业 `build-and-test` 与 `main.pull_request` 作业 `pull-request-check` 均执行 `:app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck :app:koverXmlReportDebug :app:koverVerifyDebug`；PR 作业不引用密钥、不同步 GitHub，`sync-to-github` 仍仅在 `main.push` 执行。`app/build.gradle.kts` 为 debug 变体配置 Kover 行覆盖率门槛 `minBound(20)`（当前基线 24.77%，余量约 4.8 个百分点），本地全量重跑 211 项单测全部通过（0 失败 / 0 错误 / 0 跳过），`ktlintCheck` 0 告警，`koverVerifyDebug` 通过。

## 图标

- [x] 已接入 ZenKit v2 图标包 `compass` 正式图标（深海蓝 #1A6F8C，四向断开圆环 + 55% / 白色双色指针 + 中心轴）：432×432 自适应前景 / 背景 PNG（`mipmap-xxxhdpi`）+ 五档密度传统 `ic_launcher.png` / `ic_launcher_round.png` 兜底 + `mipmap-anydpi-v26` 自适应配置，移除原有矢量图标。图标包未提供 monochrome 单色层，未接入 API 33+ 主题图标。

## 验证记录

### 本轮（2027-01-01 凌晨，0.0.6 CI 与覆盖率铺设，仅工程配置与文档）

- [x] **CI 与覆盖率门禁**：`.cnb.yml` 的 `main.push` 作业 `build-and-test` 与 `main.pull_request` 作业 `pull-request-check` 均执行单测、debug 构建、ktlint、Kover XML 报告与覆盖率门槛验证；PR 作业不引用密钥、不同步 GitHub，`sync-to-github` 仍仅在 `main.push` 执行；`app/build.gradle.kts` 增加 debug 变体 Kover 规则 `minBound(20)`（行覆盖率不低于 20%，相对 24.77% 基线留出约 4.8 个百分点余量）。
- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck :app:koverXmlReportDebug :app:koverVerifyDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline --console=plain` 成功（先 `--rerun-tasks` 全量重跑，再在版本升至 0.0.6 后复跑）；**211 项单测全部通过**（23 个测试类 XML，0 失败 / 0 错误 / 0 跳过），未发现此前提醒的 25 项既有单测失败，本轮未跳过测试、未放宽门槛；`ktlintCheck` 0 项告警；`koverVerifyDebug` 通过；未改业务功能、未新增运行时依赖、未引入 GPL/AGPL 代码。
- [x] **APK**：`app/build/outputs/apk/debug/app-debug.apk`，12,451,513 字节（约 11.87 MiB，2027-01-01 03:10）；`aapt2 dump badging` 核对 `versionCode=6`、`versionName=0.0.6`、`compileSdkVersion=36`、`minSdkVersion=26`、`targetSdkVersion=36`；权限仍仅定位相关，未申请 `INTERNET`。
- [x] **Kover 基线**（211 项单测，`:app:koverXmlReportDebug`）：行 847 / 3419（24.77%）、指令 6114 / 30262（20.20%）、分支 720 / 1746（41.24%）、方法 146 / 370（39.46%）、类 52 / 88（59.09%）；已同步 `docs/ENGINEERING.md` 与 README「CI 与覆盖率」章节。
- [ ] **未验证项**：本轮未启动模拟器 / 未上真机；CNB 远端流水线的实际执行结果（`main.push` 与 `pull_request` 两条作业、`sync-to-github` 仅 main.push 触发）待在 CNB 平台确认；此前各版本真机验收项仍保持未验证。

### 本轮（2026-12-31 凌晨，0.0.5 健壮性修复、设置开关无障碍与基线刷新，仅 JVM 单测与构建）

- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck :app:koverXmlReportDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline --console=plain` 成功，**211 项单测全部通过**（23 个测试类 XML，0 失败 / 0 错误 / 0 跳过），`ktlintCheck` 0 项告警，产出 `app/build/outputs/apk/debug/app-debug.apk`（12,451,513 字节，约 11.87 MiB，2026-12-31 06:33）；`aapt2 dump badging` 核对 `versionCode=5`、`versionName=0.0.5`、`compileSdkVersion=36`、`minSdkVersion=26`、`targetSdkVersion=36`。
- [x] **新增单测**：`CompassViewModelTest` 新增 5 项（EGM96 就绪自动重算、仅重算最新定位、权限撤销 / 缺失后忽略回调、精确→大致权限降级重启监听），由 48 增至 53 项；单元测试总数由 206 增至 211 项（+5）。
- [x] **功能与修复**：EGM96 网格异步就绪后自动重算已缓存定位海拔与磁偏角；精确→大致权限降级时重启定位监听；触感反馈设置行整行可点切换并具备开关语义；未新增权限或第三方依赖，未引入 GPL/AGPL 代码。
- [x] **Kover 覆盖率基线**（211 项单测，`:app:koverXmlReportDebug`）：行 847 / 3419（24.77%）、指令 6114 / 30262（20.20%）、分支 720 / 1746（41.24%）、方法 146 / 370（39.46%）、类 52 / 88（59.09%），已同步到 `docs/ENGINEERING.md`。
- [ ] **未在真机 / 模拟器运行**：本轮为纯代码改动、未开模拟器；EGM96 异步就绪自动重算时序、精确→大致权限降级后的定位 provider 切换、触感反馈整行点击与读屏开关朗读均未上机核对，待按下方验收步骤验证。

### 本轮（2026-12-31 凌晨，0.0.4 第二批 P1 功能与验证补齐，仅 JVM 单测与构建）

- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline --console=plain` 成功，**206 项单测全部通过**（23 个测试类 XML，0 失败 / 0 错误 / 0 跳过），`ktlintCheck` 0 项告警，产出 `app/build/outputs/apk/debug/app-debug.apk`（12,451,513 字节，约 11.87 MiB，2026-12-31 05:03）；`aapt2 dump badging` 核对 `versionCode=4`、`versionName=0.0.4`、`compileSdkVersion=36`、`minSdkVersion=26`、`targetSdkVersion=36`。
- [x] **新增单测**：`AzimuthLockMathTest` 5 项、`AimModeMathTest` 5 项、`Egm96GeoidTest` 7 项、`CalibrationGuideTest` 6 项、`HapticCuesTest` 3 项、`LocationHintResolverTest` 5 项，以及 `CompassViewModelTest`（新增 8 项至 48 项）、`CompassSettingsTest`（新增 1 项至 3 项），另补齐 `CalibrationGuideTest.mergeAccuracyHistoryDedupesAdjacentAcrossLists`；单元测试总数由 166 增至 206 项（+40）。
- [x] **功能实现**：方向锁定与偏离提示、竖持瞄准模式准星、离线 EGM96 正高换算与椭球高降级提示、8 字校准分步引导与校准完成反馈、可选触感反馈与对准上升沿触感、无障碍 live region / 触控尺寸 / 多尺寸滚动适配；新增离线网格资源与 `docs/EGM96.md` 来源说明（NGA Public Domain），未新增权限或第三方依赖，未引入 GPL/AGPL 代码。
- [ ] **未在真机 / 模拟器运行**：本轮为纯代码改动、未开模拟器；新增锁定 / 瞄准 / EGM96 海拔 / 校准步骤 / 触感开关 / 无障碍与多尺寸适配均未上机核对，待按下方验收步骤验证。

### 本轮（2026-12-31 凌晨，0.0.3 第一批 P0 告警 / 状态提示实现，仅 JVM 单测与构建）

- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug :app:ktlintCheck -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline --console=plain` 成功，**166 项单测全部通过**（0 失败 / 0 错误 / 0 跳过），`ktlintCheck` 0 项告警，产出 `app/build/outputs/apk/debug/app-debug.apk`（10,769,728 字节，2026-12-31 03:42）；`aapt2 dump badging` 核对 `versionCode=3`、`versionName=0.0.3`、`compileSdkVersion=36`、`minSdkVersion=26`、`targetSdkVersion=36`。
- [x] **新增单测**：`CompassHintResolverTest` 8 项、`MagneticDisturbanceDetectorTest` 8 项、`CompassSensorStatusTest` 12 项，单元测试总数由 138 增至 166 项（+28）。
- [x] **功能实现**：主界面磁干扰告警卡与「去校准」入口、校准弹窗磁干扰提示、顶部传感器状态胶囊、精度下降 / 恢复顶部浮层与约 3.2 秒自动收起；未新增权限或第三方依赖，未引入 GPL/AGPL 代码。
- [ ] **未在真机 / 模拟器运行**：本轮为纯代码改动、未开模拟器；新增告警卡、状态胶囊、精度浮层、去抖 / 自动收起时机与读屏语义均未上机核对，待按下方验收步骤验证。

### 本轮（2026-12-30 凌晨，健壮性自查 + 单测覆盖体检，仅 JVM 单测与构建）

- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline` 成功，**135 项单测全部通过**（0 失败 / 0 跳过），产出 `app/build/outputs/apk/debug/app-debug.apk`（11,192,808 字节，2026-12-30 00:33）。
- [x] **健壮性修复**：
  - 旋转矢量持续无效时退出融合模式，回退加速度计 + 磁力计叉积法，不再一直停留在无效读数状态（`CompassViewModel`）；
  - 重试定位失败且已有缓存坐标时保留上次有效坐标并恢复「已获取」，不再卡在「定位中」（`CompassViewModel`）；
  - 越界纬度 / 经度不再按负号误判半球标签，海拔四舍五入到 0 时规范为 `0.0米`（`GeoFormat`）；
  - 极大有限磁场强度格式化不再发生整数溢出（`MagneticFieldMath`）；
  - GPS 与回退 provider 定位按时间戳选择最新一路，时间相同优先 GPS（新增 `LocationFixSelector`，接入 `AndroidLocationSource`）。
- [x] **新增单测**：新增 `CompassUiStateTest` 6 项，并扩充 `CompassViewModelTest`、`GeoFormatTest`、`MagneticFieldMathTest`、`LocationModelsTest`、`HeadingSmootherTest`、`TiltMathTest`、`RotationVectorMathTest`、`Wmm2025Test`、`AzimuthMathTest`、`CompassDirectionTest`、`CompassSettingsTest`；单元测试总数由 107 增至 137 项（+30）。
- [x] **0.0.2 发版重建**：版本号升至 0.0.2 后重新执行 `:app:testDebugUnitTest :app:assembleDebug` 成功，**135 项单测全部通过**（0 失败 / 0 跳过），产出 `app/build/outputs/apk/debug/app-debug.apk`（10,730,412 字节，2026-12-30 01:00）；`aapt2 dump badging` 核对 `versionCode=2`、`versionName=0.0.2`、`targetSdkVersion=36`。
- [x] **越权回调防护与复测**：权限撤销或缺失后忽略迟到的定位回调与失败回调，避免重新写回坐标或覆盖空闲状态；新增 2 项 ViewModel 单测，总数 137 项，重新执行 `:app:testDebugUnitTest :app:assembleDebug` 全绿，产出 APK 10,903,891 字节（2026-12-30 01:12）。
- [x] **旋转矢量静默回退与复测**：旋转矢量停止回调超过 1 秒时自动退出融合模式改由叉积法更新航向，恢复后立即重新接管；新增 1 项 ViewModel 单测（注入时钟验证阈值内保持 / 超时回退 / 恢复接管），总数 138 项，重新执行 `:app:testDebugUnitTest :app:assembleDebug` 全绿（0 失败），产出 APK 10,904,256 字节（2026-12-30 01:26）。
- [ ] **未在真机 / 模拟器运行**：本轮为纯代码改动、未开模拟器；界面、权限与真实定位 / 传感器链路待按下方验收步骤上机核对。

### 本轮（2026-12-29 夜，离线 WMM2025 + 经纬度海拔 + 深色玻璃界面改版，仅 JVM 单测与构建）

- [x] **单测与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline` 成功，**107 项单测全部通过**（0 失败 / 0 跳过），产出 `app/build/outputs/apk/debug/app-debug.apk`（11,192,808 字节，2026-12-29 23:29）。
- [x] **新增单测覆盖**：地理坐标 DMS / 海拔 / 半球标签与 `GeoPoint` 校验（`GeoFormatTest` 7 项）、定位权限状态解析 / provider 选择与回退（`LocationModelsTest` 6 项）、离线 WMM2025 参考点 / 时变 / 南北半球 / 海拔 / 过期返回 null / 小数年（`Wmm2025Test` 7 项）、ViewModel 定位生命周期 / 权限同步 / 自动磁偏角 / 重试定位（`CompassViewModelTest` 扩展）、主题与无符号角度格式化单测更新。
- [x] **离线约束核对**：`AndroidManifest.xml` 未声明 `INTERNET` 权限，仅新增 `ACCESS_FINE_LOCATION` / `ACCESS_COARSE_LOCATION` 与 `android.hardware.location.gps`（`required=false`）；未引入第三方 SDK 或依赖。
- [ ] **未在真机 / 模拟器运行**：本轮规则为纯代码改动、不开模拟器，界面与定位链路均未上机（见下方「尚未覆盖」）。

## 真机 / 模拟器验收步骤（待执行）

> 以下为 0.0.5 与 0.0.4 尚未上机项目的简明验收清单，按顺序执行即可覆盖当前所有真机 / 模拟器待验项。

1. **安装与冷启动**：`adb install -r app/build/outputs/apk/debug/app-debug.apk`；启动应用确认无崩溃，主界面显示表盘、顶部传感器状态胶囊与经纬度 / 海拔三行，未授权时显示 `--` 且有「开启定位权限」入口。
2. **定位权限与 EGM96 海拔**：点「开启定位权限」首次授权选「仅使用大致位置」，确认经纬度可显示、海拔为 `--`；到系统设置改为精确位置并返回应用，等待 GPS 后确认「海拔」按离线 EGM96 换算显示并出现换算说明，读数与已知海拔 / 系统指南针对照（米级误差内）；冷启动定位先于网格加载到达时，确认海拔先显示「椭球高」、网格就绪后自动变为正高且无需等待下一次定位回调（0.0.5）；在系统设置将精确位置改为大致位置返回应用，确认定位监听重启并按大致位置权限回退 provider 仍可更新坐标（0.0.5）；模拟网格资源异常或已知异常坐标，确认降级为「椭球高」标签与未应用修正提示且定位仍正常；再撤销权限，验证拒绝一次、永久拒绝（提供跳系统设置入口）与从设置返回后的恢复；无信号等待定位失败后点「重试定位」，确认状态恢复且已有缓存坐标不被清空。
3. **真实定位与离线磁偏角**：到室外或窗边等待 GPS 定位，核对经纬度 DMS、海拔与「传感器诊断」中的自动磁偏角符号 / 数值；关闭网络确认坐标、海拔和磁偏角仍可用（应用无 `INTERNET` 权限）。
4. **旋转矢量与回退**：平放、竖持、前后倾斜并旋转设备，确认航向平滑且无明显跳变；持续无效读数达到阈值后确认回退加速度计 + 磁力计仍显示航向；旋转矢量静默超过 1 秒（可在模拟器停止注入旋转矢量事件）确认叉积法接管，恢复后重新接管。
5. **方向锁定**：点击表盘锁定当前方向，确认出现目标方位与偏离提示；旋转设备核对「偏右 / 偏左」方向与度数、跨 0°/360° 最短夹角，进入 ±2° 内显示「已对准」并触发一次触感，偏离超过 ±4° 后才退出对准（回差）；再次点击表盘与点「解除锁定」均可解锁，核对读屏描述更新。
6. **竖持瞄准模式**：将设备顶部抬起逐步增大前后倾角，核对 ≥ 60° 进入准星与「竖持瞄准 · 顶部指向即为朝向」徽标、顶部指针读数，降低到 < 50° 才退出（10° 回差），临界角度附近不来回闪烁；遮挡 / 模拟倾角读数缺失或非法时自动退出。
7. **8 字校准分步引导**：制造低精度打开校准弹窗，确认「准备 / 画 8 字 / 验证」步骤随磁干扰与精度实时切换，磁干扰存在时停留在「准备」；画 8 字使精度从低 / 不可靠升到中 / 高，确认出现「校准完成」恢复前后精度卡片与精度记录；小屏下弹窗可滚动，开启 TalkBack 核对步骤状态描述与完成反馈朗读。
8. **触感反馈开关**：在设置弹层关闭「触感反馈」，确认按钮、标签、方向锁定与水平仪对准不再振动；重启应用确认开关保持关闭；重新开启后确认按钮触感、锁定 / 水平仪进入对准时各振动一次且持续对准不重复振动；点击「触感反馈」行标题、副标题或开关任意区域均可切换，开启 TalkBack 确认整行朗读为开关状态且不重复朗读（0.0.5）。
9. **磁干扰告警与状态提示**：将磁铁或磁吸保护壳靠近手机，等待磁场强度连续超范围（约 8 次），确认主界面出现「检测到磁场干扰」卡片、顶部状态胶囊变为「磁场受干扰」；点「去校准」确认弹窗顶部提示先远离磁铁 / 磁吸配件；移开后等待连续 4 次正常确认恢复。在模拟器注入 / 恢复磁场与零向量，核对状态胶囊各状态；触发精度从高 / 中降到低 / 不可靠再恢复，确认「精度下降」/「精度已恢复」浮层各只弹一次并在约 3.2 秒后自动收起。
10. **界面、多尺寸与无障碍**：核对深色玻璃表盘、底部胶囊 Tab 切到「水平仪」、水平与垂直读数及气泡偏移、精简设置各分区与传感器诊断弹层；切换浅色 / 深色 / 跟随系统主题并确认状态栏图标同步。旋转横屏及平板 / 折叠屏（宽度 ≥ 600dp）确认左右双栏不溢出、双栏水平仪读数区可滚动；小屏 360dp 宽与系统字体放大下确认标题最多两行省略、校准弹窗可滚动、按钮与分段控件易点击；开启 TalkBack 抽查主要读数、状态胶囊、校准反馈与设置项朗读。
11. **生命周期与恢复**：退到后台确认定位与传感器监听停止，回到前台恢复；旋转屏幕 / 分屏 / 进程被杀后恢复，确认主题、触感开关、权限状态与缓存坐标符合预期。

### 已实测（2026-12-29，0.2.0 升级构建，模拟器 CnbPocket_API36 / emulator-5554，API 36，1080x2400，420dpi）

> 说明：以下实测在当日规则调整（改为纯代码改动、不再上机）之前，于同一套 0.2.0 视觉升级代码的构建上完成；版本号升至 0.2.0 后仅重新执行单测与 `assembleDebug`，未再上机复测。

- [x] **构建与单测**：`:app:testDebugUnitTest` 47 项全部通过（跳过 0 / 失败 0 / 错误 0，含新增 `CompassLayoutTest` 6 项）；`:app:assembleDebug` 成功产出 `app-debug.apk`。
- [x] **安装与冷启动**：`adb install -r` 成功，`MainActivity` 冷启动 `TotalTime: 13884`，logcat 无 `FATAL EXCEPTION`。
- [x] **主界面（浅色 / 系统主题）**：渐变画布、径向渐变白底表盘（光晕 + 发丝描边 + 重绘指针）、`0°` 与「北」胶囊、磁北 / 真北分段控件、精度卡片与「校准指引」胶囊均正常；无障碍描述「当前方位 北，0 度」。
- [x] **主界面真北快捷切换**：点「真北」后指示块滑至真北，副标题与模式行变为「真北模式 · 磁偏角 0.0°」/「真北方向 · 磁偏角 0.0°」，`zenkit_compass.xml` 写入 `true_north_enabled=true`；点回「磁北」后恢复为 `false`。
- [x] **磁力计注入**：注入 `acceleration 0:0:9.81`、`magnetic-field -20:0:-40` 后读数为 `90°`「东」，无障碍描述「当前方位 东，90 度」，表盘反向旋转；测试后已恢复模拟器默认传感器值（`0:9.77631:0.812349` / `0:9.88766:-47.7452`）。
- [x] **设置弹层**：30dp 圆角顶部弹层、自定义手柄、方向 / 外观 / 校准与精度 / 关于四个分区与三段式主题控件渲染正常；整行点击「真北方向」开启（`true_north_enabled=true`）并展开磁偏角步进器，整行再次点击成功关闭（`false`）；点「+」两次后 `declination_degrees=1.0`，界面显示 `+1.0°`。
- [x] **深色主题**：在设置弹层选择「深色」后 `theme_mode=DARK`，弹层与主界面切换为深色色板（深色渐变画布、深蓝径向渐变表盘、发丝描边卡片）；真北 +1.0° 时读数显示 `91°`「东」；后续已清除应用数据恢复默认。
- [x] **8 字校准指引弹窗**：从精度卡片打开，深色下显示「8 字校准」标题、示意动画区、3 条编号步骤、「当前精度：高」胶囊与「知道了」主色胶囊按钮，点击正常关闭。
- [x] **传感器数据异常卡片与重试**：注入零向量后显示「传感器数据异常」卡片（双层同心圆徽标 + 胶囊「重试」按钮）；恢复默认传感器值后点击「重试」回到「传感器精度：高」正常读数。
- [x] **错峰入场**：冷启动连续截帧捕获到仅标题可见、其余内容处于淡入起点的中间帧，确认分区错峰入场生效。

### 已实测（2026-12-28 夜 ~ 2026-12-29 凌晨，0.1.0 MVP 基线，同上模拟器）

- [x] 原 MVP 主界面（深色）、表盘刻度与四向 / 四隅标签、磁力计注入、设置弹层与真北 / 磁偏角持久化、校准对话框、主题切换与系统跟随、精度提示文案单行显示等（详见 0.1.0 交付记录）。

### 尚未覆盖（未能验证，不视为已完成）

- [ ] **0.0.5 新增修复与交互（EGM96 网格异步就绪后自动重算海拔与磁偏角、精确→大致权限降级重启定位监听、触感反馈整行可点开关与开关语义）**：仅由 JVM 单测、编译与 `assembleDebug` 覆盖，未在真机或模拟器上核对异步加载时序、权限精度切换后的 provider 选择、整行点击区域、触感与读屏朗读。
- [ ] **0.0.4 新增功能与交互（方向锁定与偏离提示、对准触感；竖持瞄准准星与回差；EGM96 正高换算与椭球高降级；8 字校准分步引导、精度记录与校准完成反馈；触感反馈开关与持久化；live region、最小点击尺寸、滚动与多尺寸适配）**：仅由 JVM 单测、编译与 `assembleDebug` 覆盖，未在真机或模拟器上核对渲染、布局、回差与临界抖动、触感时机、EGM96 实际 GPS 高度对照、读屏语义与多尺寸滚动。
- [ ] **0.0.3 新增界面与交互（主界面磁干扰告警卡与「去校准」入口、校准弹窗磁干扰提示、顶部传感器状态胶囊、精度下降 / 恢复浮层与约 3.2 秒自动收起）**：仅由 JVM 单测、编译与 `assembleDebug` 覆盖，未在真机或模拟器上核对渲染、布局、截断、去抖 / 恢复时机、状态切换、浮层动效与读屏语义。
- [ ] **定位权限流程**：首次请求、拒绝、仅给大致位置、永久拒绝后跳系统设置、从设置返回后自动刷新与重试定位仅由 `LocationModels` / ViewModel 单测覆盖；`ActivityResultContracts` 与 `shouldShowRequestPermissionRationale` 真机行为未实测。
- [ ] **真实经纬度与海拔显示**：GPS / 网络 provider 实际回调、无海拔定位、室内定位失败、后台停止监听均未在真机验证；WMM2025 在真实定位下的磁偏角显示未与系统指南针对照。
- [ ] **旋转矢量融合**：仅由 JVM 单测、编译与 `assembleDebug` 覆盖，未在真机或模拟器上实测传感器事件流与界面渲染；磁干扰告警与顶部状态提示见上一项。
- [ ] **真机传感器**：未在真实设备上实测；模拟器仅验证注入固定向量后的读数映射，未验证真实地磁噪声、磁干扰与 8 字旋转后系统精度从低升高的过程。
- [ ] **校准卡片（低 / 不可靠精度）、加载态卡片、超时卡片、无加速度计 / 无磁力计 / 无传感器卡片**：仅由 JVM 单测与代码路径覆盖，未在界面上实测渲染与交互（加载态仅存在于冷启动首帧前，未捕获到稳定帧；模拟器无法卸载单个传感器或触发三秒无数据超时）。数据异常卡片已实测。
- [ ] **屏幕适配**：小屏（360dp 宽）、横屏双栏、平板 / 折叠屏与系统字体放大下的表盘尺寸、读数换行、弹层滚动未实测（0.2.0 仅通过 `CompassLayoutTest` 单测覆盖尺寸规则）。
- [ ] **配置变更与进程恢复**：旋转屏幕、分屏、密度变更、进程被杀后恢复设置未实测。
- [ ] **无障碍 TalkBack 实际朗读**：仅通过 uiautomator dump 核对 contentDescription、单选与开关语义；未开启 TalkBack 实测。0.2.0 为仅展示的开关清除了重复语义节点，该清理未上机复测。
- [ ] **动效观感**：按压回弹、触感反馈、分段指示块弹簧与状态卡片转场仅完成代码与截帧级确认，未逐项录屏核验。
