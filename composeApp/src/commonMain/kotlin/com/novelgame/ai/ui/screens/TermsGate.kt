package com.novelgame.ai.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.novelgame.ai.core.model.Terms
import com.novelgame.ai.ui.components.GhostButton
import com.novelgame.ai.ui.components.HintText
import com.novelgame.ai.ui.components.PrimaryButton
import com.novelgame.ai.ui.theme.Palette

@Composable
fun TermsGate(
    p: Palette,
    declined: Boolean,
    onAgree: () -> Unit,
    onDecline: () -> Unit,
) {
    Box(
        Modifier.fillMaxSize().background(Color(0xF0080B11)),
        contentAlignment = Alignment.Center,
    ) {
        val shape = RoundedCornerShape(14.dp)
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .fillMaxHeight(0.92f)
                .padding(horizontal = 14.dp)
                .clip(shape)
                .background(p.panel)
                .border(1.dp, p.accentBright.copy(alpha = 0.55f), shape),
        ) {
            Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text(
                    Terms.TITLE,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = p.accentBright,
                )
                Spacer(Modifier.height(2.dp))
                HintText("版本 ${Terms.VERSION} · 请阅读并选择是否同意", p)
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
            if (declined) {
                Column(
                    Modifier.weight(1f).padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        "你已拒绝使用条款，应用将退出。",
                        style = MaterialTheme.typography.titleMedium,
                        color = p.danger,
                    )
                    Spacer(Modifier.height(6.dp))
                    HintText("如果窗口没有自动关闭，请手动关闭本应用。", p)
                }
            } else {
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    SelectionContainer {
                        Column(
                            Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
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
            Box(Modifier.fillMaxWidth().height(1.dp).background(p.border))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (declined) {
                    GhostButton("退出", p, onClick = onDecline)
                } else {
                    GhostButton("不同意并退出", p, onClick = onDecline)
                    Spacer(Modifier.width(8.dp))
                    PrimaryButton("同意并继续", p, onClick = onAgree)
                }
            }
        }
    }
}
