# 仓库使用说明

这个仓库是「恒迹 · 场景化习惯打卡」的完整源码仓库，含分模块的提交历史、功能分支与
`v1.0.0` 标签。老师验收时可以直接看 `git log`，也可以从远端 `git clone`。

## 一、历史长什么样

```
* 53143b3 (tag: v1.0.0) chore(release): 归档 v1.0.0 签名 APK 与校验信息
* 35b9522 docs: 12 页演示说明、第二次进度汇报与 16 张实机截图
* 0759a88 docs: 补技术说明（模块映射、技术栈、取舍与踩坑）
*   6973604 merge: 地图选点、定位、提醒与数据页
|\
| * 8a9ff96 feat(ui): 我的页（定位状态 / 提醒开关 / 演示模式 / 本地数据）
| * 8eb3f2d feat(ui): 数据页 12 周热力图、完成率与六枚勋章
| * cdafb63 feat(reminder): 每日 21:00 本地提醒
| * 88bdffa feat(location): LocationManager 双源定位与 last-known 顶位
| * d22a3b3 feat(map): 高德栅格瓦片与围栏选点
|/
*   92484d6 merge: 界面骨架与今日页、习惯管理
...
```

- `main`：集成分支，4 个功能分支全部用 `--no-ff` 合并，分支痕迹保留；
- `feature/data-layer`、`feature/checkin`、`feature/ui-shell`、`feature/map-reminder`：各自的开发分支，都没有删除；
- `v1.0.0`：可交付状态（带签名的 APK 就在这个提交里）。

查看用：

```bash
git log --graph --oneline --decorate --all
git tag -n
git show --stat v1.0.0
```

## 二、三种交付形态，任选

| 形态 | 文件 | 适合谁 |
| --- | --- | --- |
| 工作副本 | `repo/` 目录（已含 `.git`） | 直接在里面改、直接 `git push` |
| 单文件仓库 | `恒迹-源码仓库.bundle`（28 MB） | 只用 git 收发，体积最小、历史完整 |
| 压缩包 | `dist/恒迹-源码仓库-v1.0.0.zip`（56 MB） | 老师只想解压看目录 |

从 bundle 克隆（bundle 就是一个「可克隆的文件」）：

```bash
git clone 恒迹-源码仓库.bundle hengji
cd hengji
git branch -a          # main + 4 个 feature 分支
git tag                # v1.0.0
```

## 三、推到 Gitee / GitHub

```bash
cd repo
git remote add origin https://gitee.com/<你的账号>/hengji.git
git push -u origin main
git push origin --all      # 4 个功能分支
git push origin --tags     # v1.0.0
```

GitHub 上把默认分支设为 `main`，仓库描述可以抄 README 的第一句。

## 四、作者信息

提交作者目前是占位账号 `hengji-a` / `hengji-b` / `hengji-c`，
推送前按 [tools/rewrite-authors.md](../tools/rewrite-authors.md) 换成三位成员的真实姓名与邮箱，
再 `git push --force` 覆盖远端即可（脚本用 Git 自带的 `filter-branch`，不需要额外装工具）。

## 五、常见问题

**历史里为什么没有 `keystore.properties` 和 `.jks`？**
签名文件与密码不入库（`.gitignore` 已排除），这是安全惯例。要重新打 release 包，
照 `docs/技术说明.md` 里的说明新建自己的密钥即可；仓库里 `dist/` 已归档打好包的 APK。

**直接 clone 下来能编译吗？**
能。只需要本机有 JDK 17+ 与 Android SDK（compileSdk 37.2），`local.properties` 不用提交，
Gradle 会读 `ANDROID_HOME`：

```bash
cd app
./gradlew :app:assembleDebug     # Windows: gradlew.bat :app:assembleDebug
```

**APK 占 13 MB，要不要放进仓库？**
课程交付需要能直接安装的包，所以放进了 `dist/` 并打了 tag。若以后改用 Git LFS 或
Releases 挂附件，把这个文件移出去即可，历史里保留 tag 依然能取回。
