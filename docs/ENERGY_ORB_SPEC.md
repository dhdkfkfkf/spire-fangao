# 文森特双态能量球规范

> 实现：`com.fangao.sts.characters.VincentEnergyOrb`（继承 BaseMod `CustomEnergyOrb`）
> 资产：`src/main/resources/fangaoResources/images/char/mainChar/orb/`
> 生成脚本：`python scripts/gen_energy_orb_assets.py`

## 一、两套球体设计

| 状态 | 主题 | 视觉语言 | 旋转节奏 |
|---|---|---|---|
| **理性** | 构图仪 / 十二刻度 | 深群青球体（#22407A → #09142E），金色同心刻度环、黄金螺旋、罗盘三角、悬浮刻度节点；外圈 12 道主刻度对应号数 1–12 | 低速、方向交错：`-14 / 10 / -18 / 15 / 22` 度/秒 |
| **狂热** | 梵高式旋涡厚涂 | 深赭红底，朱红/赭红厚涂笔触打底；4 层旋转：赤红旋涡臂、铬黄火焰笔触、群青/翠绿互补弧、飞溅金色火星；外圈为厚涂颜料镶边 + 四向铬黄厚点 | 高速、躁动：`-42 / 50 / -66 / 46 / -84` 度/秒 |

两套球体均包含：

- 5 张 128×128 旋转层（`layer1` 为不透明球体底，`layer2–5` 为透明叠加层）
- 1 张 128×128 静止外框（`layer6`）
- 无能量（0 费）时使用 `layer1d–5d` + `layer6d` 的暗淡版本
- `vfx.png`（256×256）：获得能量时的加色闪光
- `transition_flash.png`（256×256）：状态切换时的金/蓝放射闪光环

## 二、切换逻辑

- `updateOrb()` 每帧读取 `VincentState.isFrenzy()`。
- 状态混合量 `stateBlend` 以 0.85 秒线性逼近目标（0 理性 / 1 狂热），渲染时用 smoothstep 缓动。
- 渲染采用「理性全层打底 → 狂热层按混合量叠加」，得到干净的交叉溶解，不会发灰或露背景。
- 状态变化瞬间触发一次 0.7 秒放射闪光环（加色混合，旋转外扩）。
- 狂热态附加约 ±2.2% 的轻微呼吸脉动；过渡时狂热层转速从 45% 提升到 100%，理性层转速略降。
- 能量数字字体：理性用 `FontHelper.energyNumFontBlue`，狂热用 `FontHelper.energyNumFontRed`。
- 能量有无按原版逻辑立即切换（`enabled` 参数），切换动效由 `EnergyPanel` 原版逻辑负责。

## 三、预览

- `art/energy_orb/preview_states.png`：理性/狂热 有能量/无能量 + 过渡 4 帧
- `art/energy_orb/preview_layers.png`：两套各 6 层拆解
- `art/energy_orb/preview_vfx.png`：获得能量 VFX 与切换闪光环
- `art/energy_orb/orb_preview.gif`：循环动画（理性 → 狂热 → 理性）
