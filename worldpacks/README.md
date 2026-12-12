# 世界包示例

这里放的是与 `composeApp/src/commonMain/kotlin/com/novelgame/ai/data/BundledPacks.kt` 同步的 JSON 版本，方便阅读、修改、分享和导入。

- `cyber-2187.json` — 赛博纪元 · 意识囚笼
- `xianxia-qingming.json` — 青冥问道

## 使用方式

1. 打开游戏 →「世界包」→「导入 JSON」；
2. 粘贴文件内容；
3. 保存后立即出现在世界包列表，可直接开新游戏。

也可以编辑后替换 `BundledPacks.kt` 中的原始字符串并重新编译，作为内置世界包。

## 修改建议

- 保持 `rules` 精炼（8~12 条），它会进入每次请求的系统提示词。
- 详细设定放进 `lore`，用关键词触发，避免每回合重发。
- 数值键不要太多；3 个状态 + 6 个属性 + 3 个资源足够大多数题材。
- 改完先「结构校验」；客户端会检查重复 key 与必填字段。

完整字段说明见 [`docs/WORLDPACK.md`](../docs/WORLDPACK.md)。
