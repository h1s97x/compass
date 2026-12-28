# ZenKit 指南针

ZenKit 统一风格的原生 Android 指南针应用：磁力计 + 加速度计融合求方位角，大罗盘刻度盘平滑旋转，实时度数与中文方位，支持真北（手动磁偏角）、8 字校准与精度提示、异常提示和深色模式。全部中文、纯离线、不申请任何权限。

## 功能（v0.1.0 MVP）

- **方位角融合**：加速度计 + 磁力计叉积法（与 Android `SensorManager.getRotationMatrix` 同一约定）求倾斜补偿后的磁航向，手机竖握、平放或前后倾斜均可使用。
- **大罗盘表盘**：每 2° 刻度，四向「北 / 东 / 南 / 西」与四隅「东北 / 东南 / 西南 / 西北」中文标签、每 30° 度数数字；表盘随航向反向旋转，使用 110 ms 线性补间 + 展开角平滑，从 359° 到 1° 不会反向转一整圈。
- **实时读数**：64sp 等宽数字度数 + 方位胶囊标签（八方位中文），下方显示当前模式（磁北 / 真北 · 磁偏角）。
- **真北选项（简化）**：设置面板内手动开启真北并步进设置磁偏角（东偏为正、西偏为负，步进 0.5°，范围 ±30°），开启后叠加到显示角度。不做基于定位的自动磁偏角。
- **8 字校准与精度提示**：映射磁力计精度状态为 未知 / 不可靠 / 低 / 中 / 高；低或不可靠时展示带循环动画的校准卡片，任意状态下均可打开「8 字校准」指引对话框（示意动画 + 三步说明 + 当前精度）。数据源本身不调用传感器校准接口，依靠用户按指引旋转设备改善磁力计精度。
- **异常提示**：缺少加速度计 / 缺少磁力计 / 均缺失时显示对应中文提示与「重新检测」；注册后 3 秒内未收到完整数据对显示超时卡片；连续 20 次无效读数（零向量、NaN、磁场与重力几乎平行）显示数据异常卡片；所有异常卡片均提供重试按钮。
- **深色模式**：跟随系统 / 浅色 / 深色三档，选择持久化到 SharedPreferences，切换时同步状态栏与导航栏图标明暗。
- **设置持久化**：真北开关、磁偏角、主题均保存在本地 `zenkit_compass` SharedPreferences。
- **应用图标**：已接入 ZenKit v2 图标包 `compass`（深海蓝 #1A6F8C，四向断开圆环 + 55% / 白色双色指针 + 中心轴）：432×432 自适应前景 / 背景 PNG（`mipmap-xxxhdpi`）+ 五档密度传统 `ic_launcher.png` / `ic_launcher_round.png` 兜底 + `mipmap-anydpi-v26` 自适应配置，Manifest 使用 `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round`；图标包未提供 monochrome 单色层，未接入 API 33+ 主题图标。

## 技术栈

与同目录 ZenKit 应用（clock / weather / calculator）保持一致：

- Kotlin 2.4.21、AGP 9.4.1（内置 Kotlin）、Gradle 9.8.2
- Jetpack Compose（BOM 式显式版本：compose 1.7.8、Material 3 1.4.0、activity-compose 1.13.0、lifecycle 2.10.0）
- compileSdk / targetSdk 36，minSdk 26，JVM 17
- 依赖 `zenkit-common`（通过 `-PzenkitCommonPath=...` 以 included build 方式接入）
- 单测：`kotlin("test-junit")`，ViewModel 与领域层不依赖 Android，可直接 JVM 单测

## 目录结构

```
app/src/main/kotlin/com/zenkit/compass/
├── CompassApplication.kt        # Application 与 AppContainer（手动依赖容器：传感器源、设置存储）
├── MainActivity.kt              # 单 Activity，edge-to-edge，组装 Compose 主题与界面
├── data/
│   └── SettingsStore.kt         # 设置存储接口 + SharedPreferences 实现
├── domain/
│   ├── AzimuthMath.kt           # 方位角融合、角度归一化、格式化（纯 Kotlin）
│   ├── CompassDirection.kt      # 八方位中文映射
│   ├── HeadingSmoother.kt       # 圆周展开角平滑（最短弧、自适应跟随）
│   └── CompassSettings.kt       # 真北 / 磁偏角 / 主题设置模型
├── sensor/
│   ├── CompassSensorSource.kt   # 传感器数据源接口、可用性与精度枚举
│   └── AndroidCompassSensorSource.kt  # SensorManager 实现（加速度计 + 磁力计 + 超时）
└── ui/
    ├── CompassUiState.kt        # 不可变界面状态
    ├── CompassViewModel.kt      # 状态管理（不引用 Android 类，便于单测）
    ├── CompassScreen.kt         # 主页面：标题、表盘、读数、状态卡片、异常卡片
    ├── CompassDial.kt           # 大罗盘表盘 Canvas
    ├── CompassSettingsSheet.kt  # 设置底部弹层
    ├── CalibrationDialog.kt     # 8 字校准指引对话框
    ├── FigureEightHint.kt       # 8 字轨迹示意动画
    ├── ZenComponents.kt         # 卡片、按钮、设置行、开关等统一组件
    └── theme/CompassTheme.kt    # 浅色 / 深色配色与形状
app/src/test/java/com/zenkit/compass/   # 领域、传感器精度、ViewModel 单元测试
app/src/main/res/
├── mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/  # 五档密度传统 ic_launcher.png / ic_launcher_round.png 兜底
├── mipmap-xxxhdpi/              # 432×432 自适应前景 / 背景 PNG（ic_launcher_foreground.png / ic_launcher_background.png）
└── mipmap-anydpi-v26/           # Adaptive Icon 配置（ic_launcher.xml / ic_launcher_round.xml）
```

## 构建与测试

```bash
# 单元测试
./gradlew :app:testDebugUnitTest -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline

# 构建 Debug APK（输出 app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug -PzenkitCommonPath=F:/code/h1s97x/zenkit-common --offline
```

- 版本号位于 `gradle.properties`（`VERSION_NAME=0.1.0`、`VERSION_CODE=1`），`applicationId` 为 `com.zenkit.compass`。
- 环境变量参考：`JAVA_HOME=C:/Program Files/Java/jdk-22`、`ANDROID_HOME=C:/Users/1/AppData/Local/Android/Sdk`。

## 验证状态

- 单元测试 41 项全部通过（`:app:testDebugUnitTest`），`:app:assembleDebug` 构建成功。
- 已在模拟器（API 36，1080x2400 竖屏）实测主流程：启动、深浅色主题、表盘与读数随注入的加速度计 / 磁力计数据更新、真北 / 磁偏角、设置持久化、8 字校准指引对话框。
- 尚未覆盖项（真机传感器、低 / 不可靠精度与无传感器等异常界面、小屏与横屏适配）及逐项记录见 [TODO.md](TODO.md)。

## 权限

无。应用不申请任何权限（网络、定位、存储均不需要），不包含广告或统计 SDK。

## 已知限制与取舍

- **真北为手动磁偏角**：不做基于定位的自动磁偏角（需要定位权限与在线/离线地磁模型），仅提供 ±30°、0.5° 步进的手动设置。
- **不做陀螺仪融合**：航向仅由加速度计与磁力计计算，响应略慢于旋转矢量 / 陀螺仪融合方案；后续可选优化见 `TODO.md`。
- **校准依赖系统精度反馈**：不直接调用厂商校准接口，用户按 8 字指引旋转设备后由系统 `onAccuracyChanged` 反映精度提升。
- **未做平板 / 横屏专门适配**：页面为纵向单列、可滚动布局，小屏与横屏可显示但不做专门排版。

更多待办与验证记录见 [TODO.md](TODO.md)，变更历史见 [CHANGELOG.md](CHANGELOG.md)。

## 许可证

本项目采用 [Apache License 2.0](LICENSE)。

Copyright 2026 H1S97X
