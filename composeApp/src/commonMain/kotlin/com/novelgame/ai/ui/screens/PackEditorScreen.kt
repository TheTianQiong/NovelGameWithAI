package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelgame.ai.app.LocalApp
import com.novelgame.ai.app.Screen
import com.novelgame.ai.core.model.WorldPack
import com.novelgame.ai.core.model.validate
import com.novelgame.ai.core.util.AppJson
import com.novelgame.ai.core.util.PrettyJson
import com.novelgame.ai.core.util.newId
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.IconAction
import com.novelgame.ai.ui.components.Pill
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.theme.DefaultPalette
import com.novelgame.ai.ui.theme.LocalPalette
import com.novelgame.ai.ui.theme.LocalAppFont
import kotlinx.serialization.json.JsonElement

@Composable
fun PackEditorScreen(initial: WorldPack?, startText: String) {
    val app = LocalApp.current
    val p = LocalPalette.current
    val clipboard = LocalClipboardManager.current
    var text by remember(initial?.id, startText) {
        mutableStateOf(
            startText.ifBlank {
                initial?.let { app.packJson(it) } ?: ""
            }
        )
    }
    var message by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    val scroll = rememberScrollState()

    val preview = remember(text) {
        runCatching {
            val pack = AppJson.decodeFromString<WorldPack>(text)
            pack to pack.validate()
        }.getOrNull()
    }

    if (initial?.sealed == true) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            Text(
                "受保护的世界包",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold,
                color = p.gold,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "「${initial.name}」是加密导入的世界包，只能游玩，不能在应用内查看、编辑或导出明文。请使用作者保留的原始 JSON 源文件进行修改。",
                style = MaterialTheme.typography.bodyMedium,
                color = p.text,
            )
            Spacer(Modifier.height(12.dp))
            GhostButton("返回", p) { app.back() }
        }
        return
    }

    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Outlined.ArrowBack, "返回", p) { app.back() }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (initial == null) "新建世界包" else "编辑世界包",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    "保存后立即生效；内置包会被同 id 的本地版本覆盖",
                    style = MaterialTheme.typography.labelSmall,
                    color = p.muted,
                )
            }
            if (preview != null) {
                Pill(preview.first.name.ifBlank { "未命名" }, p.accentBright, p)
            }
        }

        Column(
            Modifier.weight(1f).padding(horizontal = 16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                PrimaryButton("保存并导入", p) {
                    error = null
                    message = null
                    val pack = runCatching { AppJson.decodeFromString<WorldPack>(text) }.getOrElse {
                        error = "JSON 解析失败：${it.message?.take(180) ?: "格式错误"}"
                        return@PrimaryButton
                    }
                    val withId = if (pack.id.isBlank()) pack.copy(id = newId("pack_")) else pack
                    val validation = withId.validate()
                    if (!validation.ok) {
                        error = validation.errors.joinToString("；")
                        return@PrimaryButton
                    }
                    app.savePack(withId) { err ->
                        if (err == null) {
                            app.navigate(Screen.Packs)
                        } else {
                            error = err
                        }
                    }
                }
                GhostButton("格式化", p) {
                    error = null
                    runCatching {
                        val element = AppJson.parseToJsonElement(text)
                        text = PrettyJson.encodeToString(JsonElement.serializer(), element)
                        message = "已格式化"
                    }.onFailure {
                        error = "无法格式化：${it.message?.take(120)}"
                    }
                }
                GhostButton("复制", p) {
                    clipboard.setText(AnnotatedString(text))
                    app.notify("已复制世界包 JSON")
                }
                GhostButton("粘贴", p) {
                    val clip = clipboard.getText()
                    if (clip != null) {
                        text = clip.text
                        message = "已粘贴"
                    }
                }
            }

            val warnings = preview?.second?.warnings.orEmpty()
            val errors = preview?.second?.errors.orEmpty()
            if (errors.isNotEmpty()) {
                Text("错误：${errors.joinToString("；")}", style = MaterialTheme.typography.bodySmall, color = p.danger)
            } else if (warnings.isNotEmpty()) {
                Text("提醒：${warnings.joinToString("；")}", style = MaterialTheme.typography.bodySmall, color = p.gold)
            } else if (preview != null) {
                Text("结构校验通过", style = MaterialTheme.typography.bodySmall, color = p.green)
            }

            Box(
                Modifier
                    .fillMaxWidth()
                    .height(520.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.panel.copy(alpha = 0.92f))
                    .border(1.dp, p.border, RoundedCornerShape(12.dp))
                    .padding(12.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { text = it; message = null },
                    modifier = Modifier.fillMaxSize().verticalScroll(scroll),
                    textStyle = TextStyle(
                        fontFamily = LocalAppFont.current,
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = p.text,
                    ),
                    cursorBrush = SolidColor(p.accentBright),
                )
            }

            error?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = p.danger)
            }
            message?.let {
                Text(it, style = MaterialTheme.typography.bodySmall, color = p.green)
            }
            HintText(
                "最少需要：id、name、rules、creation、stats、attributes、resources。opening 可选；没有开场时首次进入会调用 AI 生成。",
                p,
            )
            Spacer(Modifier.height(16.dp))
        }
    }
}
