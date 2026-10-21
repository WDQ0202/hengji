# 协作约定

三人小组，按**功能分支**推进，`main` 保持随时可编译。

## 分支

| 分支 | 负责内容 |
| --- | --- |
| `main` | 集成分支，只接受已自测的合并；每个 tag 对应一次可交付状态 |
| `feature/data-layer` | 领域模型、SQLite、仓库层 |
| `feature/checkin` | 打卡判定规则、状态层 |
| `feature/ui-shell` | 导航、今日页、习惯管理 |
| `feature/map-reminder` | 地图选点、定位、提醒、数据页、我的页 |

分支命名：`feature/<范围>`、`fix/<问题>`；合并一律 `--no-ff`，保留分支痕迹。

## 提交信息

沿用 Conventional Commits 的简化版：

```
<type>(<scope>): <做了什么>

type: feat | fix | docs | build | chore | refactor
scope: data | domain | ui | map | location | reminder | release
```

一个提交只做一件事：改界面就别顺手改数据库；格式化单独提交。

## 合并前自检

1. `./gradlew :app:assembleDebug` 通过；
2. 装到模拟器（Pixel_8_API_37）实跑一遍改动涉及的页面；
3. 涉及打卡逻辑的改动，手动验证「围栏内成功 / 围栏外拒绝 / 时段外灰按钮」三种状态；
4. 截图放进 `docs/截图/`，命名沿用 `序号-页面.png`。

## 不要提交

`build/`、`.gradle/`、`.kotlin/`、`local.properties`、`keystore.properties`、
`*.jks` —— 已写进 `.gitignore`；签名文件与密码只留在自己机器上。
