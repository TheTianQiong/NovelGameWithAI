package com.novelgame.ai.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Cached
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SystemUpdateAlt
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelgame.ai.app.AppLog
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.core.model.ChartSeries
import com.novelgame.ai.core.model.CloudSettings
import com.novelgame.ai.core.model.NarrativeLengths
import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.core.model.S3Config
import com.novelgame.ai.core.model.SaveGame
import com.novelgame.ai.core.model.SaveMeta
import com.novelgame.ai.core.model.Terms
import com.novelgame.ai.core.model.TurnChart
import com.novelgame.ai.core.model.Usage
import com.novelgame.ai.core.model.WebDavConfig
import com.novelgame.ai.core.util.PlatformBackHandler
import com.novelgame.ai.core.util.formatDate
import com.novelgame.ai.core.util.newId
import com.novelgame.ai.ui.components.ChartBody
import com.novelgame.ai.ui.components.DarkField
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.Modal
import com.novelgame.ai.ui.components.NeonPanel
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.components.ProviderPicker
import com.novelgame.ai.ui.components.SectionLabel
import com.novelgame.ai.ui.components.SettingSlider
import com.novelgame.ai.ui.components.SettingSwitch
import com.novelgame.ai.ui.theme.DefaultPalette
import com.novelgame.ai.ui.theme.LocalAppFont
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.Palette
import com.novelgame.ai.ui.theme.ThemeStyles
import kotlinx.coroutines.launch

private enum class SettingsTab(val label: String, val hint: String) {
    Ai("AI 服务", "服务商列表、密钥、模型与连接测试"),
    Saves("存档", "查看、继续、更换 AI 与管理本地存档"),
    Stats("Token 统计", "全部存档的消耗、缓存命中与图表"),
    Appearance("外观", "明暗模式、界面风格、字体、字号与密度"),
    Context("上下文", "携带回合、剧情压缩与已读剧情浏览方式"),
    Data("数据", "导入导出、本地统计与清空数据"),
    Cloud("云同步", "WebDAV / S3 备份与用户设置同步"),
    Update("更新", "正式版 / 测试版、自动检查与加速下载"),
    Logs("运行日志", "操作记录、错误、诊断报告与反馈信息"),
    About("关于", "版本、设计原则、技术栈与反馈"),
}

@Composable
fun SettingsScreen() {
    val app = LocalApp.current
    val p = LocalPalette.current
    var active by remember { mutableStateOf<SettingsTab?>(null) }
    var savePicker by remember { mutableStateOf<SaveMeta?>(null) }
    var dataExportText by remember { mutableStateOf<String?>(null) }
    var dataImportOpen by remember { mutableStateOf(false) }
    var showTerms by remember { mutableStateOf(false) }

    PlatformBackHandler(enabled = active != null) { active = null }

    Box(Modifier.fillMaxSize()) {
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(
                Icons.AutoMirrored.Outlined.ArrowBack,
                if (active == null) "返回" else "返回设置分类",
                p,
            ) {
                if (active == null) app.back() else active = null
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    active?.label ?: "设置",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    active?.hint ?: "${app.platformLabel()} · 本地优先",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                    maxLines = 1,
                )
            }
            Pill("v${com.novelgame.ai.core.BuildInfo.DISPLAY}", p.green, p)
        }

        AnimatedContent(
            targetState = active,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                if (!app.settings.settingsAnimations) {
                    fadeIn(tween(1)) togetherWith fadeOut(tween(1))
                } else {
                    val forward = targetState != null
                    val enter = slideInHorizontally(tween(220)) { if (forward) it / 6 else -it / 6 } +
                        fadeIn(tween(160))
                    val exit = slideOutHorizontally(tween(180)) { if (forward) -it / 10 else it / 10 } +
                        fadeOut(tween(120))
                    enter togetherWith exit
                }
            },
            label = "settings-page",
        ) { tab ->
            if (tab == null) {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 900.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SettingsTab.entries.forEach { entry ->
                            SettingsEntry(entry, p) { active = entry }
                        }
                        Spacer(Modifier.height(6.dp))
                        HintText(
                            "所有设置只保存在本机；云同步只上传不含密钥的用户偏好。",
                            p,
                        )
                        Spacer(Modifier.height(16.dp))
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    Column(
                        Modifier
                            .widthIn(max = 900.dp)
                            .fillMaxWidth()
                            .align(Alignment.CenterHorizontally)
                            .padding(horizontal = 12.dp, vertical = 2.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        when (tab) {
                            SettingsTab.Ai -> AiTab(p)
                            SettingsTab.Saves -> SavesSettingsTab(p) { savePicker = it }
                            SettingsTab.Stats -> StatsTab(p)
                            SettingsTab.Appearance -> AppearanceTab(p)
                            SettingsTab.Context -> ContextTab(p)
                            SettingsTab.Data -> DataTab(
                                p = p,
                                onExport = { dataExportText = it },
                                onImport = { dataImportOpen = true },
                            )
                            SettingsTab.Cloud -> CloudTab(p)
                            SettingsTab.Update -> UpdateTab(p)
                            SettingsTab.Logs -> LogsTab(p)
                            SettingsTab.About -> AboutTab(
                                p = p,
                                openLogs = { active = SettingsTab.Logs },
                                onShowTerms = { showTerms = true },
                            )
                        }
                        Spacer(Modifier.height(18.dp))
                    }
                }
            }
        }
    }

    savePicker?.let { meta ->
        ProviderPicker(
            p = p,
            providers = app.settings.providers,
            currentProviderId = meta.providerId,
            defaultProviderId = app.settings.activeProviderId,
            hasTurns = meta.turnCount > 0,
            onClose = { savePicker = null },
            onPick = { id ->
                savePicker = null
                app.changeSaveProvider(meta.id, id)
            },
        )
    }

    dataExportText?.let { text ->
        ExportDataModal(text, p) { dataExportText = null }
    }
    if (dataImportOpen) {
        ImportDataModal(p) { dataImportOpen = false }
    }
    if (showTerms) {
        Modal("使用条款 · v${Terms.VERSION}", p, { showTerms = false }) {
            Text(
                Terms.TEXT,
                style = MaterialTheme.typography.bodySmall,
                color = p.text,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight,
            )
        }
    }
    }
}

@Composable
private fun SettingsEntry(tab: SettingsTab, p: Palette, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .background(p.panelAlt.copy(alpha = 0.55f))
            .border(1.dp, p.border.copy(alpha = 0.8f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val icon = when (tab) {
            SettingsTab.Ai -> Icons.Outlined.SmartToy
            SettingsTab.Saves -> Icons.Outlined.Save
            SettingsTab.Stats -> Icons.Outlined.BarChart
            SettingsTab.Appearance -> Icons.Outlined.Palette
            SettingsTab.Context -> Icons.Outlined.Tune
            SettingsTab.Data -> Icons.Outlined.Storage
            SettingsTab.Cloud -> Icons.Outlined.CloudUpload
            SettingsTab.Update -> Icons.Outlined.SystemUpdateAlt
            SettingsTab.Logs -> Icons.Outlined.BugReport
            SettingsTab.About -> Icons.Outlined.Info
        }
        Box(
            Modifier
                .size(32.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(p.accentBright.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(tab.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
            Text(tab.hint, style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = p.accentBright)
    }
}

@Composable
@OptIn(ExperimentalLayoutApi::class)
private fun AiTab(p: Palette) {
    val app = LocalApp.current
    val settings = app.settings
    var editingId by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf<ProviderConfig?>(null) }
    var showKey by remember { mutableStateOf(false) }
    var testing by remember { mutableStateOf(false) }
    var testResult by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(editingId, settings.providers) {
        if (editingId == null) {
            draft = null
        } else {
            val current = settings.providers.firstOrNull { it.id == editingId }
            if (current != null && (draft == null || draft?.id != current.id)) draft = current
        }
    }

    fun mergeProvider(provider: ProviderConfig, makeDefault: Boolean = false) {
        val list = app.settings.providers.map { if (it.id == provider.id) provider else it }
            .let { if (it.none { item -> item.id == provider.id }) it + provider else it }
        app.saveSettings(
            app.settings.copy(
                providers = list,
                activeProviderId = if (makeDefault) provider.id else app.settings.activeProviderId,
            )
        )
    }

    fun commitDraft() {
        draft?.let { mergeProvider(it) }
    }

    if (editingId == null) {
        NeonPanel(p, title = "AI 服务商", subtitle = "点击进入设置", accent = p.accentBright) {
            Text(
                "每个服务商单独保存地址、密钥与模型。点开任意一项进入详情；星标可设为新存档的默认服务商。" +
                    "存档也可以各自选择 AI，见「设置 · 存档」或游戏菜单。",
                style = MaterialTheme.typography.bodySmall,
                color = p.muted,
            )
            Spacer(Modifier.height(10.dp))
            settings.providers.forEach { provider ->
                ProviderListRow(
                    p = p,
                    provider = provider,
                    isDefault = provider.id == settings.activeProviderId,
                    onOpen = {
                        editingId = provider.id
                        draft = provider
                        testResult = null
                        showKey = false
                    },
                    onDefault = {
                        mergeProvider(provider, makeDefault = true)
                        app.notify("已将「${provider.name}」设为默认服务商")
                    },
                )
                Spacer(Modifier.height(7.dp))
            }
            Spacer(Modifier.height(2.dp))
            GhostButton("＋ 新增配置", p) {
                val np = ProviderConfig(
                    id = newId("p_"),
                    name = "自定义服务",
                    baseUrl = "https://",
                    model = "",
                )
                val list = app.settings.providers + np
                app.saveSettings(app.settings.copy(providers = list))
                editingId = np.id
                draft = np
                testResult = null
            }
        }

        AiTutorialPanel(p)
        return
    }

    val d = draft
    if (d == null) {
        NeonPanel(p, title = "未选择服务商", accent = p.danger) {
            HintText("请返回列表重新选择一个服务商。", p)
            Spacer(Modifier.height(8.dp))
            GhostButton("返回服务商列表", p) { editingId = null }
        }
        return
    }

    val isDefault = d.id == settings.activeProviderId

    NeonPanel(
        p,
        title = "编辑：${d.name}",
        subtitle = if (isDefault) "默认服务商" else "存档可单独选用",
        accent = p.accent,
    ) {
        GhostButton("← 返回服务商列表", p) {
            commitDraft()
            editingId = null
            testResult = null
        }
        Spacer(Modifier.height(6.dp))
        DarkField(d.name, { draft = d.copy(name = it) }, "显示名称", p)
        Spacer(Modifier.height(8.dp))
        SectionLabel("接口类型", p)
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "openai" to "OpenAI 兼容",
                "anthropic" to "Anthropic",
                "gemini" to "Gemini",
            ).forEach { (kind, label) ->
                Pill(label, p.accent, p, filled = d.kind == kind, onClick = {
                    draft = d.copy(kind = kind)
                    testResult = null
                })
            }
        }
        Spacer(Modifier.height(10.dp))
        DarkField(
            d.baseUrl,
            { draft = d.copy(baseUrl = it); testResult = null },
            "Base URL",
            p,
            placeholder = "https://api.deepseek.com/v1",
        )
        Spacer(Modifier.height(8.dp))
        DarkField(
            d.apiKey,
            { draft = d.copy(apiKey = it); testResult = null },
            "API Key",
            p,
            placeholder = "sk-…",
            password = !showKey,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(if (showKey) "隐藏密钥" else "显示密钥", p) { showKey = !showKey }
            HintText("密钥会明文保存在本机数据目录；请勿分享导出文件。", p)
        }
        val consoleUrl = providerConsoleUrl(d.id, d.baseUrl)
        if (consoleUrl != null) {
            Spacer(Modifier.height(4.dp))
            GhostButton(
                if (providerConsoleUrl(d.id, "") != null) "获取 API Key" else "打开服务商控制台",
                p,
                icon = Icons.AutoMirrored.Outlined.OpenInNew,
            ) {
                app.openExternalUrl(consoleUrl)
            }
        }
        Spacer(Modifier.height(8.dp))
        DarkField(
            d.model,
            { draft = d.copy(model = it); testResult = null },
            "模型名",
            p,
            placeholder = "deepseek-chat",
        )
        Spacer(Modifier.height(8.dp))
        DarkField(
            d.smallModel,
            { draft = d.copy(smallModel = it) },
            "摘要模型（可选）",
            p,
            placeholder = "留空则复用主模型；可填更便宜的模型做记忆压缩",
        )
        Spacer(Modifier.height(6.dp))
        SettingSlider(
            "温度",
            d.temperature.toFloat(),
            0f..1.5f,
            { draft = d.copy(temperature = it.toDouble()) },
            p,
            steps = 14,
            valueLabel = { formatTwo(it) },
        )
        SettingSlider(
            "单回合最大输出 Token",
            d.maxTokens.toFloat(),
            256f..4096f,
            { draft = d.copy(maxTokens = it.toInt()) },
            p,
            steps = 14,
            valueLabel = { it.toInt().toString() },
        )
        SettingSwitch("启用 JSON 模式", d.jsonMode, { draft = d.copy(jsonMode = it) }, p, "若服务商不支持会自动降级重试")
        SettingSwitch(
            "流式输出",
            d.stream,
            { draft = d.copy(stream = it) },
            p,
            "服务商层开关；实际显示方式以「上下文 · 输出方式」为准",
        )
        Spacer(Modifier.height(10.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            PrimaryButton("保存配置", p) {
                mergeProvider(d)
                testResult = "已保存"
            }
            if (!isDefault) {
                PrimaryButton("设为默认", p, icon = Icons.Outlined.Star) {
                    mergeProvider(d, makeDefault = true)
                    testResult = "已设为默认服务商"
                    app.notify("已将「${d.name}」设为默认服务商")
                }
            }
            PrimaryButton(if (testing) "测试中…" else "测试连接", p, enabled = !testing) {
                mergeProvider(d)
                testing = true
                testResult = null
                app.scope.launch {
                    val (ok, msg) = app.testProvider(d)
                    testResult = (if (ok) "✓ " else "✗ ") + msg
                    testing = false
                }
            }
            if (app.settings.providers.size > 1) {
                GhostButton("删除此配置", p) {
                    val remaining = app.settings.providers.filter { it.id != d.id }
                    val nextActive = if (app.settings.activeProviderId == d.id) {
                        remaining.firstOrNull()?.id ?: "deepseek"
                    } else {
                        app.settings.activeProviderId
                    }
                    app.saveSettings(app.settings.copy(providers = remaining, activeProviderId = nextActive))
                    editingId = null
                    draft = null
                    testResult = null
                    app.notify("已删除配置")
                }
            }
        }
        testResult?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = if (it.startsWith("✓")) p.green else p.gold,
            )
        }
    }

    NeonPanel(p, title = "连接提示", accent = p.gold) {
        Text(
            "· 国内直连：DeepSeek、Kimi、智谱、硅基流动通常可用；OpenAI、Anthropic、Gemini 可能需要镜像或代理地址。\n" +
                "· Ollama / LM Studio 使用 http://localhost:11434/v1 与 http://localhost:1234/v1。\n" +
                "· 网页端受浏览器 CORS 限制；若服务商不允许跨域，请填写自建反向代理地址。\n" +
                "· 提示词前缀固定，多数服务商会自动命中上下文缓存，进一步降低费用。\n" +
                "· 在已有存档中更换服务商时，新服务商需要重新建立前缀缓存，短期内可能更贵。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
    }
}

@Composable
private fun ProviderListRow(
    p: Palette,
    provider: ProviderConfig,
    isDefault: Boolean,
    onOpen: () -> Unit,
    onDefault: () -> Unit,
) {
    val configured = provider.apiKey.isNotBlank() ||
        provider.baseUrl.contains("localhost") ||
        provider.baseUrl.contains("127.0.0.1")
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.panelAlt.copy(alpha = 0.55f))
            .border(1.dp, p.border, shape)
            .clickable { onOpen() }
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(8.dp))
                .background(p.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    provider.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isDefault) {
                    Spacer(Modifier.width(5.dp))
                    Pill("默认", p.green, p)
                }
            }
            Text(
                "${providerKindLabel(provider.kind)} · ${provider.model.ifBlank { "未填写模型" }}" +
                    if (configured) "" else " · 未配置 Key",
                style = MaterialTheme.typography.labelSmall,
                color = if (configured) p.muted else p.gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (!isDefault) {
            IconAction(Icons.Outlined.StarBorder, "设为默认 ${provider.name}", p, tint = p.gold, onClick = onDefault)
        } else {
            Icon(Icons.Outlined.Star, contentDescription = "默认服务商", tint = p.green, modifier = Modifier.size(18.dp))
        }
        Text("›", style = MaterialTheme.typography.titleLarge, color = p.accentBright)
    }
}

private fun providerKindLabel(kind: String): String = when (kind) {
    "anthropic" -> "Anthropic"
    "gemini" -> "Gemini"
    else -> "OpenAI 兼容"
}


private data class ProviderLink(val id: String, val label: String, val url: String)

private val PROVIDER_LINKS = listOf(
    ProviderLink("deepseek", "DeepSeek", "https://platform.deepseek.com/api_keys"),
    ProviderLink("moonshot", "Kimi", "https://platform.moonshot.cn/console/api-keys"),
    ProviderLink("zhipu", "智谱", "https://bigmodel.cn/usercenter/apikeys"),
    ProviderLink("siliconflow", "硅基流动", "https://cloud.siliconflow.cn/account/ak"),
    ProviderLink("openrouter", "OpenRouter", "https://openrouter.ai/keys"),
    ProviderLink("openai", "OpenAI", "https://platform.openai.com/api-keys"),
    ProviderLink("anthropic", "Claude", "https://console.anthropic.com/settings/keys"),
    ProviderLink("gemini", "Gemini", "https://aistudio.google.com/app/apikey"),
)

private fun providerConsoleUrl(id: String, baseUrl: String): String? {
    PROVIDER_LINKS.firstOrNull { it.id == id }?.let { return it.url }
    val trimmed = baseUrl.trim()
    return trimmed.takeIf {
        (it.startsWith("https://") && it.length > 9) || (it.startsWith("http://") && it.length > 8)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AiTutorialPanel(p: Palette) {
    val app = LocalApp.current
    NeonPanel(p, title = "第一次配置 AI？", subtitle = "三步完成", accent = p.gold) {
        Text(
            "1. 在上方选择服务商，点「获取 API Key」跳到控制台。\n" +
                "2. 登录后创建 Key，复制到「API Key」输入框并保存。\n" +
                "3. 点「测试连接」确认模型名与地址可用，再回首页开局。",
            style = MaterialTheme.typography.bodySmall,
            color = p.text,
        )
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.AutoMirrored.Outlined.MenuBook, contentDescription = null, tint = p.gold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("常用平台快速跳转", style = MaterialTheme.typography.labelSmall, color = p.muted)
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            PROVIDER_LINKS.forEach { link ->
                Pill(link.label, p.accent, p, icon = Icons.AutoMirrored.Outlined.OpenInNew) {
                    app.openExternalUrl(link.url)
                }
            }
        }
        Spacer(Modifier.height(7.dp))
        HintText(
            "国内网络建议优先 DeepSeek / Kimi / 智谱 / 硅基流动；OpenAI / Claude / Gemini 可能需要镜像或代理。网页端还受 CORS 限制。",
            p,
        )
    }
}

@Composable
private fun SavesSettingsTab(p: Palette, onChangeProvider: (SaveMeta) -> Unit) {
    val app = LocalApp.current
    var pendingDelete by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { app.refreshSaves() }

    NeonPanel(
        p,
        title = "本地存档",
        subtitle = "${app.saves.size} 个",
        accent = p.accentBright,
    ) {
        Text(
            "这里集中管理所有存档：继续游戏、为某个存档单独选择 AI，或删除存档。每个存档可以固定使用一个服务商，也可以在游戏菜单中随时更换。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(6.dp))
        HintText("存档只保存在本机；可在「云同步」中备份到自己的 WebDAV / S3。", p)
    }

    if (app.saves.isEmpty()) {
        NeonPanel(p, title = "还没有存档", accent = p.gold) {
            HintText("回到书库，选择一个世界包开始新游戏。", p)
        }
        return
    }

    app.saves.forEach { meta ->
        val shape = androidx.compose.foundation.shape.RoundedCornerShape(10.dp)
        Column(
            Modifier
                .fillMaxWidth()
                .clip(shape)
                .background(p.panelAlt.copy(alpha = 0.55f))
                .border(1.dp, p.border, shape)
                .padding(11.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        meta.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${meta.packName} · ${meta.turnCount} 回合 · ${formatDate(meta.updatedAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
                if (meta.finished) Pill("已完结", p.danger, p)
            }
            Spacer(Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Pill(app.providerLabel(meta.providerId), p.accentBright, p)
                Pill(NarrativeLengths.of(meta.narrativeLength).label, p.purple, p)
                Pill("${formatTokens(meta.totalTokens)} tok", p.blue, p)
                val rate = if (meta.cacheInputTokens > 0) {
                    ((meta.cachedTokens * 100) / meta.cacheInputTokens).toInt().coerceIn(0, 100)
                } else null
                Pill("缓存 ${rate?.let { "$it%" } ?: "—"}", p.green, p)
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PrimaryButton("继续", p) { app.openGame(meta.id) }
                GhostButton("更换 AI", p, icon = Icons.Outlined.SmartToy) { onChangeProvider(meta) }
                GhostButton("删除", p) { pendingDelete = meta.id }
            }
            if (pendingDelete == meta.id) {
                Spacer(Modifier.height(8.dp))
                com.novelgame.ai.ui.components.ConfirmRow(
                    palette = p,
                    message = "删除存档「${meta.title}」？此操作不可撤销。",
                    confirmText = "确认删除",
                    onConfirm = {
                        pendingDelete = null
                        app.deleteSave(meta.id)
                    },
                    onCancel = { pendingDelete = null },
                )
            }
        }
        Spacer(Modifier.height(9.dp))
    }
}

@Composable
private fun StatsTab(p: Palette) {
    val app = LocalApp.current
    var saves by remember { mutableStateOf<List<SaveGame>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(app.saves) {
        saves = app.repo.allSaves().sortedByDescending { it.updatedAt }
        loaded = true
    }

    val usage = Usage(
        promptTokens = saves.sumOf { it.usage.promptTokens },
        completionTokens = saves.sumOf { it.usage.completionTokens },
        calls = saves.sumOf { it.usage.calls },
        savedEstimate = saves.sumOf { it.usage.savedEstimate },
        cachedTokens = saves.sumOf { it.usage.cachedTokens },
        cacheInputTokens = saves.sumOf { it.usage.cacheInputTokens },
    )
    val turns = saves.sumOf { it.turns.size }

    NeonPanel(
        p,
        title = "Token 总览",
        subtitle = "${saves.size} 个存档",
        accent = p.accentBright,
    ) {
        Text(
            "汇总本应用内全部本地存档的 Token 账本。缓存数据来自服务商返回的 usage；服务商不上报时显示“—”。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TokenMetric("总 Token", formatTokens(usage.totalTokens), Icons.Outlined.Memory, p.accentBright, p, Modifier.weight(1f))
            TokenMetric("缓存命中率", usage.cacheRate?.let { "$it%" } ?: "—", Icons.Outlined.Cached, p.green, p, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TokenMetric("输入", formatTokens(usage.promptTokens), Icons.Outlined.Upload, p.blue, p, Modifier.weight(1f))
            TokenMetric("输出", formatTokens(usage.completionTokens), Icons.Outlined.Download, p.gold, p, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TokenMetric("回合", turns.toString(), Icons.Outlined.BarChart, p.purple, p, Modifier.weight(1f))
            TokenMetric("调用", "${usage.calls} 次", Icons.Outlined.SmartToy, p.accent, p, Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        HintText("估算节省 ${formatTokens(usage.savedEstimate)} Token（按每回合 650 Token 的保守估计，仅用于对比，不代表账单）。", p)
    }

    if (!loaded) {
        NeonPanel(p, title = "正在统计", accent = p.accent) { HintText("读取本地存档…", p) }
        return
    }
    if (saves.isEmpty()) {
        NeonPanel(p, title = "暂无数据", accent = p.gold) {
            HintText("玩一局之后，这里会显示全部存档的 Token 消耗与缓存情况。", p)
        }
        return
    }

    NeonPanel(
        p,
        title = "各存档 Token 构成",
        subtitle = "输入 / 输出",
        accent = p.blue,
    ) {
        ChartBody(
            TurnChart(
                kind = "bar",
                title = "各存档 Token",
                categories = saves.map { it.title.take(6).ifBlank { "未命名" } },
                series = listOf(
                    ChartSeries("输入", saves.map { it.usage.promptTokens.toDouble() }),
                    ChartSeries("输出", saves.map { it.usage.completionTokens.toDouble() }),
                ),
                unit = "tok",
                stacked = true,
            ),
            p,
            compact = saves.size > 5,
        )
        Spacer(Modifier.height(6.dp))
        HintText("堆叠高度为输入 + 输出总量；每个存档的详细数据见下方列表。", p)
    }

    NeonPanel(p, title = "缓存构成", subtitle = "可缓存输入 Token", accent = p.green) {
        if (usage.cacheInputTokens > 0) {
            val missed = (usage.cacheInputTokens - usage.cachedTokens).coerceAtLeast(0)
            ChartBody(
                TurnChart(
                    kind = "pie",
                    title = "缓存命中 / 未命中",
                    categories = listOf("缓存命中", "未命中"),
                    series = listOf(
                        ChartSeries("Token", listOf(usage.cachedTokens.toDouble(), missed.toDouble()))
                    ),
                    unit = "tok",
                ),
                p,
                compact = true,
            )
            Spacer(Modifier.height(6.dp))
            HintText("命中 ${formatTokens(usage.cachedTokens)} / 可缓存 ${formatTokens(usage.cacheInputTokens)} Token。", p)
        } else {
            HintText("当前服务商没有返回缓存字段，或尚未发生可缓存输入。", p)
        }
    }

    NeonPanel(p, title = "存档明细", subtitle = "按最近更新", accent = p.accent) {
        saves.forEach { save ->
            val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(shape)
                    .background(p.panelAlt.copy(alpha = 0.5f))
                    .clickable { app.openGame(save.id) }
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        save.title,
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        "${app.providerLabel(save.providerId)} · ${save.turns.size} 回合 · ${save.usage.calls} 次调用",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        "${formatTokens(save.usage.totalTokens)} tok",
                        style = MaterialTheme.typography.bodyMedium,
                        color = p.accentBright,
                    )
                    Text(
                        "缓存 ${save.usage.cacheRate?.let { "$it%" } ?: "—"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        HintText("点击任意存档可直接继续游戏。", p)
    }
}

@Composable
private fun TokenMetric(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accent: androidx.compose.ui.graphics.Color,
    p: Palette,
    modifier: Modifier = Modifier,
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(9.dp)
    Row(
        modifier
            .clip(shape)
            .background(accent.copy(alpha = 0.10f))
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(horizontal = 9.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(7.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = p.muted)
            Text(
                value,
                style = MaterialTheme.typography.titleMedium,
                color = p.text,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AppearanceTab(p: Palette) {
    val app = LocalApp.current
    val settings = app.settings
    val modes = listOf(
        "system" to "跟随系统",
        "light" to "浅色",
        "dark" to "深色",
    )
    NeonPanel(p, title = "明暗模式", accent = p.accentBright) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            modes.forEach { (id, label) ->
                Pill(label, p.accent, p, filled = settings.themeMode == id, onClick = {
                    app.saveSettings(app.settings.copy(themeMode = id))
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        HintText("跟随系统会读取设备的深浅色设置；桌面端由系统主题决定。切换后整个应用立即生效。", p)
    }

    NeonPanel(p, title = "界面风格", accent = p.accent) {
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            ThemeStyles.forEach { style ->
                Pill(style.label, p.accent, p, filled = settings.themeStyle == style.id, onClick = {
                    app.saveSettings(app.settings.copy(themeStyle = style.id))
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        val selected = ThemeStyles.firstOrNull { it.id == settings.themeStyle } ?: ThemeStyles.first()
        Text(selected.hint, style = MaterialTheme.typography.bodySmall, color = p.muted)
    }

    NeonPanel(p, title = "字体与字号", accent = p.blue) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            buildList {
                add("sans" to "黑体 · 思源黑体")
                add("serif" to "宋体 · 思源宋体")
                if (app.env.platformName != "Web") add("system" to "系统字体")
            }.forEach { (id, label) ->
                Pill(label, p.blue, p, filled = settings.fontFamilyId == id, onClick = {
                    app.saveSettings(app.settings.copy(fontFamilyId = id))
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        SettingSlider(
            "字号",
            settings.fontSize,
            13f..22f,
            { app.saveSettings(app.settings.copy(fontSize = it)) },
            p,
            steps = 8,
            valueLabel = { "${it.toInt()}sp" },
        )
        SettingSlider(
            "界面密度",
            settings.uiScale,
            0.75f..1.10f,
            { app.saveSettings(app.settings.copy(uiScale = it)) },
            p,
            steps = 6,
            valueLabel = { "${(it * 100).toInt()}%" },
        )
        HintText(
            "字号控制文字大小；界面密度同时缩放按钮、间距、卡片与圆角。默认 90%，觉得元素过大可继续调低。字体文件随应用内置，三端显示一致。",
            p,
        )
    }

    NeonPanel(p, title = "预览", accent = p.gold) {
        Text(
            "雨声落在窗沿。你翻开一页旧档案，纸页上有淡淡的机油味。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pill("安全", p.green, p)
            Pill("风险", p.danger, p)
            PrimaryButton("示例按钮", p) {}
        }
    }

    NeonPanel(p, title = "信息栏停靠", accent = p.blue) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "auto" to "自动",
                "top" to "上方",
                "bottom" to "下方",
                "left" to "左侧",
                "right" to "右侧",
            ).forEach { (id, label) ->
                Pill(label, p.blue, p, filled = settings.panelDock == id, onClick = {
                    app.saveSettings(app.settings.copy(panelDock = id))
                })
            }
        }
        Spacer(Modifier.height(7.dp))
        HintText(
            "自动：宽屏停靠右侧，窄屏隐藏。左侧/右侧为常驻侧栏，上方/下方为常驻信息条；游戏内随时可点开完整面板。",
            p,
        )
    }

    NeonPanel(p, title = "动效", accent = p.accentBright) {
        SettingSwitch(
            "设置页进入 / 退出动画",
            settings.settingsAnimations,
            { app.saveSettings(app.settings.copy(settingsAnimations = it)) },
            p,
            "关闭后设置分类与详情之间直接切换，适合低性能设备或偏好无动画",
        )
        HintText("剧情横向翻页已使用稳定 key 与预加载，减少滑动掉帧。", p)
    }
}

@Composable
private fun ContextTab(p: Palette) {
    val app = LocalApp.current
    val settings = app.settings
    NeonPanel(p, title = "上下文与省流", accent = p.green) {
        SettingSlider(
            "携带最近回合数",
            settings.contextTurns.toFloat(),
            2f..20f,
            { app.saveSettings(app.settings.copy(contextTurns = it.toInt())) },
            p,
            steps = 17,
            valueLabel = { it.toInt().toString() },
        )
        SettingSwitch(
            "自动压缩旧剧情",
            settings.autoSummarize,
            { app.saveSettings(app.settings.copy(autoSummarize = it)) },
            p,
            "把较早回合合并成短档案，避免历史无限增长",
        )
        SettingSlider(
            "每多少回合压缩一次",
            settings.summarizeEvery.toFloat(),
            4f..40f,
            { app.saveSettings(app.settings.copy(summarizeEvery = it.toInt())) },
            p,
            steps = 35,
            valueLabel = { it.toInt().toString() },
        )
        SettingSwitch(
            "开局预热上下文缓存",
            settings.prewarmCache,
            { app.saveSettings(app.settings.copy(prewarmCache = it)) },
            p,
            "新开局先发一次极短请求，让服务商缓存固定提示词；后续回合更容易命中",
        )
        SettingSwitch(
            "显示协议原文",
            settings.showProtocolDebug,
            { app.saveSettings(app.settings.copy(showProtocolDebug = it)) },
            p,
            "在回合卡片下查看 AI 返回的原始 JSON，便于调试世界包",
        )
        Spacer(Modifier.height(8.dp))
        HintText(
            "每次请求 = 固定系统提示词 + 最近 ${settings.contextTurns} 回合 + 前情档案 + 相关设定 + 当前状态。系统提示词不变，可命中前缀缓存。",
            p,
        )
    }
    NeonPanel(p, title = "输出方式", accent = p.accentBright) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "stream" to "逐字输出",
                "whole" to "整段显示",
            ).forEach { (id, label) ->
                Pill(label, p.accentBright, p, filled = settings.outputMode == id, onClick = {
                    app.saveSettings(app.settings.copy(outputMode = id))
                })
            }
        }
        Spacer(Modifier.height(7.dp))
        HintText(
            if (settings.outputMode == "whole") {
                "等待完整回复后一次性显示，适合阅读长段落或网络较慢时减少跳动；回合开始时不会逐字刷新。"
            } else {
                "AI 流式返回，叙事会逐字出现；可在生成过程中看到进度。"
            },
            p,
        )
        HintText("此选择会覆盖 AI 服务商配置里的「流式输出」开关。", p)
    }

    NeonPanel(p, title = "已读剧情浏览", accent = p.blue) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("vertical" to "纵向滚动", "horizontal" to "横向翻页").forEach { (id, label) ->
                Pill(label, p.blue, p, filled = settings.historyLayout == id, onClick = {
                    app.saveSettings(app.settings.copy(historyLayout = id))
                })
            }
        }
        Spacer(Modifier.height(8.dp))
        HintText(
            if (settings.historyLayout == "horizontal") {
                "游戏内一次显示一个回合：左右滑动，或点击「上一轮 / 下一轮」查看已发生的剧情；最新回合仍会自动跟进。"
            } else {
                "游戏内连续滚动全部已发生回合。若屏幕较窄，可改为横向翻页，一次专注一个回合。"
            },
            p,
        )
    }

    NeonPanel(p, title = "新存档默认叙事长度", accent = p.purple) {
        Text(
            "只决定新开存档的初始值；每个存档仍可在创角或游戏菜单中单独修改。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(8.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            NarrativeLengths.all.forEach { spec ->
                Pill(
                    "${spec.label} · ≤${spec.maxChars}字",
                    p.purple,
                    p,
                    filled = settings.defaultNarrativeLength == spec.id,
                    onClick = {
                        app.saveSettings(app.settings.copy(defaultNarrativeLength = spec.id))
                    },
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        HintText(
            "当前：${NarrativeLengths.of(settings.defaultNarrativeLength).hint}。长度会进入系统提示词，直接影响输出 Token。",
            p,
        )
    }

    NeonPanel(p, title = "Token 都花在哪", accent = p.accent) {
        Text(
            "输出端：AI 只返回约 80~150 Token 的紧凑 JSON，而不是 800~1500 Token 的整套 LaTeX 界面。\n" +
                "输入端：不再每回合重发状态卡与完整世界书；旧历史折叠；创角与开局选项本地完成。\n" +
                "保守估计：每回合可省 600~900 Token，长篇游戏省得更多。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
    }
}

@Composable
private fun DataTab(
    p: Palette,
    onExport: (String) -> Unit,
    onImport: () -> Unit,
) {
    val app = LocalApp.current
    var stats by remember { mutableStateOf<String?>(null) }
    var confirmWipe by remember { mutableStateOf(false) }

    LaunchedEffect(app.saves) {
        val all = app.repo.allSaves()
        val turns = all.sumOf { it.turns.size }
        val prompt = all.sumOf { it.usage.promptTokens }
        val completion = all.sumOf { it.usage.completionTokens }
        val saved = all.sumOf { it.usage.savedEstimate }
        stats = "存档 ${all.size} 个 · 回合 $turns · 输入 ${formatTokens(prompt)} / 输出 ${formatTokens(completion)} · 估算节省 ${formatTokens(saved)} Token"
    }

    NeonPanel(p, title = "本地数据", accent = p.accentBright) {
        Text(stats ?: "统计中…", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(6.dp))
        HintText("数据目录：${app.env.dataDir}", p)
        Spacer(Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("导出全部数据", p) {
                app.scope.launch {
                    runCatching { app.exportBundleSuspend() }
                        .onSuccess { onExport(it) }
                        .onFailure { app.notify("导出失败：${it.message ?: "未知错误"}") }
                }
            }
            GhostButton("导入数据", p, onClick = onImport)
        }
        Spacer(Modifier.height(6.dp))
        HintText("整包导出会保留加密世界包的密文，不会把受保护内容还原成明文。", p)
    }

    NeonPanel(p, title = "删除本地数据", accent = p.danger) {
        Text(
            "删除所有存档与自定义世界包，保留 API 配置。操作不可撤销，建议先导出。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(10.dp))
        if (!confirmWipe) {
            GhostButton("清空存档与世界包", p) { confirmWipe = true }
        } else {
            com.novelgame.ai.ui.components.ConfirmRow(
                palette = p,
                message = "确定清空？此操作不可恢复。",
                confirmText = "确认清空",
                onConfirm = {
                    confirmWipe = false
                    app.wipeAll()
                },
                onCancel = { confirmWipe = false },
            )
        }
    }
}

@Composable
private fun ExportDataModal(text: String, p: Palette, onClose: () -> Unit) {
    val app = LocalApp.current
    val clipboard = LocalClipboardManager.current
    Modal("导出数据", p, onClose) {
        Text(
            "已生成 ${text.length} 字符的 JSON。包含存档、自定义世界包与 API 配置（含明文密钥），请妥善保管。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(8.dp))
        DarkField(
            value = text,
            onValueChange = {},
            label = "导出内容（可全选复制）",
            palette = p,
            singleLine = false,
            minLines = 10,
            maxLines = 14,
            monospace = true,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("复制到剪贴板", p) {
                clipboard.setText(AnnotatedString(text))
                app.notify("已复制")
            }
        }
    }
}

@Composable
private fun ImportDataModal(p: Palette, onClose: () -> Unit) {
    val app = LocalApp.current
    val clipboard = LocalClipboardManager.current
    var importText by remember { mutableStateOf("") }
    var includeSettings by remember { mutableStateOf(true) }
    var importMessage by remember { mutableStateOf<String?>(null) }

    Modal("导入数据", p, onClose) {
        Text(
            "粘贴之前从叙界导出的 JSON。导入会合并存档、自定义世界包与加密世界包，可选择是否覆盖当前 API 配置。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(8.dp))
        DarkField(
            value = importText,
            onValueChange = { importText = it },
            label = "粘贴导出数据",
            palette = p,
            singleLine = false,
            minLines = 8,
            maxLines = 12,
            monospace = true,
        )
        Spacer(Modifier.height(6.dp))
        SettingSwitch("同时恢复 API 配置", includeSettings, { includeSettings = it }, p)
        importMessage?.let {
            Spacer(Modifier.height(6.dp))
            Text(it, style = MaterialTheme.typography.bodySmall, color = p.gold)
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("开始导入", p, enabled = importText.isNotBlank()) {
                app.scope.launch {
                    runCatching { app.importBundle(importText, includeSettings) }
                        .onSuccess { res ->
                            importMessage = buildString {
                                append("导入 ${res.packs} 个世界包、${res.saves} 个存档")
                                if (res.settings) append("，已恢复 API 配置")
                                if (res.errors.isNotEmpty()) append("；${res.errors.take(3).joinToString("；")}")
                            }
                            if (res.errors.isEmpty()) app.notify("导入完成")
                        }
                        .onFailure { importMessage = "导入失败：${it.message ?: "未知错误"}" }
                }
            }
            GhostButton("从剪贴板粘贴", p) {
                val clip = clipboard.getText()
                if (clip != null) importText = clip.text
            }
        }
    }
}


@Composable
private fun CloudTab(p: Palette) {
    val app = LocalApp.current
    var cloud by remember { mutableStateOf(app.settings.cloud) }
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<String?>(null) }

    fun persist(): CloudSettings {
        app.saveSettings(app.settings.copy(cloud = cloud))
        return cloud
    }

    NeonPanel(p, title = "同步方式", subtitle = "可选", accent = p.accentBright) {
        Text(
            "不开启也可以正常游戏。开启后，把存档备份到你自己的 WebDAV 或 S3 兼容存储；平台不经过任何中转服务器。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("none" to "关闭", "webdav" to "WebDAV", "s3" to "S3").forEach { (mode, label) ->
                Pill(label, p.accent, p, filled = cloud.mode == mode, onClick = {
                    cloud = cloud.copy(mode = mode)
                    result = null
                })
            }
        }
        SettingSwitch(
            "自动备份",
            cloud.autoBackup,
            { cloud = cloud.copy(autoBackup = it) },
            p,
            "每 3 回合在后台备份一次（下次保存后生效）",
        )
        if (cloud.lastSyncAt > 0) {
            Spacer(Modifier.height(6.dp))
            HintText("上次同步：${formatDate(cloud.lastSyncAt)} · ${cloud.lastSyncMessage}", p)
        }
    }

    if (cloud.mode == "webdav") {
        val w = cloud.webdav
        NeonPanel(p, title = "WebDAV", accent = p.blue) {
            DarkField(w.url, { cloud = cloud.copy(webdav = cloud.webdav.copy(url = it)) }, "服务地址", p, placeholder = "https://dav.example.com/dav")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DarkField(w.username, { cloud = cloud.copy(webdav = cloud.webdav.copy(username = it)) }, "用户名", p, Modifier.weight(1f))
                DarkField(w.password, { cloud = cloud.copy(webdav = cloud.webdav.copy(password = it)) }, "密码", p, Modifier.weight(1f), password = true)
            }
            Spacer(Modifier.height(8.dp))
            DarkField(w.remoteDir, { cloud = cloud.copy(webdav = cloud.webdav.copy(remoteDir = it)) }, "远程目录", p, placeholder = "Xujie")
        }
    }

    if (cloud.mode == "s3") {
        val s = cloud.s3
        NeonPanel(p, title = "S3 兼容存储", accent = p.gold) {
            DarkField(s.endpoint, { cloud = cloud.copy(s3 = cloud.s3.copy(endpoint = it)) }, "Endpoint", p, placeholder = "https://s3.bitiful.net")
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DarkField(s.bucket, { cloud = cloud.copy(s3 = cloud.s3.copy(bucket = it)) }, "Bucket", p, Modifier.weight(1f))
                DarkField(s.region, { cloud = cloud.copy(s3 = cloud.s3.copy(region = it)) }, "Region", p, Modifier.weight(1f), placeholder = "auto")
            }
            Spacer(Modifier.height(8.dp))
            DarkField(s.accessKey, { cloud = cloud.copy(s3 = cloud.s3.copy(accessKey = it)) }, "Access Key", p)
            Spacer(Modifier.height(8.dp))
            DarkField(s.secretKey, { cloud = cloud.copy(s3 = cloud.s3.copy(secretKey = it)) }, "Secret Key", p, password = true)
            Spacer(Modifier.height(8.dp))
            DarkField(s.prefix, { cloud = cloud.copy(s3 = cloud.s3.copy(prefix = it)) }, "对象前缀", p, placeholder = "xujie")
            Spacer(Modifier.height(4.dp))
            SettingSwitch("Path-style URL", s.pathStyle, { cloud = cloud.copy(s3 = cloud.s3.copy(pathStyle = it)) }, p, "多数自建/兼容服务建议开启")
        }
    }

    NeonPanel(p, title = "操作", accent = p.accent) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("保存配置", p) {
                persist()
                app.notify("同步配置已保存")
            }
            PrimaryButton(if (busy) "请稍候…" else "测试连接", p, enabled = !busy && cloud.mode != "none") {
                busy = true
                result = null
                app.scope.launch {
                    persist()
                    val outcome = app.testCloud()
                    result = (if (outcome.ok) "✓ " else "✗ ") + outcome.message
                    busy = false
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton("立即备份", p, enabled = !busy && cloud.mode != "none") {
                busy = true
                result = null
                app.scope.launch {
                    persist()
                    val outcome = app.backupNow()
                    result = (if (outcome.ok) "✓ " else "✗ ") + outcome.message
                    busy = false
                }
            }
            GhostButton("从云端恢复", p, enabled = !busy && cloud.mode != "none") {
                busy = true
                result = null
                app.scope.launch {
                    persist()
                    val outcome = app.restoreNow()
                    result = (if (outcome.ok) "✓ " else "✗ ") + outcome.message
                    busy = false
                }
            }
        }
        result?.let {
            Spacer(Modifier.height(8.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = if (it.startsWith("✓")) p.green else p.gold,
            )
        }
        Spacer(Modifier.height(8.dp))
        HintText(
            "WebDAV 使用 Basic Auth，会自动创建远程目录与 saves/、packs/ 子目录；S3 使用 SigV4（兼容缤纷云、MinIO、Cloudflare R2 等）。备份包含存档、自定义世界包，以及外观 / 上下文 / 服务商公开参数等用户设置；API Key、自定义鉴权头与云同步密码不会上传。从云端恢复时密钥保留本机值。",
            p,
        )
    }
}

@Composable
private fun UpdateTab(p: Palette) {
    val app = LocalApp.current
    val cfg = app.settings.update
    val info = app.updateInfo

    fun persist(next: com.novelgame.ai.core.model.UpdateSettings) {
        app.saveSettings(app.settings.copy(update = next))
    }

    NeonPanel(p, title = "当前版本", accent = p.accentBright) {
        Text(
            "v${com.novelgame.ai.core.BuildInfo.DISPLAY}",
            style = MaterialTheme.typography.titleMedium,
            color = p.accentBright,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(3.dp))
        HintText("${app.platformLabel()} · 更新源：${cfg.repo}", p)
    }

    NeonPanel(p, title = "更新渠道", accent = p.green) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("stable" to "正式版", "beta" to "测试版").forEach { (id, label) ->
                Pill(label, p.green, p, filled = cfg.channel == id, onClick = {
                    persist(cfg.copy(channel = id))
                    app.clearUpdateState()
                })
            }
        }
        Spacer(Modifier.height(6.dp))
        SettingSwitch(
            "启动时自动检查更新",
            cfg.autoCheck,
            { persist(cfg.copy(autoCheck = it)) },
            p,
            "每 12 小时最多检查一次；发现新版本后在应用内提示",
        )
        HintText("正式版只显示非预发布版本；测试版会包含 GitHub 上标记为 pre-release 的版本。", p)
    }

    NeonPanel(p, title = "国内加速", accent = p.gold) {
        SettingSwitch(
            "GitHub 链接使用加速前缀",
            cfg.useAcceleration,
            { persist(cfg.copy(useAcceleration = it)) },
            p,
            "检查更新失败时会自动尝试加速地址；下载链接也会加上前缀",
        )
        Spacer(Modifier.height(4.dp))
        DarkField(
            value = cfg.accelerator,
            onValueChange = { persist(cfg.copy(accelerator = it)) },
            label = "加速前缀",
            palette = p,
            placeholder = "https://ghfast.top/",
        )
        Spacer(Modifier.height(4.dp))
        HintText("最终地址 = 前缀 + 原始 GitHub 链接。可换成你自己的反向代理，例如 https://your-proxy/。", p)
        Spacer(Modifier.height(6.dp))
        DarkField(
            value = cfg.repo,
            onValueChange = { persist(cfg.copy(repo = it)) },
            label = "GitHub 仓库",
            palette = p,
            placeholder = "owner/repo",
        )
    }

    NeonPanel(p, title = "检查更新", accent = p.accent) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                if (app.updateChecking) "检查中…" else "检查更新",
                p,
                enabled = !app.updateChecking,
                icon = Icons.Outlined.Refresh,
            ) {
                app.scope.launch { app.checkUpdates(manual = true) }
            }
            GhostButton("打开发布页", p, enabled = info != null, icon = Icons.AutoMirrored.Outlined.OpenInNew) {
                app.openReleasePage()
            }
        }
        app.updateMessage?.let {
            Spacer(Modifier.height(7.dp))
            Text(
                it,
                style = MaterialTheme.typography.bodySmall,
                color = if (it.contains("失败")) p.gold else p.green,
            )
        }
        if (info != null) {
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    info.name.ifBlank { info.tag },
                    style = MaterialTheme.typography.titleMedium,
                    color = p.accentBright,
                    modifier = Modifier.weight(1f),
                )
                if (info.prerelease) Pill("测试版", p.gold, p)
            }
            Text(info.tag, style = MaterialTheme.typography.labelSmall, color = p.muted)
            if (info.notes.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    info.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = p.text,
                    maxLines = 12,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            val downloadLabel = when (app.env.platformName) {
                "Android" -> "下载 APK"
                "Windows" -> "下载 Windows 包"
                else -> "下载网页包"
            }
            val actionLabel = if (app.env.installUpdate != null) {
                when (app.env.platformName) {
                    "Android" -> "下载并安装"
                    "Windows" -> "下载并更新"
                    else -> "下载更新包"
                }
            } else downloadLabel
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PrimaryButton(
                    if (app.updateDownloading) "下载中…" else actionLabel,
                    p,
                    enabled = !app.updateDownloading,
                    icon = Icons.Outlined.Download,
                ) {
                    app.scope.launch { app.installUpdateNow() }
                }
                GhostButton("跳过此版本", p) { app.skipUpdate(info.tag) }
            }
            if (app.updateDownloading) {
                Spacer(Modifier.height(7.dp))
                LinearProgressIndicator(
                    progress = { app.updateProgress },
                    modifier = Modifier.fillMaxWidth(),
                    color = p.accentBright,
                    trackColor = p.panelAlt,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "已下载 ${(app.updateProgress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
            app.updateInstallMessage?.let {
                Spacer(Modifier.height(6.dp))
                Text(
                    it,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (it.contains("失败")) p.danger else p.green,
                )
            }
            Spacer(Modifier.height(5.dp))
            HintText(
                when {
                    app.env.platformName == "Windows" && app.env.installUpdate != null ->
                        "应用内下载 ZIP 后解压并启动替换脚本；会关闭当前窗口，由脚本覆盖应用目录并重启。开发运行时只保存到下载目录。更新前建议先导出存档。"
                    app.env.platformName == "Android" && app.env.installUpdate != null ->
                        "应用内下载 APK 后直接调用系统安装器，按提示确认安装；需要允许本应用安装未知来源应用。"
                    app.env.platformName == "Web" ->
                        "网页端受浏览器限制，无法自动替换；应用内下载后会由浏览器保存更新包。"
                    else ->
                        "下载更新包后按平台提示安装；更新前建议先导出存档。"
                },
                p,
            )
        }
    }
}

@Composable
private fun LogsTab(p: Palette) {
    val app = LocalApp.current
    val clipboard = LocalClipboardManager.current
    var level by remember { mutableStateOf("INFO") }
    var query by remember { mutableStateOf("") }
    var confirmClear by remember { mutableStateOf(false) }
    val shown = AppLog.snapshot(level, query).takeLast(200).asReversed()

    NeonPanel(p, title = "运行日志", subtitle = "${AppLog.entries.size} 条", accent = p.accentBright) {
        Text(
            "记录启动环境、导航、存档操作、AI 请求耗时与错误。日志不包含 API Key；反馈问题时请附上诊断报告。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            listOf("DEBUG", "INFO", "WARN", "ERROR").forEach { lv ->
                Pill(lv, if (lv == "ERROR") p.danger else p.accent, p, filled = level == lv) { level = lv }
            }
        }
        Spacer(Modifier.height(6.dp))
        DarkField(
            value = query,
            onValueChange = { query = it },
            label = "搜索标签或内容",
            palette = p,
            placeholder = "例如：WebDAV、备份、回合",
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("复制诊断信息", p) {
                clipboard.setText(AnnotatedString(AppLog.diagnostics(app.settings, app.platformLabel(), app.env.dataDir)))
                app.notify("诊断信息已复制")
            }
            GhostButton("清空日志", p) { confirmClear = true }
        }
        if (confirmClear) {
            Spacer(Modifier.height(8.dp))
            com.novelgame.ai.ui.components.ConfirmRow(
                palette = p,
                message = "清空本机运行日志？此操作不可恢复。",
                confirmText = "确认清空",
                onConfirm = {
                    AppLog.clear()
                    AppLog.warn("log", "用户清空了历史日志")
                    confirmClear = false
                },
                onCancel = { confirmClear = false },
            )
        }
    }

    NeonPanel(p, title = "日志明细", subtitle = "最近 ${shown.size} 条", accent = p.blue) {
        if (shown.isEmpty()) {
            HintText("当前筛选条件下没有日志。", p)
        }
        shown.forEach { entry ->
            Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        com.novelgame.ai.core.util.formatDate(entry.ts),
                        style = MaterialTheme.typography.labelSmall,
                        color = p.muted,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        entry.level,
                        style = MaterialTheme.typography.labelSmall,
                        color = when (entry.level) {
                            "ERROR" -> p.danger
                            "WARN" -> p.gold
                            else -> p.green
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("[${entry.tag}]", style = MaterialTheme.typography.labelSmall, color = p.accentBright)
                }
                Text(
                    entry.message.take(900),
                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = LocalAppFont.current, fontSize = 11.sp),
                    color = p.text,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutTab(
    p: Palette,
    openLogs: () -> Unit = {},
    onShowTerms: () -> Unit = {},
) {
    val app = LocalApp.current
    val clipboard = LocalClipboardManager.current
    var showPrinciples by remember { mutableStateOf(false) }
    var showTech by remember { mutableStateOf(false) }
    val github = "https://github.com/TheTianQiong/NovelGameWithAI"

    NeonPanel(
        p,
        title = "叙界 · Xujie",
        subtitle = "v${com.novelgame.ai.core.BuildInfo.DISPLAY}",
        accent = p.accentBright,
    ) {
        Text(
            "一个由你自备 AI 驱动的三端文字游戏平台。网页端、Windows 桌面端、安卓端同一套 Kotlin 代码；桌面与手机端使用 Skia 原生渲染，不使用 Electron / WebView。",
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(Modifier.height(8.dp))
        HintText("当前平台：${app.platformLabel()} · 数据目录：${app.env.dataDir}", p)
        Spacer(Modifier.height(4.dp))
        HintText("构建信息：${app.env.systemInfo.ifBlank { "未提供" }}", p)
    }

    NeonPanel(p, title = "GitHub 项目", subtitle = "公开仓库", accent = p.blue) {
        Text(
            "TheTianQiong / NovelGameWithAI",
            style = MaterialTheme.typography.titleMedium,
            color = p.accentBright,
        )
        Spacer(Modifier.height(3.dp))
        HintText("源码、Issue、Release、更新资产与文档都在 GitHub。", p)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("打开项目", p, icon = Icons.AutoMirrored.Outlined.OpenInNew) {
                app.openExternalUrl(github)
            }
            GhostButton("最新版本", p, icon = Icons.Outlined.Download) {
                app.openExternalUrl("$github/releases/latest")
            }
        }
        Spacer(Modifier.height(6.dp))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            GhostButton("问题反馈", p, icon = Icons.AutoMirrored.Outlined.OpenInNew) {
                app.openExternalUrl("$github/issues")
            }
            GhostButton("查看使用条款", p, icon = Icons.AutoMirrored.Outlined.MenuBook) {
                onShowTerms()
            }
            HintText("条款 v${Terms.VERSION}", p)
        }
    }

    CollapsibleInfoPanel(
        p = p,
        title = "设计原则",
        accent = p.green,
        expanded = showPrinciples,
        onToggle = { showPrinciples = !showPrinciples },
    ) {
        Text(
            "· 数据主权：对话与密钥只在本机，或你自己的 WebDAV / S3。\n" +
                "· 省 Token：本地渲染界面、增量数值、历史压缩、设定检索、固定提示词缓存。\n" +
                "· 可扩展：世界包是普通 JSON，任何题材都能接入；无需改客户端。\n" +
                "· 不内置模型：没有隐藏服务端，也没有统一账号。\n" +
                "· 世界会死人：等级压制、资源枯竭与失败都真实结算。",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
    }

    CollapsibleInfoPanel(
        p = p,
        title = "技术栈",
        accent = p.accent,
        expanded = showTech,
        onToggle = { showTech = !showTech },
    ) {
        Text(
            "Kotlin Multiplatform · Compose Multiplatform 1.8 · kotlinx.serialization · Coroutines\n" +
                "存储：本地文件（桌面/安卓）/ IndexedDB（网页）\n" +
                "同步：WebDAV、S3 SigV4（纯 Kotlin SHA-256/HMAC）\n" +
                "世界包加密：ChaCha20 + HMAC-SHA256（纯 Kotlin）\n" +
                "AI：OpenAI 兼容 / Anthropic / Gemini，支持流式 SSE\n" +
                "字体内置：Noto Sans SC / Noto Serif SC 子集（SIL OFL 1.1）\n" +
                "图表：本地 Skia 绘制，AI 仅返回图表数据\n" +
                "日志：本地 JSON Lines，自动脱敏",
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
    }

    NeonPanel(p, title = "反馈与诊断", accent = p.gold) {
        Text(
            "遇到报错、同步失败或显示异常时，先到「运行日志」查看最近的 ERROR / WARN；反馈时请附上版本号、平台、复现步骤与诊断信息。",
            style = MaterialTheme.typography.bodySmall,
            color = p.text,
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("复制诊断信息", p) {
                clipboard.setText(AnnotatedString(AppLog.diagnostics(app.settings, app.platformLabel(), app.env.dataDir)))
                app.notify("诊断信息已复制，可直接粘贴到反馈中")
            }
            GhostButton("查看运行日志", p, onClick = openLogs)
        }
        Spacer(Modifier.height(5.dp))
        HintText("诊断信息自动脱敏，不包含 API Key、Authorization 头或云同步密码。", p)
    }
}

@Composable
private fun CollapsibleInfoPanel(
    p: Palette,
    title: String,
    accent: androidx.compose.ui.graphics.Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    NeonPanel(
        p,
        title = title,
        subtitle = if (expanded) "收起" else "展开",
        accent = accent,
        subtitleOnClick = onToggle,
    ) {
        GhostButton(
            if (expanded) "收起" else "展开",
            p,
            icon = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
            onClick = onToggle,
        )
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column {
                Spacer(Modifier.height(6.dp))
                content()
            }
        }
    }
}

private fun formatTwo(v: Float): String {
    val scaled = (v * 100).toInt()
    val frac = (kotlin.math.abs(scaled) % 100).toString().padStart(2, '0')
    return "${scaled / 100}.$frac"
}
