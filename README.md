# 恒迹 · 场景化习惯打卡

> 一个把「习惯」钉在真实地点上的 Android 应用：只有当你真的站在那个地方、并且在设定时段内，
> 点「打卡」才算数。课程《移动应用开发及安全》大作业（三人小组）。

<p>
  <img src="docs/截图/01-today.png" width="235" alt="今日页">
  <img src="docs/截图/06-map-picker.png" width="235" alt="地图选点">
  <img src="docs/截图/07-stats.png" width="235" alt="数据页">
  <img src="docs/截图/09-me.png" width="235" alt="我的">
</p>
> 不想编译？直接下载 [Releases](https://github.com/WDQ0202/hengji/releases) 里的 APK（release 签名，装完即用）。


## 它解决什么

普通打卡 App 的问题是「随手就能点」——躺在宿舍也能点「完成」，打卡退化成安慰剂。
恒迹给每个习惯绑一个**地点 + 半径围栏 + 有效时段**，把「意志力」换成「环境」：
想完成晨读，就得走进图书馆；想跑步，就得先到操场。

一次打卡要过五道闸门：今天是否已打卡 → 今天是否是计划日 → 当前是否在有效时段 →
是否拿到定位 → 距离是否 ≤ 半径。任何一道不过，都不会入库，但**失败也会留痕**
（`valid = false` 的记录 + 当时距离），用来回看「我离现场还差多远时点的打卡」。

## 四个模块

| 模块 | 在 App 里的样子 |
| --- | --- |
| 习惯管理 | 名称 / 图标 / 分类（学习·运动·作息·生活）/ 重复周期（周一~周日任意组合）/ 有效时段 / 打卡场景 / 半径，支持编辑、归档、删除 |
| 场景化 LBS 打卡 | 地图拖选地点、绿色围栏圆、半径滑杆 50–500 米；GPS + 网络双源定位；最近定位距离实时显示在卡片上 |
| 数据可视化 | 12 周 × 7 天热力图、今日环形进度、各习惯 30 天完成率、连续与最长连续天数、场景洞察 |
| 激励与提醒 | 六枚勋章（首次 / 连续 3 天 / 连续 7 天 / 累计 30 次 / 场景达人 / 坚持一月）+ 每日 21:00 本地提醒 |

## 快速开始

```bash
# 1. 环境：JDK 17+、Android SDK（compileSdk 37.2）、Gradle 用自带的 wrapper
export JAVA_HOME=/path/to/jdk
export ANDROID_HOME=/path/to/android-sdk

# 2. 编译 debug 包
cd app
./gradlew :app:assembleDebug          # Windows: gradlew.bat :app:assembleDebug

# 3. 装到设备/模拟器并启动
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.hengji.app/.MainActivity
```

**演示时不在北京怎么办？** 示例场景都在北京（国家图书馆 / 天安门广场 / 宿舍书桌），
两条路任选：

```bash
# 路 A：把模拟器定位改到北京（真机无效）
adb emu geo fix 116.3975 39.9087

# 路 B：App 内「我的 → 演示模式」，或首屏橙色横幅上的「开启演示模式」
#      —— 跳过围栏校验，记录里会标注「演示」，不污染真实数据
```

## 目录结构

```
.
├── app/                      Android 工程（Gradle 根）
│   ├── build.gradle.kts        AGP 9.4.0（内置 Kotlin）+ Compose 插件
│   ├── settings.gradle.kts
│   ├── gradle/wrapper/         Gradle 9.6.0（distributionUrl 指向国内镜像）
│   └── app/
│       └── src/main/
│           ├── java/com/hengji/app/
│           │   ├── MainActivity.kt
│           │   ├── data/        Models / HabitDb / HabitRepository
│           │   ├── domain/      HabitStats：打卡规则与统计
│           │   ├── location/    LocationTracker
│           │   ├── map/         GaodeTileSource
│           │   ├── reminder/    ReminderScheduler / ReminderReceiver
│           │   ├── ui/          AppNav、theme、components、screens
│           │   └── viewmodel/   AppViewModel（唯一状态源）
│           └── res/             布局主题、图标、字符串
├── docs/
│   ├── 技术说明.md             模块映射、技术栈、取舍与踩坑（详细版）
│   ├── 演示说明.pdf            12 页：包里有什么、怎么装、三条演示路线
│   ├── 汇报-第二次进度.pdf/.pptx  24 页进度汇报（含截图与架构）
│   └── 截图/                   16 张实机截图
├── dist/                     可直接安装的签名 APK + 校验信息
├── tools/rewrite-authors.md  如何把提交作者改成三位成员的真实信息
└── CONTRIBUTING.md           分支、提交信息与评审约定
```

## 技术栈

| 项 | 选择 |
| --- | --- |
| 语言 / UI | Kotlin 2.4.21 + Jetpack Compose（BOM 2026.11.01）+ Material 3 |
| 构建 | AGP 9.4.0（AGP 9 起内置 Kotlin，不再需要 `org.jetbrains.kotlin.android`）、Gradle 9.6.0 |
| 架构 | MVVM + Repository，单向数据流：UI → ViewModel → Repository → 数据层 |
| 存储 | SQLiteOpenHelper（两张表：`habits` / `check_ins`）+ SharedPreferences |
| 地图 | osmdroid 6.1.20 + 高德栅格瓦片（无需 AppKey，离线可缓存） |
| 定位 | `LocationManager`（GPS 2s/1m、NETWORK 3s/3m，先用 last-known 顶位） |
| 提醒 | `AlarmManager` 重复闹钟 + `NotificationCompat` |
| 可视化 | 自绘 Canvas（环形进度、热力图、勋章墙），不引入图表库 |

两处与最初设计稿不同的取舍，理由写在 [docs/技术说明.md](docs/技术说明.md)：
Room/KSP → SQLiteOpenHelper（AGP 9 下 KSP 版本匹配不确定）、高德地图 SDK → osmdroid + 瓦片（免 Key）。

## 交付物

- `dist/恒迹-v1.0.0-release.apk` —— 已用发布证书签名，可直接安装
- `docs/演示说明.pdf` —— 拿给别人演示时的操作说明（三条路线）
- `docs/截图/` —— 报告与答辩可用的 16 张实机截图

## 许可

课程作业，仅用于教学与演示。
