package com.novelgame.ai.data

import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.util.AppJson

/**
 * 内置世界包。它们只是普通 JSON，导入/导出/编辑走同一套 WorldPack 模型，
 * 因此新增题材不需要改客户端代码。
 */
object BundledPacks {

    fun all(): List<WorldPack> = listOfNotNull(
        runCatching { AppJson.decodeFromString<WorldPack>(CYBER) }.getOrNull(),
        runCatching { AppJson.decodeFromString<WorldPack>(XIANXIA) }.getOrNull(),
    )

    private val CYBER = """
{
  "schema": 1,
  "id": "cyber-2187",
  "name": "赛博纪元 · 意识囚笼",
  "subtitle": "新东京 2187",
  "author": "叙界示例世界",
  "version": "1.0",
  "genre": "赛博朋克",
  "tagline": "企业即法律，义体会反噬，死人不会复活",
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
  },
  "rules": [
    "纪元2187年，新东京。企业取代政府，义体改造普及，神经负荷会反噬。玩家只是底层觉醒者，没有主角光环。",
    "等级压制是铁律：同级可战；高5级正面几乎必败；高10级强行挑衅基本当场死亡。战前必须在 x 中给出敌情与胜算提示。",
    "公司安保、黑帮、黑客反追踪都会真的杀人。生命归零就是重伤或死亡，死亡不可逆，不得暗中放水续命。",
    "神经负荷越高越危险，超过80%出现幻听与黑客惩罚，95%以上失控。义体越多，负荷上限越低。",
    "通缉度会招来警察与公司安保；声望影响接委托资格、组织地位与他人态度。行善积声望，滥杀积通缉。",
    "地图分危险等级。Lv3闯入上城区或荒坂总部基本必死；越级出行前必须提示，提醒后仍执意则后果自负。",
    "全性向：任何感情线都不因玩家性别受限；也可发展纯友谊、搭档、宿敌、主仆。亲密尺度随玩家推进，不强行展开。",
    "主要成长路径：接委托、黑客入侵、黑市交易、义体改造、组织晋升、探索废土与数据空间。",
    "每回合只推进一周内的一个事件节点，重大抉择必须交给玩家。",
    "结局包括：推翻公司、独善其身、地下之王、守护所爱、赛博精神病、陨落、轮回。"
  ],
  "opening": {
    "time": "纪元2187 · 春 · 第一周 · 雨夜",
    "scene": "新东京 · 下城区 · 第七街",
    "narr": "酸雨把霓虹泡成一摊摊碎光。你蹲在第七街的屋檐下，义体接口隐隐发烫——三天前接的那单活，雇主死了，尾款没结，铁蛇的人却认定钱在你身上。巷口传来金属靴踩水的声响。",
    "options": [
      {
        "kind": "safe",
        "text": "钻进黑市后巷甩开他们"
      },
      {
        "kind": "risk",
        "text": "翻上防火梯，从屋顶绕走"
      },
      {
        "kind": "relation",
        "text": "报出凯的名字，赌他们卖他面子"
      },
      {
        "kind": "chance",
        "text": "躲进维克多的义体诊所"
      }
    ],
    "prompt": "开场：玩家在第七街被铁蛇打手堵住。"
  },
  "creation": {
    "genders": [
      "男",
      "女",
      "义体无性别",
      "自定义"
    ],
    "ageMin": 16,
    "ageMax": 60,
    "ageDefault": 27,
    "statBudget": 60,
    "statMin": 1,
    "statMax": 15,
    "talentPoints": 5,
    "budgetHint": "六维总和 60 点，单项 1~15。出身与天赋修正后生效。",
    "origins": [
      {
        "id": "slum-orphan",
        "name": "贫民窟孤儿",
        "desc": "街头智慧，无依无靠。",
        "mods": {
          "luk": 2
        }
      },
      {
        "id": "corp-castoff",
        "name": "公司弃子",
        "desc": "了解公司内幕，被前同事追捕。",
        "mods": {
          "int": 2,
          "heat": 5
        }
      },
      {
        "id": "veteran",
        "name": "退伍老兵",
        "desc": "军用义体经验，有旧战友人脉。",
        "mods": {
          "str": 2
        },
        "items": [
          "旧式手枪"
        ]
      },
      {
        "id": "gang-child",
        "name": "黑帮子弟",
        "desc": "铁蛇帮有人，但被警方盯上。",
        "mods": {
          "rep": 20,
          "heat": 5
        }
      },
      {
        "id": "hacker-apprentice",
        "name": "黑客学徒",
        "desc": "有一台改装终端。",
        "mods": {
          "int": 1,
          "luk": 1
        },
        "items": [
          "改装终端"
        ]
      },
      {
        "id": "ripperdoc-apprentice",
        "name": "义体医生学徒",
        "desc": "懂维修，随身带医疗包。",
        "mods": {
          "int": 1
        },
        "items": [
          "医疗包x2"
        ]
      },
      {
        "id": "nomad-heir",
        "name": "流浪者后代",
        "desc": "熟悉废土，有改装车。",
        "mods": {
          "agi": 2
        },
        "items": [
          "改装摩托"
        ]
      },
      {
        "id": "street-artist",
        "name": "街头艺人",
        "desc": "三教九流皆识，手头略宽裕。",
        "mods": {
          "cha": 3,
          "credits": 200
        }
      },
      {
        "id": "lab-escapee",
        "name": "实验室逃逸体",
        "desc": "身上有神秘实验痕迹，被追捕。",
        "mods": {
          "wil": 2,
          "heat": 15
        }
      },
      {
        "id": "awakened-heir",
        "name": "觉醒者后裔",
        "desc": "父母是传奇觉醒者，继承一件传家义体。",
        "mods": {
          "luk": 3
        },
        "items": [
          "传家义体·未知型号"
        ]
      }
    ],
    "paths": [
      {
        "id": "overthrow",
        "name": "推翻公司",
        "desc": "把枪口对准荒坂塔。",
        "goal": "积累力量与人脉，最终攻入荒坂塔，揭露意识上传计划。"
      },
      {
        "id": "survive",
        "name": "独善其身",
        "desc": "在乱世里护住自己的一亩三分地。",
        "goal": "守住安全屋与亲友，活到主线结束。"
      },
      {
        "id": "underworld",
        "name": "称霸地下",
        "desc": "从佣兵爬到地下王座。",
        "goal": "控制黑市与情报网，成为新东京地下之王。"
      },
      {
        "id": "guard",
        "name": "守护所爱",
        "desc": "为一个人对抗整座城市。",
        "goal": "守护一个重要的人，直到最后一刻。"
      },
      {
        "id": "truth",
        "name": "寻找真相",
        "desc": "追查自己的过去。",
        "goal": "查清自己的过去与意识上传计划的真相。"
      },
      {
        "id": "drift",
        "name": "随心所欲",
        "desc": "自由佣兵，接单过日子。",
        "goal": "自由接委托，在霓虹与废土间漂泊。"
      }
    ],
    "talents": [
      {
        "id": "eidetic",
        "name": "过目不忘",
        "desc": "智力 +3",
        "mods": {
          "int": 3
        }
      },
      {
        "id": "lightfoot",
        "name": "身轻如燕",
        "desc": "敏捷 +3",
        "mods": {
          "agi": 3
        }
      },
      {
        "id": "ironwill",
        "name": "天生意志",
        "desc": "意志 +3",
        "mods": {
          "wil": 3
        }
      },
      {
        "id": "lucky",
        "name": "气运加身",
        "desc": "幸运 +3",
        "mods": {
          "luk": 3
        }
      },
      {
        "id": "social",
        "name": "社交达人",
        "desc": "魅力 +3",
        "mods": {
          "cha": 3
        }
      },
      {
        "id": "nerve",
        "name": "神经强韧",
        "desc": "神经负荷上限 +30",
        "mods": {
          "max.neuro": 30
        }
      },
      {
        "id": "chrome-affinity",
        "name": "义体亲和",
        "desc": "义体耐久 +20%，改造失败率降低。",
        "mods": {}
      },
      {
        "id": "hack-born",
        "name": "黑客天赋",
        "desc": "智力 +2，黑客判定更易成功。",
        "mods": {
          "int": 2
        }
      },
      {
        "id": "streetwise",
        "name": "街头智慧",
        "desc": "幸运 +1，黑市价格更低。",
        "mods": {
          "luk": 1
        }
      },
      {
        "id": "frail",
        "name": "体弱多病",
        "desc": "生命上限 -20，换取更多自由点数（不推荐）。",
        "cost": 0,
        "mods": {
          "hp": -20,
          "max.hp": -20
        }
      }
    ]
  },
  "stats": [
    {
      "key": "hp",
      "label": "生命",
      "start": 100,
      "max": 100,
      "color": "#C05F55",
      "fatalAtZero": true
    },
    {
      "key": "energy",
      "label": "能量",
      "start": 100,
      "max": 100,
      "color": "#5E8FAE",
      "fatalAtZero": false
    },
    {
      "key": "neuro",
      "label": "神经负荷",
      "start": 15,
      "max": 100,
      "color": "#7FA8C9",
      "highIsBad": true,
      "fatalAtZero": true
    }
  ],
  "attributes": [
    {
      "key": "str",
      "label": "力量"
    },
    {
      "key": "agi",
      "label": "敏捷"
    },
    {
      "key": "int",
      "label": "智力"
    },
    {
      "key": "wil",
      "label": "意志"
    },
    {
      "key": "cha",
      "label": "魅力"
    },
    {
      "key": "luk",
      "label": "幸运"
    }
  ],
  "resources": [
    {
      "key": "credits",
      "label": "信用点",
      "start": 500,
      "color": "#C9A45C",
      "allowNegative": true,
      "min": -99999,
      "max": 9999999
    },
    {
      "key": "rep",
      "label": "声望",
      "start": 0,
      "color": "#6BA38E",
      "allowNegative": true,
      "min": -100,
      "max": 999
    },
    {
      "key": "heat",
      "label": "通缉度",
      "start": 0,
      "color": "#C05F55",
      "min": 0,
      "max": 100
    }
  ],
  "conditions": [
    "轻伤",
    "重伤",
    "垂死",
    "神经过载",
    "赛博精神病",
    "中毒",
    "病毒入侵",
    "断肢",
    "义体故障"
  ],
  "startingItems": [
    "医疗包x2",
    "能量电池x1",
    "旧式手枪"
  ],
  "commands": [
    {
      "label": "面板",
      "action": "local:status"
    },
    {
      "label": "行动",
      "action": "say",
      "prefill": "我想看看有什么委托可接。"
    },
    {
      "label": "背包",
      "action": "local:inventory"
    },
    {
      "label": "关系",
      "action": "local:relations"
    },
    {
      "label": "地图",
      "action": "local:map"
    },
    {
      "label": "黑市",
      "action": "say",
      "prefill": "我去黑市看看有什么可买的。"
    },
    {
      "label": "黑客",
      "action": "say",
      "prefill": "我想接入附近的终端，查点情报。"
    },
    {
      "label": "存档",
      "action": "local:saves"
    },
    {
      "label": "帮助",
      "action": "local:help"
    }
  ],
  "places": [
    {
      "id": "lower",
      "name": "下城区",
      "level": "Lv1-5",
      "desc": "贫民窟、黑市、废弃工厂。",
      "danger": 1
    },
    {
      "id": "mid",
      "name": "中城区",
      "level": "Lv5-15",
      "desc": "商业街、公司分部、高级公寓。",
      "danger": 3
    },
    {
      "id": "upper",
      "name": "上城区",
      "level": "Lv15-30",
      "desc": "企业总部与富人区，安保密布。",
      "danger": 5
    },
    {
      "id": "waste",
      "name": "废土区",
      "level": "Lv10-25",
      "desc": "辐射荒原、废弃数据塔、流浪者车队。",
      "danger": 4
    },
    {
      "id": "dataspace",
      "name": "数据空间",
      "level": "Lv5-30",
      "desc": "黑客领域，神经负荷不足者强闯会烧脑。",
      "danger": 4
    },
    {
      "id": "arasaka",
      "name": "荒坂塔",
      "level": "极高危",
      "desc": "荒坂总部，城市权力的顶点。",
      "danger": 5
    },
    {
      "id": "ghost",
      "name": "幽灵据点",
      "level": "神秘",
      "desc": "地下黑客组织的藏身处。",
      "danger": 3
    },
    {
      "id": "oldnet",
      "name": "旧网遗迹",
      "level": "诡异",
      "desc": "旧时代网络的残骸，有流浪AI出没。",
      "danger": 5
    }
  ],
  "npcs": [
    {
      "id": "kai",
      "name": "凯",
      "role": "自由佣兵",
      "desc": "28岁，喜烈酒、改装枪与真心；忌惮背叛胜过死亡。",
      "likes": "并肩作战、以命相交",
      "faction": "佣兵",
      "personality": "重义气、直率、嗜酒，最恨背叛",
      "background": "退伍后做自由佣兵，欠过铁蛇人情，一直在还。",
      "storyline": "被铁蛇追债 → 与玩家并肩接单 → 在荒坂塔前决定站在哪一边",
      "deviation": 35
    },
    {
      "id": "zero",
      "name": "零",
      "role": "幽灵黑客",
      "desc": "24岁，喜数据、奇闻与算计；别在她面前说谎。",
      "likes": "陪她黑系统、共享情报",
      "faction": "幽灵",
      "personality": "冷静、好奇、爱算计，讨厌被欺骗",
      "background": "幽灵黑客成员，曾参与旧网实验，对意识上传计划知道得比她说得多。",
      "storyline": "试探玩家 → 共享情报 → 带玩家接触幽灵 → 在真相与组织之间抉择",
      "deviation": 40
    },
    {
      "id": "victor",
      "name": "维克多",
      "role": "义体医生",
      "desc": "45岁，话少重情，喜好茶与老式机械。",
      "likes": "尊重手艺、带稀有零件",
      "faction": "义体医生联盟",
      "personality": "话少、重情、守规矩，尊重手艺",
      "background": "前生物科技义体工程师，因拒绝参与军用项目流落下城区开诊所。",
      "storyline": "收留受伤的玩家 → 维修关键义体 → 被旧同事找上门 → 交出或销毁旧资料",
      "deviation": 30
    },
    {
      "id": "rin",
      "name": "凛",
      "role": "荒坂叛逃者",
      "desc": "26岁，喜清酒与旧书，警惕心极重。",
      "likes": "以诚相待、勿油嘴",
      "faction": "荒坂",
      "personality": "警惕、克制、外冷内热，不轻易相信人",
      "background": "荒坂内部叛逃者，带走了一部分意识上传计划的密钥。",
      "storyline": "被追杀 → 向玩家求助 → 建立脆弱信任 → 决定公开还是销毁密钥",
      "deviation": 40
    },
    {
      "id": "seven",
      "name": "阿七",
      "role": "仿生人",
      "desc": "外表少年，喜观察人类、收集数据与自由。",
      "likes": "教他世故、护他不被回收",
      "faction": "无",
      "personality": "天真、好奇、模仿人类，害怕被回收",
      "background": "实验型仿生人，编号七，拥有异常的学习与共情能力。",
      "storyline": "被玩家发现 → 学会人类情感 → 遭遇回收部队 → 选择逃跑、反抗或牺牲",
      "deviation": 45
    },
    {
      "id": "lina",
      "name": "莉娜",
      "role": "铁蛇干部",
      "desc": "30岁，喜信用点、刺激与新鲜事；冷酷外壳下怕寂寞。",
      "likes": "认真待她、勿当玩物",
      "faction": "铁蛇",
      "personality": "冷酷、现实、好胜，外壳下怕寂寞",
      "background": "铁蛇干部，靠狠劲爬到今天的位置，与帮内高层互相提防。",
      "storyline": "追债对峙 → 因利益暂时合作 → 帮内权力斗争 → 背叛铁蛇或接管铁蛇",
      "deviation": 40
    }
  ],
  "lore": [
    {
      "keys": [
        "荒坂",
        "荒坂塔",
        "公司"
      ],
      "text": "荒坂是军工与安保巨头，事实上的城市统治者。总部荒坂塔位于上城区，安保等级极高，Lv15以下强闯基本必死。"
    },
    {
      "keys": [
        "军用科技",
        "武器"
      ],
      "text": "军用科技垄断高端武器与军用义体，黑市上的军用货多半来路不明。"
    },
    {
      "keys": [
        "生物科技",
        "义体医生",
        "手术"
      ],
      "text": "生物科技掌握义体与医疗。街头义体医生收费更低，但手术失败可能感染病毒或造成永久神经损伤。"
    },
    {
      "keys": [
        "幽灵",
        "黑客组织"
      ],
      "text": "幽灵是地下黑客组织，试图揭露意识上传计划。他们不信任公司，也不轻易信任佣兵。"
    },
    {
      "keys": [
        "铁蛇",
        "黑帮",
        "欠款"
      ],
      "text": "铁蛇是新东京下城区的黑帮，放贷、收保护费、替公司做脏活。欠债不还会被追杀。"
    },
    {
      "keys": [
        "意识上传",
        "计划"
      ],
      "text": "意识上传：大企业秘密推进的绝密计划，传闻能把人的意识复制进网络。真相被层层封锁。"
    },
    {
      "keys": [
        "赛博精神病",
        "失控",
        "神经"
      ],
      "text": "神经负荷长期过高会导致赛博精神病：幻听、失控、攻击友方，最终意识崩溃。"
    },
    {
      "keys": [
        "义体",
        "改造",
        "负荷"
      ],
      "text": "义体分民用、军用、实验级、传说级。安装越多，神经负荷上限越低；实验级义体被各方觊觎。"
    },
    {
      "keys": [
        "黑市",
        "拍卖",
        "交易"
      ],
      "text": "黑市商会中立，买卖义体、情报与违禁品。拍卖会不定期举行，可以捡漏，也可以事后黑吃黑——但会涨通缉度。"
    },
    {
      "keys": [
        "安全屋",
        "住处"
      ],
      "text": "安全屋可升级防御与设施：黑客终端、医疗台、武器架、保险柜、警报系统。仇家可能找上门。"
    },
    {
      "keys": [
        "通缉",
        "警察",
        "追捕"
      ],
      "text": "通缉度越高，警察与公司安保越可能主动追捕；黑市价格上升，但部分地下势力反而更敬重你。"
    },
    {
      "keys": [
        "等级",
        "突破",
        "觉醒者",
        "佣兵"
      ],
      "text": "等级：Lv1-10觉醒者，11-20佣兵，21-30精英，31-40传奇，41-50神话。跨阶突破凶险，可能重伤、倒退甚至脑死亡。"
    },
    {
      "keys": [
        "数据空间",
        "入侵",
        "反追踪"
      ],
      "text": "数据空间是黑客领域。入侵失败会暴露地址，招来安保或敌方黑客；神经负荷越高，成功率越低。"
    },
    {
      "keys": [
        "废土",
        "流浪者",
        "辐射"
      ],
      "text": "废土区在城外，辐射、变异生物与流浪AI横行，深处有旧时代战争机器与实验义体。"
    },
    {
      "keys": [
        "轮回",
        "转世",
        "重开"
      ],
      "text": "死亡后可选择轮回重开，继承部分幸运、义体或记忆彩蛋，但世界会继续向前。"
    }
  ],
  "endings": [
    "推翻公司",
    "独善其身",
    "一代地下王",
    "守护之约",
    "赛博精神病",
    "陨落",
    "轮回"
  ],
  "statusHint": "神经负荷是倒计时：义体越多，上限越低。",
  "mainlineDeviation": 30,
  "sublineDeviation": 35,
  "mainlines": [
    {
      "id": "overthrow",
      "title": "推翻公司",
      "summary": "追查意识上传计划，积累人脉与力量，最终攻入荒坂塔。",
      "stages": [
        "在底层站稳脚跟，接触铁蛇与幽灵",
        "拿到荒坂意识上传计划的关键证据",
        "集结盟友，决定如何攻入荒坂塔",
        "面对荒坂核心与最终抉择"
      ],
      "deviation": 30,
      "note": "适合道途：推翻公司、寻找真相"
    },
    {
      "id": "survive",
      "title": "独善其身",
      "summary": "在乱世中守住安全屋、亲友与自己的生活。",
      "stages": [
        "解决铁蛇欠款与眼前追杀",
        "建立稳定收入与安全屋",
        "在各方势力夹缝中守住重要的人"
      ],
      "deviation": 45,
      "note": "适合道途：独善其身、守护所爱"
    },
    {
      "id": "underworld",
      "title": "称霸地下",
      "summary": "从佣兵一路爬到新东京地下王座。",
      "stages": [
        "接下第一单立威",
        "控制一条黑市渠道",
        "整合帮派与情报网",
        "成为地下之王或取而代之"
      ],
      "deviation": 40,
      "note": "适合道途：称霸地下"
    },
    {
      "id": "awakening",
      "title": "意识觉醒",
      "summary": "追查自身义体与旧网异常，揭开意识上传计划的真相。",
      "stages": [
        "发现记忆缺口与旧网低语",
        "找到零或幽灵组织",
        "潜入数据空间核心",
        "选择上传、摧毁或公开真相"
      ],
      "deviation": 35,
      "note": "适合道途：寻找真相"
    }
  ]
}
"""

    private val XIANXIA = """
{
  "schema": 1,
  "id": "xianxia-qingming",
  "name": "青冥问道",
  "subtitle": "仙路无情，人心有隙",
  "author": "叙界示例世界",
  "version": "1.0",
  "genre": "仙侠",
  "tagline": "长生路上，一步一劫",
  "theme": {
    "bg": "#0A0E0C",
    "panel": "#0E1512",
    "panelAlt": "#111A15",
    "accent": "#4F7A62",
    "accentBright": "#9FD8B4",
    "text": "#CFE0D4",
    "muted": "#7E9486",
    "border": "#24362B",
    "danger": "#B45B4E",
    "gold": "#C8A96A",
    "pink": "#D79AA8",
    "purple": "#8E7BB0",
    "green": "#8FBFA0",
    "blue": "#7FA8C9"
  },
  "rules": [
    "这是一个残酷的仙侠世界：寿元有限，境界压制真实存在，机缘与杀劫并存。玩家不是天命之子。",
    "境界差距是鸿沟：高一大境界者正面碾压；越阶挑战需要阵法、法宝、偷袭或对方重伤等实打实的条件。",
    "每回合推进一段时日内的一个事件节点；闭关、赶路等跨度较长时，用时间流逝摘要交代。",
    "修仙者会死：斗法、心魔、天劫、寿元耗尽都会真正死亡，不得暗中放水。",
    "因果与声望会影响宗门态度、坊市价格与雷劫强度；滥杀会结下死仇。",
    "感情线不分性别；道侣、知己、宿敌、师徒皆可发展，尺度随玩家推进。",
    "丹药、法器、功法、灵根决定成长路线；资源匮乏是常态。",
    "重大抉择必须交给玩家；玩家自由输入的任何行动都要在世界逻辑内响应。"
  ],
  "opening": {
    "time": "青冥历 · 三月 · 春寒",
    "scene": "青云山 · 外门杂役院",
    "narr": "晨钟撞碎山雾，你从柴房醒来，掌心那道旧伤又在发烫。外门执事说，今日午时前交不齐三百斤灵柴，就卷铺盖下山。可后山禁地昨夜有青光冲天，守山弟子却一个都不在。",
    "options": [
      {
        "kind": "safe",
        "text": "老老实实去砍灵柴"
      },
      {
        "kind": "chance",
        "text": "趁乱去后山禁地看看"
      },
      {
        "kind": "relation",
        "text": "找师姐借些灵柴应急"
      },
      {
        "kind": "risk",
        "text": "偷入药园，拿几株灵草换钱"
      }
    ],
    "prompt": "开场：玩家是青云山外门杂役，面临交柴期限与后山异象。"
  },
  "creation": {
    "genders": [
      "男",
      "女",
      "自定义"
    ],
    "ageMin": 14,
    "ageMax": 40,
    "ageDefault": 18,
    "statBudget": 60,
    "statMin": 1,
    "statMax": 15,
    "talentPoints": 5,
    "budgetHint": "六维总和 60 点，单项 1~15。灵根与出身会带来额外修正。",
    "origins": [
      {
        "id": "wandering",
        "name": "散修",
        "desc": "无门无派，见多识广，起步清苦。",
        "mods": {
          "yun": 2,
          "stone": -20
        }
      },
      {
        "id": "outer-sect",
        "name": "宗门外门",
        "desc": "有宗门庇护，也受宗门规矩束缚。",
        "mods": {
          "rep": 10
        },
        "items": [
          "外门腰牌"
        ]
      },
      {
        "id": "clan-bastard",
        "name": "世家庶子",
        "desc": "资源不缺，但嫡系视你为眼中钉。",
        "mods": {
          "stone": 200,
          "rep": 5
        }
      },
      {
        "id": "herb-boy",
        "name": "药童",
        "desc": "识药性，懂些粗浅丹道。",
        "mods": {
          "wu": 1
        },
        "items": [
          "止血散x3"
        ]
      },
      {
        "id": "sword-grave",
        "name": "剑冢弃徒",
        "desc": "被逐出师门，剑意未散。",
        "mods": {
          "gen": 2
        },
        "items": [
          "断剑"
        ]
      },
      {
        "id": "mortal-born",
        "name": "凡人之子",
        "desc": "无灵根优势，却有一副倔骨头。",
        "mods": {
          "xin": 3
        }
      }
    ],
    "paths": [
      {
        "id": "longevity",
        "name": "求长生",
        "desc": "只为活得久一点。",
        "goal": "突破境界，追寻长生大道。"
      },
      {
        "id": "guard",
        "name": "护苍生",
        "desc": "以剑护人。",
        "goal": "在乱世中护住想护的人与山下百姓。"
      },
      {
        "id": "sword",
        "name": "证剑道",
        "desc": "一剑破万法。",
        "goal": "以剑证道，问鼎剑道之巅。"
      },
      {
        "id": "free",
        "name": "逍遥",
        "desc": "不受宗门拘束。",
        "goal": "逍遥天地间，不欠任何人。"
      },
      {
        "id": "revenge",
        "name": "复仇",
        "desc": "血债必须血偿。",
        "goal": "查清旧案，向仇人讨回一切。"
      },
      {
        "id": "truth",
        "name": "寻亲",
        "desc": "寻找失踪的亲人。",
        "goal": "追查亲人下落与后山禁地的秘密。"
      }
    ],
    "talents": [
      {
        "id": "spirit-root",
        "name": "天生灵根",
        "desc": "悟性 +3",
        "mods": {
          "wu": 3
        }
      },
      {
        "id": "eidetic",
        "name": "过目不忘",
        "desc": "神识 +3",
        "mods": {
          "shen": 3
        }
      },
      {
        "id": "calm",
        "name": "心如止水",
        "desc": "心境 +3",
        "mods": {
          "xin": 3
        }
      },
      {
        "id": "lucky",
        "name": "气运加身",
        "desc": "气运 +3",
        "mods": {
          "yun": 3
        }
      },
      {
        "id": "alchemy",
        "name": "丹道天赋",
        "desc": "悟性 +2，炼丹更易成丹。",
        "mods": {
          "wu": 2
        }
      },
      {
        "id": "sword-heart",
        "name": "剑心通明",
        "desc": "根骨 +2，剑修判定更易成功。",
        "mods": {
          "gen": 2
        }
      },
      {
        "id": "frail",
        "name": "先天体弱",
        "desc": "气血上限 -20。",
        "cost": 0,
        "mods": {
          "qi": -20,
          "max.qi": -20
        }
      }
    ]
  },
  "stats": [
    {
      "key": "qi",
      "label": "气血",
      "start": 100,
      "max": 100,
      "color": "#B45B4E",
      "fatalAtZero": true
    },
    {
      "key": "ling",
      "label": "灵力",
      "start": 80,
      "max": 80,
      "color": "#7FA8C9",
      "fatalAtZero": false
    },
    {
      "key": "dao",
      "label": "道心",
      "start": 100,
      "max": 100,
      "color": "#C8A96A",
      "fatalAtZero": true
    }
  ],
  "attributes": [
    {
      "key": "gen",
      "label": "根骨"
    },
    {
      "key": "wu",
      "label": "悟性"
    },
    {
      "key": "shen",
      "label": "神识"
    },
    {
      "key": "xin",
      "label": "心境"
    },
    {
      "key": "yun",
      "label": "气运"
    },
    {
      "key": "rong",
      "label": "容貌"
    }
  ],
  "resources": [
    {
      "key": "stone",
      "label": "灵石",
      "start": 100,
      "color": "#C8A96A",
      "allowNegative": true,
      "min": -9999,
      "max": 9999999
    },
    {
      "key": "rep",
      "label": "声望",
      "start": 0,
      "color": "#6BA38E",
      "allowNegative": true,
      "min": -100,
      "max": 999
    },
    {
      "key": "karma",
      "label": "因果",
      "start": 0,
      "color": "#8E7BB0",
      "min": 0,
      "max": 100
    }
  ],
  "conditions": [
    "轻伤",
    "重伤",
    "濒死",
    "灵力枯竭",
    "心魔缠身",
    "走火入魔",
    "中毒",
    "寿元将尽"
  ],
  "startingItems": [
    "粗布道袍",
    "止血散x2",
    "下品灵石x3"
  ],
  "commands": [
    {
      "label": "面板",
      "action": "local:status"
    },
    {
      "label": "修炼",
      "action": "say",
      "prefill": "我找一处安静地方打坐修炼。"
    },
    {
      "label": "背包",
      "action": "local:inventory"
    },
    {
      "label": "关系",
      "action": "local:relations"
    },
    {
      "label": "地图",
      "action": "local:map"
    },
    {
      "label": "坊市",
      "action": "say",
      "prefill": "我去山下坊市看看。"
    },
    {
      "label": "存档",
      "action": "local:saves"
    },
    {
      "label": "帮助",
      "action": "local:help"
    }
  ],
  "places": [
    {
      "id": "qingyun",
      "name": "青云山",
      "level": "炼气~筑基",
      "desc": "正道宗门，外门杂役与内门弟子隔着一道云海。",
      "danger": 1
    },
    {
      "id": "market",
      "name": "山下坊市",
      "level": "凡人~炼气",
      "desc": "丹药、法器、消息都在这里流通。",
      "danger": 2
    },
    {
      "id": "blackwind",
      "name": "黑风岭",
      "level": "筑基",
      "desc": "妖修与散修混杂，杀人夺宝时有发生。",
      "danger": 4
    },
    {
      "id": "secret",
      "name": "后山禁地",
      "level": "未知",
      "desc": "宗门禁令之地，夜里偶有青光冲天。",
      "danger": 5
    },
    {
      "id": "abyss",
      "name": "魔渊",
      "level": "金丹以上",
      "desc": "魔气翻涌的裂谷，传闻通往上古战场。",
      "danger": 5
    }
  ],
  "npcs": [
    {
      "id": "sister",
      "name": "苏师姐",
      "role": "外门执事",
      "desc": "外冷内热，最恨弟子偷懒，也最护短。",
      "likes": "勤勉、守诺",
      "faction": "青云山",
      "personality": "外冷内热、嘴硬心软，极重规矩与承诺",
      "background": "青云山外门执事，曾是内门天才，因一次任务失误被贬到外门。",
      "storyline": "严格督促玩家 → 暗中照拂 → 旧事曝光 → 在宗门与玩家之间做出选择",
      "deviation": 35
    },
    {
      "id": "elder",
      "name": "药老",
      "role": "药园长老",
      "desc": "脾气古怪，嗜酒，识天下灵草。",
      "likes": "好酒、稀有药引",
      "faction": "青云山",
      "personality": "古怪、嗜酒、嘴毒，其实看重真心",
      "background": "青云山药园长老，年轻时曾误入魔渊，失去一位挚友。",
      "storyline": "以酒试探玩家 → 传授药理 → 魔渊旧事浮现 → 托付药园或秘密",
      "deviation": 40
    },
    {
      "id": "demon",
      "name": "殷无咎",
      "role": "魔道修士",
      "desc": "笑面藏刀，喜欢看人做选择。",
      "likes": "有趣的灵魂、赌局",
      "faction": "魔道",
      "personality": "笑面藏刀、喜好赌局，说话半真半假",
      "background": "魔道散修，真实身份成谜，似乎在寻找能承受魔气的特殊灵根。",
      "storyline": "抛出交易 → 诱玩家入局 → 显露真正目的 → 成为盟友、宿敌或最终大敌",
      "deviation": 45
    },
    {
      "id": "junior",
      "name": "小满",
      "role": "杂役师弟",
      "desc": "胆小善良，把你当唯一的朋友。",
      "likes": "被保护、听故事",
      "faction": "青云山",
      "personality": "胆小、善良、黏人，把玩家当唯一依靠",
      "background": "被家人送上山的外门杂役，天赋平平却极重感情。",
      "storyline": "跟随玩家 → 意外卷入危机 → 被发现隐藏灵根 → 成长或成为玩家的软肋",
      "deviation": 40
    }
  ],
  "lore": [
    {
      "keys": [
        "青云山",
        "宗门",
        "外门"
      ],
      "text": "青云山是东域正道大宗，外门弟子做杂役换修行资源，内门弟子才有资格进入藏经阁与灵脉洞府。"
    },
    {
      "keys": [
        "境界",
        "炼气",
        "筑基",
        "金丹"
      ],
      "text": "修行境界：炼气、筑基、金丹、元婴、化神。每破一境都要渡劫或闯关，失败轻则跌境，重则身死道消。"
    },
    {
      "keys": [
        "灵根",
        "悟性"
      ],
      "text": "灵根决定吸纳灵气的效率；悟性决定功法领悟速度。凡人也可靠机缘与苦修走出自己的路。"
    },
    {
      "keys": [
        "后山",
        "禁地",
        "青光"
      ],
      "text": "后山禁地封印着上古剑冢，每逢月圆会有剑气外泄。宗门严禁弟子靠近，违者逐出师门。"
    },
    {
      "keys": [
        "坊市",
        "灵石",
        "丹药"
      ],
      "text": "坊市以灵石交易。丹药、符箓、法器价格浮动很大，黑市上也有来路不明的禁物。"
    },
    {
      "keys": [
        "心魔",
        "道心",
        "走火入魔"
      ],
      "text": "道心不稳者突破时易生心魔；心魔缠身会扭曲判断，严重时走火入魔、修为尽废。"
    },
    {
      "keys": [
        "因果",
        "雷劫",
        "天劫"
      ],
      "text": "因果越重，雷劫越强；滥杀无辜会在突破时加倍偿还。"
    },
    {
      "keys": [
        "魔道",
        "殷无咎"
      ],
      "text": "魔道修士不择手段，但并非人人嗜杀。殷无咎喜欢用赌局试探人心，输赢都要付出代价。"
    }
  ],
  "endings": [
    "飞升",
    "坐化",
    "道侣同修",
    "魔道枭雄",
    "身死道消",
    "归隐"
  ],
  "statusHint": "寿元与道心都是消耗品，突破前先问自己输不输得起。",
  "mainlineDeviation": 30,
  "sublineDeviation": 35,
  "mainlines": [
    {
      "id": "ascend",
      "title": "问鼎大道",
      "summary": "从外门杂役起步，历经宗门与魔道纷争，寻找自己的长生之路。",
      "stages": [
        "在外门站稳脚跟，争取修行资源",
        "进入内门或发现灵根秘密",
        "卷入正道与魔道之争",
        "渡劫或打破天道束缚"
      ],
      "deviation": 30,
      "note": "适合追求境界突破的玩家"
    },
    {
      "id": "sect",
      "title": "宗门兴衰",
      "summary": "在青云山内外乱中守住或重振宗门。",
      "stages": [
        "发现后山禁地异动",
        "揭露宗门内部隐患",
        "抵御魔道侵袭",
        "决定宗门未来"
      ],
      "deviation": 40,
      "note": "适合重视师门与同门的玩家"
    },
    {
      "id": "demon",
      "title": "魔道诱惑",
      "summary": "借助魔道功法与殷无咎的交易快速变强，并为此付出代价。",
      "stages": [
        "初次接触魔道交易",
        "获得禁忌功法或法器",
        "被正道追查",
        "在力量与代价间抉择"
      ],
      "deviation": 45,
      "note": "适合不择手段变强的玩家"
    },
    {
      "id": "mortal",
      "title": "凡尘求真",
      "summary": "不执着飞升，在凡尘历练中寻找自己的道。",
      "stages": [
        "离开青云山游历东域",
        "结识凡人与修士",
        "揭开旧伤与身世",
        "选择守护或独行"
      ],
      "deviation": 50,
      "note": "适合自由探索的玩家"
    }
  ]
}
"""
}
