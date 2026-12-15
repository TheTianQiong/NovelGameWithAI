# 世界包格式（World Pack v1）

世界包是一个普通 JSON 文件。客户端只认识通用字段，不写死任何题材；导入新包即可变成另一个游戏。

内置示例：

- `worldpacks/cyber-2187.json` — 赛博纪元 · 意识囚笼
- `worldpacks/xianxia-qingming.json` — 青冥问道

## 1. 最小可用示例

```json
{
  "schema": 1,
  "id": "my-world",
  "name": "我的世界",
  "author": "你",
  "genre": "自定义",
  "tagline": "一句话介绍",
  "theme": { "bg": "#0B0E13", "accent": "#4A7C8E", "accentBright": "#7FE0D4" },
  "rules": [
    "每回合只推进一个事件，然后等待玩家行动。",
    "不替玩家做决定；重大事件只以选项出现。",
    "世界残酷，死亡不可逆，不暗中放水。"
  ],
  "opening": {
    "time": "第一日",
    "scene": "未知之地",
    "narr": "你在陌生的地方醒来。",
    "options": [
      { "kind": "safe", "text": "观察四周" },
      { "kind": "risk", "text": "深入废墟" }
    ]
  },
  "creation": {
    "origins": [ { "id": "o1", "name": "流浪者", "desc": "无依无靠。", "mods": { "luk": 1 } } ],
    "paths": [ { "id": "p1", "name": "活下去", "desc": "别死。", "goal": "活过第一个冬天。" } ],
    "talents": [ { "id": "t1", "name": "夜眼", "desc": "黑暗中看得清。", "mods": { "int": 1 } } ]
  },
  "stats": [
    { "key": "hp", "label": "生命", "start": 100, "max": 100, "color": "#C05F55", "fatalAtZero": true }
  ],
  "attributes": [
    { "key": "str", "label": "力量" },
    { "key": "agi", "label": "敏捷" },
    { "key": "int", "label": "智力" },
    { "key": "wil", "label": "意志" },
    { "key": "cha", "label": "魅力" },
    { "key": "luk", "label": "幸运" }
  ],
  "resources": [
    { "key": "gold", "label": "金币", "start": 0, "color": "#C9A45C", "allowNegative": true }
  ]
}
```

客户端会为缺省字段填默认值，但建议显式写全。

## 2. 顶层字段

| 字段 | 类型 | 说明 |
|---|---|---|
| `schema` | Int | 当前为 `1` |
| `id` | String | 唯一标识；保存时用于文件名 |
| `name` | String | 显示名 |
| `subtitle` | String | 副标题 |
| `author` | String | 作者，会显示在创角与系统提示词 |
| `version` | String | 版本号 |
| `genre` | String | 题材标签 |
| `tagline` | String | 一句话卖点 |
| `theme` | Object | 配色，见第 3 节 |
| `rules` | String[] | 硬性叙事规则，进入系统提示词 |
| `mainlines` | MainlineDef[] | 可选主线参考，见第 8.1 节 |
| `mainlineDeviation` | Int | 主线默认偏离度 0~100，默认 30 |
| `sublineDeviation` | Int | 支线/自由探索偏离度 0~100，默认 40 |
| `opening` | Object? | 本地开场，见第 5 节 |
| `openingScenes` | String[] | 备用开场素材（预留） |
| `creation` | Object | 创角配置，见第 4 节 |
| `stats` | StatDef[] | 生命/能量/理智等状态条 |
| `attributes` | AttrDef[] | 六维或自定义属性 |
| `resources` | ResourceDef[] | 货币、声望、通缉度等 |
| `conditions` | String[] | 异常状态参考表 |
| `startingItems` | String[] | 初始物品 |
| `commands` | QuickAction[] | 游戏内快捷指令 |
| `npcs` | NpcDef[] | 可攻略/重要 NPC |
| `places` | PlaceDef[] | 地点与危险等级 |
| `lore` | LoreDef[] | 关键词世界书 |
| `endings` | String[] | 可能的结局（进入系统提示词） |
| `statusHint` | String | 状态卡底部提示 |

## 3. 主题

```json
"theme": {
  "bg": "#080B11",
  "panel": "#0D1117",
  "panelAlt": "#101823",
  "accent": "#4A7C8E",
  "accentBright": "#7FE0D4",
  "text": "#C8D6DC",
  "muted": "#7A8A92",
  "border": "#22323F",
  "danger": "#C05F55",
  "gold": "#C9A45C",
  "pink": "#D88FA5",
  "purple": "#8B6FA8",
  "green": "#8FBFA0",
  "blue": "#7FA8C9"
}
```

支持 `#RRGGBB` 与 `#AARRGGBB`。缺省值是一套深色霓虹配色。

## 4. 创角配置

```json
"creation": {
  "genders": ["男", "女", "自定义"],
  "ageMin": 16,
  "ageMax": 60,
  "ageDefault": 24,
  "statBudget": 60,
  "statMin": 1,
  "statMax": 15,
  "talentPoints": 5,
  "budgetHint": "六维总和 60 点，单项 1~15。",
  "freeBackground": true,
  "origins": [...],
  "paths": [...],
  "talents": [...]
}
```

- `statBudget` 是**六维总和**（包含每项的基础 1 点），不是可加点数。
- 客户端初始把每项设为 `statMin`，剩余点数 = `statBudget - 当前总和`。
- `talentPoints` 是天赋点预算；天赋 `cost` 之和不能超过它。
- `freeBackground` 控制是否显示“自定义背景”输入框。

### 出身

```json
{
  "id": "slum-orphan",
  "name": "贫民窟孤儿",
  "desc": "街头智慧，无依无靠。",
  "mods": { "luk": 2 },
  "items": ["旧手电"]
}
```

### 道途

```json
{
  "id": "overthrow",
  "name": "推翻公司",
  "desc": "把枪口对准荒坂塔。",
  "goal": "积累力量，最终攻入荒坂塔。"
}
```

`goal` 会写入状态并进入系统提示词。

### 天赋

```json
{
  "id": "nerve",
  "name": "神经强韧",
  "desc": "神经负荷上限 +30",
  "cost": 1,
  "mods": { "max.neuro": 30 }
}
```

`cost` 可为 0（负面天赋）；客户端按 `coerceAtLeast(0)` 计算。

## 5. 开场

```json
"opening": {
  "time": "纪元2187 · 春 · 第一周 · 雨夜",
  "scene": "新东京 · 下城区 · 第七街",
  "narr": "酸雨把霓虹泡成一摊摊碎光……",
  "options": [
    { "kind": "safe", "text": "钻进黑市后巷", "prompt": "我钻进黑市后巷，试图甩开他们。" },
    { "kind": "risk", "text": "翻上防火梯" }
  ],
  "prompt": "开场提示：玩家被铁蛇打手堵住。"
}
```

- `narr` 建议 2~4 句，客户端直接显示，不消耗 Token。
- `options` 的 `prompt` 可选；没有时直接把 `text` 作为玩家行动发送。
- `prompt` 会作为开场提示进入系统提示词（预留能力）。
- 没有 `opening` 时，进入游戏会自动调用 AI 生成开场。

## 6. 数值定义

### 状态

```json
{
  "key": "hp",
  "label": "生命",
  "start": 100,
  "max": 100,
  "color": "#C05F55",
  "bar": true,
  "fatalAtZero": true,
  "highIsBad": false,
  "unit": ""
}
```

| 字段 | 说明 |
|---|---|
| `fatalAtZero` | 归零即死亡/崩溃 |
| `highIsBad` | 越高越危险；≥80% 自动加“过载”，≥95% 自动加“失控” |
| `bar` | 是否显示为进度条 |

### 属性

```json
{ "key": "str", "label": "力量", "start": 1, "max": 20 }
```

属性默认参与 60 点分配；`start` 通常为 1。

### 资源

```json
{
  "key": "credits",
  "label": "信用点",
  "start": 500,
  "color": "#C9A45C",
  "allowNegative": true,
  "min": -99999,
  "max": 9999999
}
```

`allowNegative` 为 true 时允许负债。

## 7. 修正值（mods）

出身、天赋的 `mods` 是 `键 -> 整数`：

```json
"mods": { "str": 2, "credits": 200, "max.hp": -20, "max.neuro": 30 }
```

- 普通键：直接加到当前值，随后夹取。
- `max.<key>`：加到该状态的上限。例如 `max.neuro: 30`。
- 修正只在创角时结算一次。

## 8. NPC

```json
{
  "id": "kai",
  "name": "凯",
  "role": "自由佣兵",
  "desc": "28岁，喜烈酒与真心；忌惮背叛胜过死亡。",
  "likes": "并肩作战、以命相交",
  "startFavor": 0,
  "faction": "佣兵",
  "personality": "重义气、直率、嗜酒，最恨背叛",
  "background": "退伍后做自由佣兵，欠过铁蛇人情。",
  "storyline": "被追债 → 与玩家并肩 → 在终局前选择立场",
  "deviation": 40
}
```

- 好感范围 0~120。
- 客户端关系面板会显示所有 NPC；`startFavor` 非 0 时初始化。
- `desc` 与 `likes` 会进入系统提示词，建议每条 ≤40 字。
- `personality`（性格，≤40 字）、`background`（背景，≤80 字）、`storyline`（个人故事线，≤120 字）会进入系统提示词，帮助 AI 保持主要配角的人设与个人故事线一致。
- `deviation` 是该角色故事线的偏离度 0~100，默认 40。0~20 严格按设定，21~50 适度发挥，51~80 可新增支线与关系变化，81~100 可大幅改写；无论偏离度如何，都应保留人物核心性格。

## 8.1 主线参考与偏离度

```json
"mainlineDeviation": 30,
"sublineDeviation": 40,
"mainlines": [
  {
    "id": "overthrow",
    "title": "推翻公司",
    "summary": "追查意识上传计划，最终攻入荒坂塔。",
    "stages": ["在底层站稳脚跟", "拿到关键证据", "集结盟友", "最终抉择"],
    "deviation": 30,
    "note": "适合道途：推翻公司"
  }
]
```

- `mainlines` 是可选的主线骨架，最多 5 条进入系统提示词；每条可写 `id`、`title`、`summary`、`stages`、`deviation`、`note`。
- 主线偏离度表示 AI 可以在多大程度上偏离主线：0~20 严格遵守，21~50 可补充合理变数，51~80 可引入支线与意外但保留主线方向，81~100 可大幅改写。条目未写 `deviation` 时用世界包的 `mainlineDeviation`。
- `sublineDeviation` 控制支线复杂度：数值越低，AI 越倾向收束支线；数值越高，越允许支线分化。提示词会要求支线服务于主线/人物/探索，并避免“支线无限诱导新支线”。
- 偏离度过高时主线约束会变弱；想让 AI 紧跟主线，建议主线偏离度设为 20~35、支线偏离度设为 20~40。

## 9. 地点与危险等级

```json
{ "id": "upper", "name": "上城区", "level": "Lv15-30", "desc": "企业总部。", "danger": 5 }
```

`danger` 为 1~5，地图面板用五格红条显示。

## 10. 世界书（lore）

```json
{
  "keys": ["荒坂", "荒坂塔", "公司"],
  "text": "荒坂是军工与安保巨头，总部位于上城区，Lv15以下强闯基本必死。"
}
```

- 只有当玩家行动、最近两回合叙事、当前地点或异常状态命中 `keys` 时，该条才会被注入上下文。
- 每回合最多注入 3 条，每条截断到 300 字。
- 这是控制 Token 的关键：把详细设定放这里，把硬规则放 `rules`。

## 11. 快捷指令

```json
{ "label": "面板", "action": "local:status" }
{ "label": "行动", "action": "say", "prefill": "我想看看有什么委托可接。" }
```

本地动作：

| action | 效果 |
|---|---|
| `local:status` | 状态与关系 |
| `local:inventory` | 背包 |
| `local:relations` | 关系 |
| `local:map` | 地图 |
| `local:saves` | 存档 |
| `local:help` | 帮助 |
| `local:settings` | 设置 |

叙事动作：`action` 为 `say`（或任意非 local 字符串），点击后把 `prefill` 填入输入框，玩家确认后发送。

## 12. 校验规则

导入 / 保存时会检查：

- `id`、`name` 非空。
- 状态、属性、资源之间 key 不重复。
- 没有状态、属性、出身、开场、规则时给出警告（不影响导入）。
- JSON 必须可解析。

## 13. 为省 Token 而写作

1. `rules` 控制在 8~12 条、每条 ≤60 字。重复表达只会增加每回合固定成本。
2. 详细世界观放进 `lore`，用 2~5 个关键词触发。
3. NPC 描述只写“性格 + 喜好 + 忌讳”，不写小传。
4. 地点只写一句功能描述与危险等级。
5. 不要在世界包里写“输出格式”“状态卡模板”——客户端已经处理。
6. 数值键控制在 3 个状态 + 6 个属性 + 3 个资源以内；键越多，系统提示词越长。
7. `opening.narr` 可以写得有氛围，因为它只发送一次（系统提示词），本地也直接显示。

## 14. 多题材示例

### 修仙

状态：气血 / 灵力 / 道心；属性：根骨 / 悟性 / 神识 / 心境 / 气运 / 容貌；资源：灵石 / 声望 / 因果。见 `worldpacks/xianxia-qingming.json`。

### 克苏鲁

状态：生命 / 理智 / 灵感；资源：线索 / san 值；`highIsBad` 可用于理智；地点危险等级对应“窥视深渊的程度”。

### 宫斗

状态：体魄 / 恩宠 / 心计；资源：银两 / 声望 / 嫌疑；NPC 好感替换为“信任/敌意”语义即可，字段结构不变。

### 悬疑

状态：体力 / 理智 / 警觉；资源：线索点；`lore` 用来存放案件线索，关键词命中才注入，避免一次性剧透。

## 15. 导入方式

- 游戏内「世界包 · 导入 JSON」粘贴；
- 「新建世界包」使用模板；
- 或直接把 JSON 放到 `composeApp/src/commonMain/kotlin/.../BundledPacks.kt` 重新编译（内置包）；
- `worldpacks/` 下的文件可用于版本管理与分享。

## 16. 加密导出与受保护世界包

在世界包列表点「导出」时，可以选择：

- **明文 JSON**：继续作为普通世界包编辑、分享、纳入 Git。
- **加密后复制**：生成 `xujie-sealed-pack` 封装。正文使用 ChaCha20 加密，附 HMAC-SHA256 校验；本地文件、云同步与整包导出都只保存这份密文。id、名称、作者等公开元信息仍在封装外层，用于列表展示。

接收者导入加密包后可以正常创建角色和游玩，但应用内不会提供编辑、查看或再次导出明文的入口。作者必须自己保留原始明文 JSON：一旦只留下加密包，作者也无法在应用内继续修改。

加密属于客户端封装，用于防止普通用户直接读取或改写源文件，不是不可逆的 DRM；专门逆向客户端仍可能恢复内容。请不要把真正的机密信息放进世界包。
