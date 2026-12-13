package com.novelgame.ai.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.core.model.ProviderConfig
import com.novelgame.ai.ui.theme.Palette

/**
 * 存档级 AI 服务商选择。已有回合时，更换前会提示前缀缓存失效带来的费用风险。
 */
@Composable
fun ProviderPicker(
    p: Palette,
    providers: List<ProviderConfig>,
    currentProviderId: String,
    defaultProviderId: String,
    hasTurns: Boolean,
    onClose: () -> Unit,
    onPick: (String) -> Unit,
) {
    var pending by remember { mutableStateOf<String?>(null) }
    val currentEffective = currentProviderId.ifBlank { defaultProviderId }

    fun request(id: String, effectiveId: String) {
        if (hasTurns && effectiveId != currentEffective) {
            pending = id
        } else {
            onPick(id)
        }
    }

    Modal("选择 AI 服务商", p, onClose, accent = p.accentBright) {
        Text(
            if (currentProviderId.isBlank()) {
                "此存档当前跟随默认服务商。选择后会固定使用该服务商，直到再次更换。"
            } else {
                "此存档已固定服务商。可以改回跟随默认，或选择其他服务商。"
            },
            style = MaterialTheme.typography.bodySmall,
            color = p.muted,
        )
        Spacer(Modifier.height(10.dp))

        val target = pending
        if (target != null) {
            NeonPanel(p, accent = p.gold, title = "中途更换服务商") {
                Text(
                    "当前存档已有 ${if (hasTurns) "剧情回合" else "内容"}。更换后，新服务商的提示词前缀缓存尚未建立，" +
                        "接下来若干回合可能产生更多未缓存输入 Token，费用会上升；不同模型的文风与判定也可能不连续。",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.text,
                )
                Spacer(Modifier.height(9.dp))
                ConfirmRow(
                    palette = p,
                    message = "仍要更换为「${providerName(providers, target, defaultProviderId)}」吗？",
                    confirmText = "确认更换",
                    danger = false,
                    onConfirm = {
                        pending = null
                        onPick(target)
                    },
                    onCancel = { pending = null },
                )
            }
            Spacer(Modifier.height(10.dp))
        }

        ProviderOption(
            p = p,
            title = "跟随默认",
            subtitle = "当前默认：${providers.firstOrNull { it.id == defaultProviderId }?.name ?: "未配置"}",
            selected = currentProviderId.isBlank(),
            current = currentEffective == defaultProviderId,
            configured = true,
            onClick = { request("", defaultProviderId) },
        )

        Spacer(Modifier.height(6.dp))
        providers.forEach { provider ->
            ProviderOption(
                p = p,
                title = provider.name,
                subtitle = "${providerKind(provider.kind)} · ${provider.model.ifBlank { "未填写模型" }}",
                selected = currentProviderId == provider.id,
                current = currentEffective == provider.id,
                configured = provider.apiKey.isNotBlank() ||
                    provider.baseUrl.contains("localhost") ||
                    provider.baseUrl.contains("127.0.0.1"),
                isDefault = provider.id == defaultProviderId,
                onClick = { request(provider.id, provider.id) },
            )
            Spacer(Modifier.height(6.dp))
        }

        Spacer(Modifier.height(10.dp))
        HintText(
            "提示：新开存档时可以选择 AI；设置中的「默认」只影响跟随默认的存档。API Key 始终只保存在本机。",
            p,
        )
    }
}

@Composable
private fun ProviderOption(
    p: Palette,
    title: String,
    subtitle: String,
    selected: Boolean,
    current: Boolean,
    configured: Boolean,
    isDefault: Boolean = false,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(9.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (current) p.accentBright.copy(alpha = 0.10f) else p.panelAlt.copy(alpha = 0.5f))
            .border(1.dp, if (current) p.accentBright.copy(alpha = 0.65f) else p.border, shape)
            .clickable { onClick() }
            .padding(horizontal = 10.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(p.accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Outlined.SmartToy, contentDescription = null, tint = p.accentBright, modifier = Modifier.size(17.dp))
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (isDefault) {
                    Spacer(Modifier.width(5.dp))
                    Pill("默认", p.green, p)
                }
                if (current) {
                    Spacer(Modifier.width(5.dp))
                    Pill("使用中", p.accentBright, p)
                }
            }
            Text(
                subtitle + if (configured) "" else " · 未配置 Key",
                style = MaterialTheme.typography.labelSmall,
                color = if (configured) p.muted else p.gold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (selected) {
            Icon(Icons.Outlined.Check, contentDescription = null, tint = p.green, modifier = Modifier.size(19.dp))
        }
    }
}

private fun providerKind(kind: String): String = when (kind) {
    "anthropic" -> "Anthropic"
    "gemini" -> "Gemini"
    else -> "OpenAI 兼容"
}

private fun providerName(providers: List<ProviderConfig>, id: String, defaultProviderId: String): String {
    if (id.isBlank()) {
        return "默认 · ${providers.firstOrNull { it.id == defaultProviderId }?.name ?: "未配置"}"
    }
    return providers.firstOrNull { it.id == id }?.name ?: id
}
