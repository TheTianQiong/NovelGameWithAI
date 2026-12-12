package com.novelgame.ai.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.novelgame.ai.ui.theme.Palette

@Composable
fun NeonPanel(
    palette: Palette,
    modifier: Modifier = Modifier,
    title: String? = null,
    accent: Color = palette.accent,
    subtitle: String? = null,
    subtitleOnClick: (() -> Unit)? = null,
    contentPadding: PaddingValues = PaddingValues(13.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = RoundedCornerShape(12.dp)
    Column(
        modifier
            .clip(shape)
            .background(palette.panel.copy(alpha = 0.92f))
            .border(BorderStroke(1.dp, accent.copy(alpha = 0.42f)), shape)
    ) {
        if (title != null) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.30f), accent.copy(alpha = 0.04f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                Spacer(Modifier.width(7.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (subtitle != null) {
                    Spacer(Modifier.width(7.dp))
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.muted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.then(
                            if (subtitleOnClick != null) Modifier.clickable { subtitleOnClick() } else Modifier
                        ),
                    )
                }
            }
            DividerLine(palette)
        }
        Column(Modifier.padding(contentPadding), content = content)
    }
}

@Composable
fun DividerLine(palette: Palette, modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(palette.border.copy(alpha = 0.75f)))
}

@Composable
fun Pill(
    text: String,
    color: Color,
    palette: Palette,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
) {
    val contentColor = if (filled) palette.bg else color
    Row(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) color else color.copy(alpha = 0.12f))
            .border(1.dp, color.copy(alpha = if (filled) 1f else 0.45f), RoundedCornerShape(50))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(13.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            color = contentColor,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
        )
    }
}

@Composable
fun PrimaryButton(
    text: String,
    palette: Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    val contentColor = if (enabled) palette.bg else palette.muted
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = palette.accentBright.copy(alpha = 0.92f),
            contentColor = palette.bg,
            disabledContainerColor = palette.border,
            disabledContentColor = palette.muted,
        ),
        contentPadding = PaddingValues(horizontal = 15.dp, vertical = 7.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(15.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, color = contentColor, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun GhostButton(
    text: String,
    palette: Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    TextButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        shape = RoundedCornerShape(8.dp),
    ) {
        if (icon != null) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) palette.text else palette.muted,
                modifier = Modifier.size(15.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (enabled) palette.text else palette.muted,
        )
    }
}

@Composable
fun IconAction(
    icon: ImageVector,
    description: String,
    palette: Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color? = null,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(32.dp)
            .clip(RoundedCornerShape(8.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = when {
                !enabled -> palette.muted.copy(alpha = 0.4f)
                tint != null -> tint
                else -> palette.text
            },
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun IconPrimary(
    icon: ImageVector,
    description: String,
    palette: Palette,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (enabled) palette.accentBright.copy(alpha = 0.92f) else palette.border)
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon,
            contentDescription = description,
            tint = if (enabled) palette.bg else palette.muted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
fun StatBar(
    label: String,
    value: Int,
    max: Int,
    color: Color,
    track: Color,
    modifier: Modifier = Modifier,
) {
    val fraction = if (max <= 0) 0f else (value.toFloat() / max).coerceIn(0f, 1f)
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            modifier = Modifier.widthIn(min = 52.dp),
            style = MaterialTheme.typography.labelSmall,
        )
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier
                .weight(1f)
                .height(9.dp)
                .clip(RoundedCornerShape(5.dp))
                .background(track)
        ) {
            Box(
                Modifier
                    .fillMaxHeight()
                    .fillMaxWidth(fraction)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Brush.horizontalGradient(listOf(color.copy(alpha = 0.65f), color)))
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "$value/$max",
            style = MaterialTheme.typography.labelSmall,
            color = color,
        )
    }
}

@Composable
fun Modal(
    title: String,
    palette: Palette,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = palette.accent,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0xC806080B)),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(12.dp)
        Column(
            modifier
                .widthIn(max = 720.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.9f)
                .padding(horizontal = 12.dp)
                .clip(shape)
                .background(palette.panel)
                .border(BorderStroke(1.dp, accent.copy(alpha = 0.55f)), shape)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent.copy(alpha = 0.32f), accent.copy(alpha = 0.05f), Color.Transparent)
                        )
                    )
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(5.dp).clip(RoundedCornerShape(3.dp)).background(accent))
                Spacer(Modifier.width(7.dp))
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Text("本地界面", style = MaterialTheme.typography.labelSmall, color = palette.muted)
            }
            DividerLine(palette)
            Column(
                Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(13.dp),
                content = content,
            )
            DividerLine(palette)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                GhostButton("关闭", palette, onClick = onClose)
            }
        }
    }
}

@Composable
fun ConfirmRow(
    palette: Palette,
    message: String,
    confirmText: String,
    danger: Boolean = true,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    Column {
        Text(message, style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.height(11.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            PrimaryButton(
                text = confirmText,
                palette = palette,
                onClick = onConfirm,
            )
            GhostButton("取消", palette, onClick = onCancel)
        }
    }
}

@Composable
fun ToastHost(message: String?, palette: Palette) {
    if (message == null) return
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
        Surface(
            color = palette.panelAlt,
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, palette.accent.copy(alpha = 0.5f)),
            modifier = Modifier.padding(bottom = 20.dp, start = 16.dp, end = 16.dp),
        ) {
            Text(
                message,
                Modifier.padding(horizontal = 13.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

@Composable
fun LoadingOverlay(palette: Palette, text: String = "处理中…") {
    Box(
        Modifier.fillMaxSize().background(Color(0xA6080A0F)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            CircularProgressIndicator(color = palette.accentBright, strokeWidth = 2.dp)
            Spacer(Modifier.height(10.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, color = palette.muted)
        }
    }
}

@Composable
fun SectionLabel(text: String, palette: Palette, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(4.dp).clip(RoundedCornerShape(2.dp)).background(palette.accentBright))
        Spacer(Modifier.width(6.dp))
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = palette.accentBright,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
fun HintText(text: String, palette: Palette, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier = modifier,
        style = MaterialTheme.typography.bodySmall,
        color = palette.muted,
    )
}
