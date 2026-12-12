package com.novelgame.ai.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.novelgame.ai.ui.theme.LocalAppFont
import com.novelgame.ai.ui.theme.Palette

@Composable
fun DarkField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    palette: Palette,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    singleLine: Boolean = true,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else 8,
    password: Boolean = false,
    enabled: Boolean = true,
    monospace: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        label = { Text(label, style = MaterialTheme.typography.labelSmall, color = palette.muted) },
        placeholder = {
            if (placeholder.isNotBlank()) {
                Text(placeholder, style = MaterialTheme.typography.bodySmall, color = palette.muted.copy(alpha = 0.65f))
            }
        },
        enabled = enabled,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
            color = palette.text,
            fontFamily = LocalAppFont.current,
            fontSize = if (monospace) 13.sp else 14.sp,
        ),
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = keyboardOptions,
        shape = RoundedCornerShape(9.dp),
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = palette.accentBright.copy(alpha = 0.8f),
            unfocusedBorderColor = palette.border,
            focusedLabelColor = palette.accentBright,
            unfocusedLabelColor = palette.muted,
            cursorColor = palette.accentBright,
            focusedContainerColor = palette.panelAlt.copy(alpha = 0.55f),
            unfocusedContainerColor = palette.panelAlt.copy(alpha = 0.35f),
            disabledContainerColor = palette.panelAlt.copy(alpha = 0.2f),
            errorBorderColor = palette.danger,
        ),
    )
}

@Composable
fun SettingSwitch(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
    palette: Palette,
    subtitle: String? = null,
) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.muted)
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.bg,
                checkedTrackColor = palette.accentBright,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.panelAlt,
                uncheckedBorderColor = palette.border,
            ),
        )
    }
}

@Composable
fun SettingSlider(
    title: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
    palette: Palette,
    steps: Int = 0,
    valueLabel: (Float) -> String = { it.toString() },
) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(valueLabel(value), style = MaterialTheme.typography.labelLarge, color = palette.accentBright)
        }
        Slider(
            value = value.coerceIn(range.start, range.endInclusive),
            onValueChange = onChange,
            valueRange = range,
            steps = steps,
            colors = SliderDefaults.colors(
                thumbColor = palette.accentBright,
                activeTrackColor = palette.accent,
                inactiveTrackColor = palette.border,
            ),
        )
    }
}
