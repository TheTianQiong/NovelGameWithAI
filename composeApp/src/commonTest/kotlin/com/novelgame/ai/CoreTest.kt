package com.novelgame.ai

import com.novelgame.ai.core.ai.PromptBuilder
import com.novelgame.ai.core.ai.ResponseParser
import com.novelgame.ai.core.crypto.PackSeal
import com.novelgame.ai.core.engine.GameEngine
import com.novelgame.ai.core.model.CharacterSetup
import com.novelgame.ai.core.model.GameTurn
import com.novelgame.ai.core.model.MainlineDef
import com.novelgame.ai.core.model.NarrativeLengths
import com.novelgame.ai.core.model.NpcDef
import com.novelgame.ai.core.model.NpcUpdate
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.PlaceDef
import com.novelgame.ai.core.model.QuestUpdate
import com.novelgame.ai.core.model.TurnResponse
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.model.WorldTheme
import com.novelgame.ai.core.model.validate
import com.novelgame.ai.core.storage.GameRepository
import com.novelgame.ai.core.storage.MemoryStore
import com.novelgame.ai.core.sync.Sha256
import com.novelgame.ai.data.BundledPacks
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class ResponseParserTest {

    @Test
    fun parsesCompactProtocol() {
        val raw = """{"t":"第三周·雨夜","s":"下城区","n":"雨水滴落。","o":[["risk","强行突破"],["safe","绕路"]],"d":{"hp":-8,"credits":120},"r":{"凯":3},"c":["+重伤"],"i":["+医疗包x2"],"x":["对方三人"],"m":"铁蛇盯上你","p":"combat"}"""
        val r = ResponseParser.parse(raw)
        assertEquals("第三周·雨夜", r.time)
        assertEquals("下城区", r.scene)
        assertEquals("雨水滴落。", r.narr)
        assertEquals(2, r.options.size)
        assertEquals("risk", r.options[0].kind)
        assertEquals(-8, r.deltas["hp"])
        assertEquals(3, r.relations["凯"])
        assertEquals("+重伤", r.conditions.first())
        assertEquals("+医疗包x2", r.items.first())
        assertEquals("combat", r.panel)
        assertEquals("铁蛇盯上你", r.memory)
    }

    @Test
    fun toleratesFenceAndProse() {
        val raw = "好的，这是本回合：\n```json\n{\"n\":\"你推开门。\",\"o\":[\"继续\"]}\n```\n祝玩得开心。"
        val r = ResponseParser.parse(raw)
        assertEquals("你推开门。", r.narr)
        assertEquals("继续", r.options.first().text)
    }

    @Test
    fun fallsBackToNarrative() {
        val r = ResponseParser.parse("纯文本叙事，没有 JSON。")
        assertTrue(r.narr.contains("纯文本"))
        assertTrue(r.options.isNotEmpty())
    }

    @Test
    fun parsesQuestNpcAndPlaceUpdates() {
        val raw = """{"n":"你发现了密道。","q":[["debt","还清欠款","active","三日内"],["-old"]],"k":[["凯","旧港","警惕","被追债"]],"z":["+old-port"]}"""
        val r = ResponseParser.parse(raw)
        assertEquals(2, r.quests.size)
        assertEquals("active", r.quests[0].status)
        assertEquals("done", r.quests[1].status)
        assertEquals("旧港", r.npcs.first().location)
        assertEquals("old-port", r.places.first())
    }

    @Test
    fun parsesLocalChartData() {
        val raw = """{"n":"关系变化如下。","h":{"k":"bar","t":"好感","x":["凯","零"],"s":[["好感",[38,12]]],"u":"点","st":true}}"""
        val r = ResponseParser.parse(raw)
        assertEquals(1, r.charts.size)
        val chart = r.charts.first()
        assertEquals("bar", chart.kind)
        assertEquals("好感", chart.title)
        assertEquals(listOf("凯", "零"), chart.categories)
        assertEquals(listOf(38.0, 12.0), chart.series.first().values)
        assertTrue(chart.stacked)
    }

    @Test
    fun mapsChineseKeysUsingPack() {
        val pack = minimalPack()
        val r = ResponseParser.parse("""{"n":"x","d":{"生命":-5,"力量":2}}""", pack)
        assertEquals(-5, r.deltas["hp"])
        assertEquals(2, r.deltas["str"])
    }
}

class GameEngineTest {

    @Test
    fun createsStateWithOriginAndTalentMods() {
        val pack = minimalPack()
        val setup = CharacterSetup(
            name = "灰烬",
            codeName = "",
            gender = "男",
            age = 27,
            appearance = "",
            originId = "o1",
            pathId = "p1",
            talentIds = listOf("t1"),
            attrs = mapOf("str" to 5, "agi" to 9, "int" to 11, "wil" to 10, "cha" to 8, "luk" to 7),
        )
        val state = GameEngine.createState(pack, setup)
        // 出身 +1 力量，天赋 +1 幸运
        assertEquals(6, state.values["str"])
        assertEquals(8, state.values["luk"])
        assertEquals("灰烬", state.codeName)
        assertEquals("主线目标", state.goal)
        assertEquals(100, GameEngine.statMax(pack, state, "hp"))
    }

    @Test
    fun appliesClampDeathAndItems() {
        val pack = minimalPack()
        val setup = CharacterSetup(
            name = "测试", codeName = "T", gender = "女", age = 20, appearance = "",
            originId = "o1", pathId = "p1", talentIds = emptyList(),
            attrs = mapOf("str" to 5, "agi" to 5, "int" to 5, "wil" to 5, "cha" to 5, "luk" to 5),
        )
        val state = GameEngine.createState(pack, setup)
        val resp = TurnResponse(
            narr = "重击",
            deltas = mapOf("hp" to -999, "credits" to 50),
            items = listOf("+医疗包x2", "-旧手电x1"),
            relations = mapOf("n1" to 5),
            conditions = listOf("+重伤"),
        )
        val applied = GameEngine.apply(pack, state, resp)
        assertEquals(0, applied.state.values["hp"])
        assertTrue(applied.death)
        assertNotNull(applied.ending)
        assertEquals(150, applied.state.values["credits"])
        assertTrue(applied.state.inventory.any { it.name == "医疗包" && it.qty == 2 })
        assertTrue(applied.state.inventory.none { it.name == "旧手电" })
        assertEquals(5, applied.state.relations["n1"])
        assertTrue(applied.state.conditions.contains("重伤"))
    }

    @Test
    fun parsesStartingItemQuantities() {
        val pack = minimalPack().copy(startingItems = listOf("医疗包x2", "旧手电x1"))
        val state = GameEngine.createState(
            pack,
            CharacterSetup("x", "", "男", 20, "", "o1", "p1", emptyList(), mapOf("str" to 5)),
        )
        assertTrue(state.inventory.any { it.name == "医疗包" && it.qty == 2 })
        assertTrue(state.inventory.any { it.name == "旧手电" && it.qty == 1 })
    }

    @Test
    fun clampsAttributesAndMax() {
        val pack = minimalPack()
        val state = GameEngine.createState(
            pack,
            CharacterSetup("x", "", "男", 20, "", "o1", "p1", emptyList(), mapOf("str" to 20)),
        )
        val applied = GameEngine.apply(pack, state, TurnResponse(narr = "训练", deltas = mapOf("str" to 50, "hp" to 50)))
        assertEquals(20, applied.state.values["str"])
        assertEquals(100, applied.state.values["hp"])
    }

    @Test
    fun tracksQuestsNpcStatePlacesAndTimeline() {
        val pack = minimalPack().copy(
            places = listOf(PlaceDef("p1", "起点"), PlaceDef("p2", "密道")),
        )
        val state = GameEngine.createState(
            pack,
            CharacterSetup("x", "", "男", 20, "", "o1", "p1", emptyList(), mapOf("str" to 5)),
        )
        assertTrue(state.unlockedPlaces.contains("p1"))
        val applied = GameEngine.apply(
            pack,
            state,
            TurnResponse(
                time = "第二日",
                scene = "密道",
                narr = "你推开暗门，发现一条通往旧港的密道。",
                quests = listOf(QuestUpdate("q2", "找到密道", "active", "进入密道")),
                npcs = listOf(NpcUpdate("n1", "密道", "警惕", "守着暗门")),
                places = listOf("p2"),
            ),
        )
        assertEquals("active", applied.state.quests.first { it.id == "q2" }.status)
        assertEquals("密道", applied.state.npcs["n1"]?.location)
        assertTrue(applied.state.unlockedPlaces.contains("p2"))
        assertTrue(applied.state.timeline.any { it.contains("密道") })
    }
}

class Sha256Test {
    @Test
    fun knownVectors() {
        assertEquals(
            "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855",
            Sha256.hex(Sha256.hash(ByteArray(0))),
        )
        assertEquals(
            "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad",
            Sha256.hex(Sha256.hash("abc".encodeToByteArray())),
        )
        assertEquals(
            "f7bc83f430538424b13298e6aa6fb143ef4d59a14946175997479dbc2d1a3cd8",
            Sha256.hex(
                Sha256.hmac(
                    "key".encodeToByteArray(),
                    "The quick brown fox jumps over the lazy dog".encodeToByteArray(),
                )
            ),
        )
    }
}

class BundledPacksTest {
    @Test
    fun bundlesParseAndValidate() {
        val packs = BundledPacks.all()
        assertEquals(2, packs.size, "内置世界包应能成功解析")
        packs.forEach { pack ->
            val v = pack.validate()
            assertTrue(v.ok, "${pack.id} 校验失败: ${v.errors}")
            assertTrue(pack.stats.isNotEmpty())
            assertTrue(pack.attributes.isNotEmpty())
            assertTrue(pack.opening != null)
        }
    }

    @Test
    fun packsRoundTripJson() {
        BundledPacks.all().forEach { pack ->
            val text = Json.encodeToString(WorldPack.serializer(), pack)
            val back = Json.decodeFromString(WorldPack.serializer(), text)
            assertEquals(pack.id, back.id)
            assertEquals(pack.name, back.name)
        }
    }
}

private fun minimalPack(): WorldPack = WorldPack(
    id = "t",
    name = "测试",
    theme = WorldTheme(),
    rules = listOf("规则"),
    stats = listOf(
        com.novelgame.ai.core.model.StatDef("hp", "生命", 100, 100, "#C05F55", fatalAtZero = true),
        com.novelgame.ai.core.model.StatDef("energy", "能量", 100, 100, "#5E8FAE"),
    ),
    attributes = listOf(
        com.novelgame.ai.core.model.AttrDef("str", "力量"),
        com.novelgame.ai.core.model.AttrDef("agi", "敏捷"),
        com.novelgame.ai.core.model.AttrDef("int", "智力"),
        com.novelgame.ai.core.model.AttrDef("wil", "意志"),
        com.novelgame.ai.core.model.AttrDef("cha", "魅力"),
        com.novelgame.ai.core.model.AttrDef("luk", "幸运"),
    ),
    resources = listOf(
        com.novelgame.ai.core.model.ResourceDef("credits", "信用点", 100, "#C9A45C", allowNegative = true, min = -9999),
    ),
    creation = com.novelgame.ai.core.model.Creation(
        origins = listOf(com.novelgame.ai.core.model.Origin("o1", "出身", mods = mapOf("str" to 1))),
        paths = listOf(com.novelgame.ai.core.model.PathDef("p1", "道途", goal = "主线目标")),
        talents = listOf(com.novelgame.ai.core.model.Talent("t1", "天赋", mods = mapOf("luk" to 1))),
    ),
    npcs = listOf(com.novelgame.ai.core.model.NpcDef("n1", "某人")),
    startingItems = listOf("旧手电"),
    opening = com.novelgame.ai.core.model.Opening("第一日", "起点", "开场。", emptyList()),
)

class StreamParsingTest {
    @Test
    fun sseHandlesSplitChunks() {
        val events = mutableListOf<String>()
        val parser = com.novelgame.ai.core.ai.SseParser { events += it }
        parser.feed("da")
        parser.feed("ta: {\"x\":")
        parser.feed("1}\n\ndata: [DONE]\n\n")
        parser.flush()
        assertEquals(listOf("{\"x\":1}", "[DONE]"), events)
    }

    @Test
    fun extractJsonIgnoresBracesInStrings() {
        val text = "说明 {not json} 然后 ```json\n{\"n\":\"他说：{你好}\",\"o\":[\"继续\"]}\n``` 结束"
        val json = com.novelgame.ai.core.util.extractJsonObject(text)
        assertNotNull(json)
        assertTrue(json!!.contains("你好"))
    }
}

class CompactStateTest {
    @Test
    fun carriesIdentityOriginFlagsAndAppearance() {
        val pack = minimalPack()
        var state = GameEngine.createState(
            pack,
            CharacterSetup("全名", "代号", "女", 22, "银发", "o1", "p1", emptyList(), mapOf("str" to 5)),
        )
        state = state.copy(
            flags = mapOf("debt" to "3d"),
            appearance = "银发",
            name = "全名",
        )
        val line = GameEngine.compactState(pack, state)
        assertTrue(line.contains("name=全名"))
        assertTrue(line.contains("origin=出身"))
        assertTrue(line.contains("appearance=银发"))
        assertTrue(line.contains("flags=debt:3d"))
    }

    @Test
    fun highLoadConditionAddedAndRemoved() {
        val pack = minimalPack().copy(
            stats = minimalPack().stats + com.novelgame.ai.core.model.StatDef(
                "sanity", "理智", start = 0, max = 100, highIsBad = true,
            )
        )
        var state = GameEngine.createState(
            pack,
            CharacterSetup("x", "", "男", 20, "", "o1", "p1", emptyList(), mapOf("str" to 5)),
        )
        state = GameEngine.apply(pack, state, TurnResponse(narr = "x", deltas = mapOf("sanity" to 85))).state
        assertTrue(state.conditions.contains("理智过载"))
        state = GameEngine.apply(pack, state, TurnResponse(narr = "x", deltas = mapOf("sanity" to -40))).state
        assertTrue(!state.conditions.contains("理智过载"))
    }
}

class PromptHistoryTest {
    @Test
    fun includesPlayerActionsAlongsideAssistantJson() {
        val pack = minimalPack()
        val save = SaveGame(
            id = "s",
            packId = "t",
            turns = listOf(
                GameTurn(
                    id = 1,
                    player = "我拔枪",
                    raw = """{"n":"枪响。"}""",
                    response = TurnResponse(narr = "枪响。"),
                ),
            ),
        )
        val messages = PromptBuilder.buildMessages(pack, save, "继续", 4)
        assertTrue(messages.any { it.role == "user" && it.content == "我拔枪" })
        assertTrue(messages.any { it.role == "assistant" && it.content.contains("枪响") })
        assertTrue(messages.last().content.contains("继续"))
    }
}

class PackSealTest {
    @Test
    fun sealsAndReopensPackWithoutPlaintext() {
        val pack = minimalPack()
        val sealed = PackSeal.seal(pack)
        assertTrue(PackSeal.isSealed(sealed))
        assertFalse(sealed.contains(pack.rules.first()))
        assertFalse(sealed.contains("旧手电"))
        val opened = assertNotNull(PackSeal.open(sealed))
        assertEquals(pack.id, opened.id)
        assertEquals(pack.name, opened.name)
        assertEquals(pack.rules, opened.rules)
        assertTrue(opened.sealed)
    }

    @Test
    fun rejectsTamperedCiphertext() {
        val sealed = PackSeal.seal(minimalPack())
        val marker = "\"data\": \""
        val start = sealed.indexOf(marker) + marker.length
        val replacement = if (sealed[start] == 'A') 'B' else 'A'
        val tampered = sealed.substring(0, start) + replacement + sealed.substring(start + 1)
        assertNull(PackSeal.open(tampered))
    }
}

class NarrativeLengthPromptTest {
    @Test
    fun promptFollowsSavedNarrativeLength() {
        val pack = minimalPack()
        fun system(id: String): String = PromptBuilder.buildMessages(
            pack,
            SaveGame(id = "s", packId = "t", narrativeLength = id),
            "继续",
            4,
        ).first().content

        val concise = system(NarrativeLengths.CONCISE)
        assertTrue(concise.contains("≤80字"))
        assertTrue(concise.contains("1~2句"))

        val standard = system(NarrativeLengths.STANDARD)
        assertTrue(standard.contains("≤120字"))

        val long = system(NarrativeLengths.LONG)
        assertTrue(long.contains("≤500字"))
        assertTrue(long.contains("6~10句"))
    }
}

class MainlinePromptTest {
    @Test
    fun promptIncludesMainlineSublineDeviationAndNpcStory() {
        val pack = minimalPack().copy(
            mainlines = listOf(
                MainlineDef(
                    id = "m1",
                    title = "夺回王座",
                    summary = "集结旧部，夺回王国。",
                    stages = listOf("集结旧部", "攻入王城"),
                    deviation = 15,
                )
            ),
            sublineDeviation = 60,
            npcs = listOf(
                NpcDef(
                    id = "n1",
                    name = "盟友",
                    role = "旧贵族",
                    personality = "谨慎多疑",
                    background = "曾被流放北境",
                    storyline = "背叛与救赎",
                    deviation = 25,
                )
            ),
        )
        val system = PromptBuilder.systemPrompt(pack)
        assertTrue(system.contains("【主线参考】"))
        assertTrue(system.contains("夺回王座"))
        assertTrue(system.contains("集结旧部 → 攻入王城"))
        assertTrue(system.contains("15/100（严格"))
        assertTrue(system.contains("【支线偏离度】60/100（宽松"))
        assertTrue(system.contains("性格：谨慎多疑"))
        assertTrue(system.contains("背景：曾被流放北境"))
        assertTrue(system.contains("故事线：背叛与救赎"))
        assertTrue(system.contains("25/100（适度"))
    }
}

class CharacterTrackingTest {
    @Test
    fun mentionsAndKUpdatesMarkCharactersMet() {
        val pack = minimalPack().copy(
            npcs = listOf(NpcDef("n1", "凯"), NpcDef("n2", "零"))
        )
        var state = GameEngine.createState(
            pack,
            CharacterSetup("x", "", "男", 20, "", "o1", "p1", emptyList(), mapOf("str" to 5)),
        )
        assertFalse(state.npcs.getValue("n1").met)
        assertFalse(state.npcs.getValue("n2").met)

        val resp = TurnResponse(
            time = "第二日",
            narr = "凯推门走进酒馆。",
            npcs = listOf(NpcUpdate(id = "陌生人", location = "酒馆", attitude = "警惕", note = "新面孔")),
        )
        state = GameEngine.apply(pack, state, resp).state
        assertTrue(state.npcs.getValue("n1").met)
        assertEquals("凯", state.npcs.getValue("n1").name)
        val stranger = assertNotNull(state.npcs["陌生人"])
        assertTrue(stranger.met)
        assertEquals("酒馆", stranger.location)
        assertFalse(state.npcs.getValue("n2").met)
    }
}

class SealedPackRepositoryTest {
    @Test
    fun keepsCiphertextOnDiskAndBlocksPlainOverwrite() = runBlocking {
        val store = MemoryStore()
        val repo = GameRepository(store)
        val sealed = PackSeal.seal(minimalPack())
        repo.saveSealedPack(sealed)
        val raw = assertNotNull(store.read("packs/t.json"))
        assertTrue(PackSeal.isSealed(raw))
        assertFalse(raw.contains("旧手电"))
        val loaded = assertNotNull(repo.customPacks().firstOrNull())
        assertTrue(loaded.sealed)
        assertTrue(repo.customPackFiles().single().sealed)
        val error = runCatching { repo.savePack(minimalPack()) }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
    }
}

class WebDavPathTest {
    @Test
    fun buildsRootAndNestedDirectories() {
        assertEquals(
            listOf("Xujie", "Xujie/saves"),
            com.novelgame.ai.core.sync.webDavDirPaths("", "saves/s_1.json"),
        )
        assertEquals(
            listOf("a", "a/b", "a/b/packs"),
            com.novelgame.ai.core.sync.webDavDirPaths("/a/b/", "packs/p.json"),
        )
    }
}
