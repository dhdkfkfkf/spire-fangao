# 数学家梵高（spire-fangao）

![封面](publish/workshop_cover.png)

> 一个 if 线：如果梵高成为了数学家？
>
> 「你的圆规与画笔在尖塔前停下了……」

《杀戮尖塔》（Slay the Spire）角色 Mod：**数学家梵高 / 文森特·梵高**。  
在理性与狂热之间切换，用号数推演构图、用色相混调画作，把整座尖塔绘成一件作品。

支持语言：简体中文 / English。

## 特色

### 双态循环：理性 ⇄ 狂热

- **理性**：以「号数」（1~12）推演构图，上一张打出的牌决定基准号数 `X`。
  - 打出的牌是 `X` 的约数 → 摸 1 张牌
  - 打出的牌是 `X` 的倍数 → 返还 1 点能量
  - 同时满足时同时获得两种收益
- **失控计数**：连续打出既非约数也非倍数的牌会累积失控计数，达到阈值后强制进入狂热。
- **狂热**：号数失效；每张牌先失去 1 点生命、再消耗、最后按狂热效果结算（攻击约两倍，格挡约减半）。
- 通过牌效主动切回理性，清空失控计数并重新确立基准号数 `X`。

### 调色盘与著作牌

- **调色盘**：回合内随时可用、不耗能量、无次数限制。
  - 理性：弃置至少两张牌，按点数之和（对 12 取余，0 视为 12）检索对应号数的牌。
  - 狂热：消耗至少两张牌，按红 / 黄 / 蓝三色混调，从 6 个色相著作池唤出梵高画作。
- 调色盘选牌时右侧显示规则与预览：理性显示点数求和/检索规则，狂热显示著作池与混色结果预览。
- **24 张著作牌**：不进入普通奖励池，通过狂热调色与营火「收录名画」加入收藏；每池满 3 张后可替换。
- 78 张普通牌 + 2 张衍生牌 + 24 张著作牌，包含约数/倍数触发、改号、改色、消耗堆联动等体系。

### 角色内容

- 初始生命 75，初始遗物「黄房子里的黄金尺」，10 张初始牌组。
- 6 件专属遗物：黄房子里的黄金尺、断弦圆规、洗笔水罐、测距单片镜、圣雷米画架、星空调色盒。
- 专属事件「黄房子里的算稿」（第 1~2 层问号房）。
- 理性 / 狂热双形态 Spine 战斗立绘与切换动画；双套能量球、专属卡框、能力图标、遗物/事件美术。
- 完整中英文词条系统（理性、狂热、号数、色相、约数、倍数、质数、保留等），卡面术语可高亮并悬停查看说明。
- 24 张梵高公有领域画作卡图；选角背景与签名选角按钮；死亡图与营火休息立绘。
- 真结局通关动画（击败心脏后）：动态《麦田群鸦》短片 + 文案「谨以此作，敬文森特·梵高。」，播放中支持长按跳过。
- 狂热态专属战斗氛围：暖色油画光、燃烧暗角、四角星月漩涡、漂浮火星与颜料碎片，以及进入狂热的金色冲击爆发。
- 专属音效：理性/狂热切换、点击调色盘与确认调色材料。
- 战斗内梵高手牌上方始终显示当前号数（沿用原版快速选牌数字样式，无需开启原版设置）；开启快速选牌时按键数字以右侧小号描金角标区分，无号数牌不显示。
- 手牌上移可在 **Mods → 数学家梵高** 设置页手动开启（默认关闭）。

## 安装

1. 安装 [ModTheSpire](https://steamcommunity.com/sharedfiles/filedetails/?id=1605060445)（3.30.0）以及依赖 **BaseMod 5.56.0**、**StSLib**。
2. 下载 Releases 中的 `fangao.jar`，放入：
   ```text
   <Slay the Spire 安装目录>/mods/
   ```
3. 启动 ModTheSpire，勾选「数学家梵高」、BaseMod、StSLib。
4. 在选角界面选择「文森特·梵高」。

游戏版本：Slay the Spire `12-18-2022`（Steam 版 v2.3）。

## 从源码构建

需要 JDK 8 与以下本地依赖 jar：`desktop-1.0.jar`、`BaseMod.jar`、`ModTheSpire.jar`、`StSLib.jar`。

```bash
bash scripts/build.sh
# 产物：dist/fangao.jar
```

可通过环境变量覆盖默认路径：

```bash
JDK_HOME=/path/to/jdk8 LIB_DIR=/path/to/libs bash scripts/build.sh
```

当前构建脚本默认面向 Windows Git Bash；其它平台请确保 classpath 分隔符与路径可用。

### 重新生成通关视频资源

```bash
python scripts/process_cutscene_video.py [可选：视频路径]
# 输出 24fps 1280x720 帧序列 + OGG 音频到 src/main/resources/fangaoResources/
```

## 项目结构

```text
src/main/java/com/fangao/sts/       角色、卡牌、遗物、事件、补丁与 UI
src/main/resources/fangaoResources/ 图片、音频、中英文本地化
scripts/                            构建、美术处理与视频转换脚本
docs/                               设计稿与美术规范
publish/                            发布用封面与工坊文案
dist/                               构建产物（发布时上传 Release）
```

设计文档：[docs/DESIGN.md](docs/DESIGN.md)  
美术与卡面规范：[docs/ART_SPEC.md](docs/ART_SPEC.md)、[docs/CARD_FRAME_SPEC.md](docs/CARD_FRAME_SPEC.md)、[docs/ENERGY_ORB_SPEC.md](docs/ENERGY_ORB_SPEC.md)

## 已知事项

- 当前版本 `v1.0.18`；后续仍会继续完善细节。
- 真结局通关动画挂在原版心脏结局 `Cutscene` 流程；普通三层通关原版直接走 `DeathScreen`，不播放该分镜动画。
- 收藏数据通过 BaseMod 存档字段保存；使用旧存档前建议备份。
- 未声明与其它修改选角、通关 Cutscene 或 VictoryScreen 流程的 Mod 的兼容性。

## 素材与致谢

- **卡图**：Vincent van Gogh 公有领域画作，来源 Wikimedia Commons，已裁切用于卡面。
- **美术 / 图标 / 立绘**：使用本地 AI 图像生成素材并进行后期处理与骨骼绑定。
- **通关动画**：视频素材由作者提供，预处理为逐帧序列与 OGG 音频。
- **字体**：通关文案使用游戏内置宋体，本仓库不分发字体文件。
- **依赖**：BaseMod、StSLib、ModTheSpire。

**AI 生成内容披露**：本 Mod 包含预生成的 AI 辅助美术素材与视频处理；不包含游戏内实时 AI 生成内容。

## 许可证

本仓库暂未附带开源许可证。

## 反馈

- 问题反馈：https://github.com/dhdkfkfkf/spire-fangao/issues
- 创意工坊：https://steamcommunity.com/sharedfiles/filedetails/?id=3860757608
