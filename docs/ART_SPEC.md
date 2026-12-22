# 文森特卡图美术规范 V2（梵高后印象派）

> 适用：普通牌卡图（初始 / 切换 / 衍生 / 常规牌；著作牌暂不补卡图）。
> 出图流程：ComfyUI `127.0.0.1:8188`，**统一使用 MOSS-Image**。
> 2026-12-21 调整：放弃 Krea-2 路线，普通牌全部用 MOSS 出图，保证梵高笔触与观感统一。
> 产出记录：普通牌 73 个唯一图（76 个卡图文件）已全部完成并部署；提示词见 `art/card_prompts.tsv`，批量脚本 `scripts/gen_card_art_batch.py`，裁切脚本 `scripts/apply_card_art.py`，检查拼图 `art/card_assets/previews/card_art_sheet_1..4.png`。

## 一、风格定位

**梵高式后印象派油画：笔触本身构成形体与运动，不是贴在形体表面的质感。**

三句必须同时成立：

1. **短而厚的方向性笔触**（comma-like dabs、rhythmic hatching、重堆颜料 ridge），不是光滑旋涡、不是水彩晕染。
2. **梵高的调色盘**：群青 / 钴蓝 + 铬黄 / 亮橙 + 翠绿 / 赭石（不是只有红黄蓝三原色）。
3. **深色轮廓线** + 略微躁动不安的情绪张力；画面是一笔一笔「长」出来的。

## 二、硬性规范

| 维度 | 要求 |
|---|---|
| **笔触** | 短、厚、方向性、节奏化；厚涂堆积与明显画布肌理；**笔触构成主体形体** |
| **色彩** | 群青/钴蓝、铬黄、亮橙、翠绿、赭石，强互补对比；饱和、有情绪 |
| **构图** | 主体居中、占满画面、可读；有冲击力；避免纯抽象 |
| **轮廓** | 主体有清晰可辨的剪影与深色勾线；250×190 下仍能认出 |
| **质感** | 传统手绘油画（alla prima、visible canvas weave），不是数字平滑渐变 |
| **画幅** | 4:3（1024×768），满幅到边、不留白纸边 |

## 三、禁止倾向（负向必带）

- 摄影写实、3D 渲染、通用奇幻概念图
- **水彩晕染**（watercolor aesthetics）——V1 的水彩版已废弃
- 平滑数字喷枪、平滑渐变
- 动漫 / 卡通（anime、cartoon）
- 规整矢量图形、干净图标、UI 元素
- 红印章 / 中文落款（Krea-2 与部分模型会自作主张加）
- 白纸边、大片空白
- 模糊主体、纯抽象

## 四、固定提示词模板（实测有效）

**正向结构**：

```
[主体与动作：一句可命名的画面].
Post-Impressionist oil painting in the manner of Vincent van Gogh:
short thick directional impasto strokes, comma-like dabs and rhythmic hatching,
turbulent swirling brushwork, confident dark contour outlines, visible canvas weave and heavy paint ridges.
Palette of ultramarine and cobalt blue, chrome yellow, vivid orange, viridian green and burnt sienna,
with intense complementary contrast and emotionally charged color.
Hand-painted alla prima oil on canvas, expressive, slightly restless energy,
unmistakably Van Gogh's brush language.
The brushstrokes build the form itself.
Clear readable silhouette, subject centered filling the frame, readable at small card size.
4:3 landscape composition, full bleed artwork, painted edge to edge.
```

**负向（通用）**：

```
photorealism, 3D rendering, generic fantasy concept art, watercolor aesthetics,
clean vector graphics, sterile geometric designs, smooth digital airbrushing,
anime, cartoon, smooth gradients, blurry subject, pure abstract,
text, letters, logo, watermark, frame, border,
red seal, red stamp, chinese seal, artist signature,
paper margin, blank white area
```

> 纯物件卡追加：`human figure, person, character portrait`（否则模型会自己加农夫/戴草帽的人）。
> 允许人物剪影的牌（如《粗笔打击》可接受挥笔人形）可不加。

## 五、调用命令（实测参数）

**主用 MOSS**：

```bash
cd E:/ComfyUI
python moss_gen.py --prompt "<正向>" --negative "<负向>" \
  --size 1024x768 --seed 20261221 --prefix "fangao-vg/moss_<牌名>"
```

**备选 Krea-2（`--lora-strength 0.5`）**：

```bash
python krea_gen.py --prompt "<正向> avoid: <负向>" \
  --size 1024x768 --seed 20261221 --lora-strength 0.5 \
  --prefix "fangao-vg/krea_<牌名>"
```

### 实测对比（2026-12-21，同题《粗笔打击》）

| 模型 / 参数 | 用时 | 梵高相似度 | 主体 |
|---|---|---|---|
| **MOSS-Image** | ~72s | **最高**：农夫草帽 + 麦田 + 丝柏 + 旋涡天空 + 大红弧线，直接是《播种者》语言 | 极强，人物挥笔清楚 |
| Krea-2 LoRA 0.5 | ~66s | 中高：戴帽人形挥笔 + 红弧 + 蓝黄底 | 剪影清楚，但更像普通表现主义 |
| Krea-2 LoRA 0.8 | ~66s | 中：人物发糊，红弧吃主体 | 偏弱 |
| Z-Image | ~42s | 高但**跑题**：直接画成《星月夜》复制品，画笔和红弧变小 | 不适合作为通用卡图 |

**技术结论**：

| 项 | 结论 |
|---|---|
| 主模型 | **MOSS-Image** 的梵高味最正（短厚笔触 + 麦田/丝柏/星空母题自然带出） |
| 次选 | **Krea-2 LoRA 0.5**，速度略快、构图更可控，适合需要精确主体时 |
| 提示词顺序 | 「主体一句」必须在最前；风格词在后 |
| 必加负向 | `red seal, red stamp, chinese seal, artist signature, paper margin, blank white area` |
| 必加正向 | `clear readable silhouette`、`subject centered filling the frame`、`painted edge to edge` |
| 分辨率 | `1024x768`（4:3），统一缩 250×190 + 另存 500×380 |
| 单张耗时 | MOSS ~70s、Krea-2 0.5 ~65s、Z-Image ~40s |

### 模型分派规则（2026-12-21 定）

- **MOSS-Image**：有明确物件 / 场景的牌（约 55–60 张）。
- ~~Krea-2 LoRA 0.5~~：2026-12-21 用户决定放弃，全部改用 MOSS。
- 抽象 / 几何 / 屏障类牌改用具体物件化的 MOSS 提示词（如「可折叠屏风屏障」「同心圆环」）确保主体明确。
- 著作牌：按用户要求暂不生成卡图；批量清单只包含普通牌。

### 已知问题

- MOSS 会自动给画面加人（麦田农夫/草帽人）：纯物件牌需负向 `human figure, person`；若仍出现，改用 Krea-2 0.5。
- MOSS 会把风景母题（麦田、丝柏、星空）直接搬进画面：这既是「像梵高」的来源，也是 `纯防御/抽象几何` 类牌要压住的地方，建议此类牌改用 Krea-2 0.5 或强化主体描述。
- Krea-2 0.5 的梵高味依赖提示词里的 `Van Gogh` 与调色盘词，去掉会退化为普通油画。

## 六、著作牌额外约束

著作牌要保留梵高原作的辨识度（构图母题、主色调），在规范之上追加：

```
Faithful to the original composition and palette of {原画名},
reinterpreted in Van Gogh's expressive brush language.
Recognizable original layout, clear architectural forms.
```

且笔触强度可适当减弱（避免旋涡把原作结构吃掉）。

## 七、验收清单

- [ ] 缩到 250×190 仍能一眼认出主体
- [ ] 短厚方向性笔触 + 深色勾线在场（不是平滑渐变、不是水彩）
- [ ] 调色盘是梵高系（蓝黄橙绿赭石），不是仅三原色平涂
- [ ] 没有红印章、没有白边、没有文字
- [ ] 不是魔法阵、不是矢量图标、不是摄影、不是动漫
- [ ] 著作牌能看出对应原作的构图母题
