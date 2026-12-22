package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.HudPalette
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.SignalGreen
import java.util.Locale
import kotlin.math.roundToInt

/** Minimalist dot-matrix "E" brand mark adaptive to Material You dynamic colors. */
@Composable
fun DottedEMark(
    modifier: Modifier = Modifier,
    dotColor: Color = MaterialTheme.colorScheme.onSurface,
    accentDotColor: Color = MaterialTheme.colorScheme.primary
) {
    Canvas(modifier = modifier) {
        val cols = 5
        val rows = 7
        val cellW = size.width / cols
        val cellH = size.height / rows
        val radius = minOf(cellW, cellH) * 0.34f
        val matrix = arrayOf(
            intArrayOf(1, 1, 1, 1, 1),
            intArrayOf(1, 0, 0, 0, 0),
            intArrayOf(1, 0, 0, 0, 0),
            intArrayOf(2, 1, 1, 1, 0),
            intArrayOf(1, 0, 0, 0, 0),
            intArrayOf(1, 0, 0, 0, 0),
            intArrayOf(1, 1, 1, 1, 1)
        )
        for (r in 0 until rows) {
            for (c in 0 until cols) {
                val cell = matrix[r][c]
                if (cell != 0) {
                    drawCircle(
                        color = if (cell == 2) accentDotColor else dotColor,
                        radius = radius,
                        center = Offset(
                            x = c * cellW + cellW / 2f,
                            y = r * cellH + cellH / 2f
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun NothingCard(
    modifier: Modifier = Modifier,
    accentBorder: Boolean = false,
    padding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val cs = MaterialTheme.colorScheme
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = cs.surfaceContainer,
        border = BorderStroke(
            width = 1.dp,
            color = if (accentBorder) cs.primary.copy(alpha = 0.7f) else cs.outlineVariant
        )
    ) {
        Column(modifier = Modifier.padding(padding), content = content)
    }
}

@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    trailing: String? = null,
    accentDot: Boolean = true
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (accentDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(cs.primary)
                )
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = title.uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleSmall,
                color = cs.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                color = cs.onSurfaceVariant.copy(alpha = 0.72f)
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    activeColor: Color = SignalGreen,
    activeBg: Color = SignalGreen.copy(alpha = 0.16f)
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (active) activeBg else cs.surfaceContainerHigh)
            .border(
                1.dp,
                if (active) activeColor.copy(alpha = 0.45f) else cs.outlineVariant,
                RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(if (active) activeColor else cs.onSurfaceVariant.copy(alpha = 0.6f))
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (active) activeColor else cs.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun SettingToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tag: String = "toggle_row"
) {
    val cs = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyLarge,
                color = cs.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = cs.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}

@Composable
fun SyncedIntSlider(
    label: String,
    value: Int,
    min: Int,
    max: Int,
    unit: String,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    tag: String = "slider_int"
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf(value.toString()) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(value, focused) {
        if (!focused) text = value.toString()
    }

    fun commitText() {
        val parsed = text.trim().toIntOrNull()
        val clamped = (parsed ?: value).coerceIn(min, max)
        text = clamped.toString()
        if (clamped != value) onValueChange(clamped)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceContainerHigh)
                    .border(
                        1.dp,
                        if (focused) cs.primary else cs.outlineVariant,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { raw ->
                        val filtered = raw.filter { it.isDigit() }
                        text = filtered.take(5)
                        filtered.toIntOrNull()?.let { parsed ->
                            if (parsed in min..max) onValueChange(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = cs.onSurface,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commitText()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .width(48.dp)
                        .onFocusChanged { fs ->
                            if (focused && !fs.isFocused) commitText()
                            focused = fs.isFocused
                        }
                        .testTag("${tag}_input")
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
        Slider(
            value = value.coerceIn(min, max).toFloat(),
            onValueChange = { onValueChange(it.roundToInt().coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label }
                .testTag(tag)
        )
    }
}

@Composable
fun SyncedFloatSlider(
    label: String,
    value: Float,
    min: Float,
    max: Float,
    unit: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    decimals: Int = 2,
    tag: String = "slider_float"
) {
    val cs = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    val fmt = remember(decimals) { "%.${decimals}f" }
    var text by remember { mutableStateOf(String.format(Locale.US, fmt, value)) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(value, focused) {
        if (!focused) text = String.format(Locale.US, fmt, value)
    }

    fun commitText() {
        val parsed = text.trim().replace(',', '.').toFloatOrNull()
        val clamped = (parsed ?: value).coerceIn(min, max)
        text = String.format(Locale.US, fmt, clamped)
        onValueChange(clamped)
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant,
                modifier = Modifier.weight(1f).padding(end = 8.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(cs.surfaceContainerHigh)
                    .border(
                        1.dp,
                        if (focused) cs.primary else cs.outlineVariant,
                        RoundedCornerShape(10.dp)
                    )
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                BasicTextField(
                    value = text,
                    onValueChange = { raw ->
                        val cleaned = raw.replace(',', '.').filter { it.isDigit() || it == '.' }
                        text = cleaned.take(5)
                        cleaned.toFloatOrNull()?.let { parsed ->
                            if (parsed in min..max) onValueChange(parsed)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.labelLarge.copy(
                        fontFamily = JetBrainsMonoFamily,
                        color = cs.onSurface,
                        textAlign = TextAlign.End
                    ),
                    cursorBrush = SolidColor(cs.primary),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Decimal,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = {
                            commitText()
                            focusManager.clearFocus()
                        }
                    ),
                    modifier = Modifier
                        .width(48.dp)
                        .onFocusChanged { fs ->
                            if (focused && !fs.isFocused) commitText()
                            focused = fs.isFocused
                        }
                        .testTag("${tag}_input")
                )
                if (unit.isNotEmpty()) {
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = unit,
                        style = MaterialTheme.typography.labelSmall,
                        color = cs.onSurfaceVariant
                    )
                }
            }
        }
        Slider(
            value = value.coerceIn(min, max),
            onValueChange = { onValueChange(it.coerceIn(min, max)) },
            valueRange = min..max,
            colors = SliderDefaults.colors(
                thumbColor = cs.primary,
                activeTrackColor = cs.primary,
                inactiveTrackColor = cs.surfaceContainerHighest
            ),
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = label }
                .testTag(tag)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <T> ChoiceChipGrid(
    selected: T,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier
) {
    val cs = MaterialTheme.colorScheme
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (value, label) ->
            val isSelected = value == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) cs.primary else cs.surfaceContainerHigh,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "chip_bg"
            )
            val border by animateColorAsState(
                targetValue = if (isSelected) cs.primary else cs.outlineVariant,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                label = "chip_border"
            )
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .background(bg)
                    .border(1.dp, border, RoundedCornerShape(12.dp))
                    .clickable { onSelect(value) }
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isSelected) cs.onPrimary else cs.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun HsvColorChannelEditor(
    title: String,
    argb: Long,
    onColorChange: (Long) -> Unit,
    isRussian: Boolean,
    tagPrefix: String
) {
    val cs = MaterialTheme.colorScheme
    val (h, s, v) = remember(argb) { HudPalette.rgbToHsv(argb) }
    val alpha = ((argb ushr 24) and 0xFF).toInt().coerceIn(0, 255)
    val swatchColor = remember(argb) { Color(argb.toInt()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(cs.surfaceContainerHigh)
            .border(1.dp, cs.outlineVariant, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(swatchColor)
                        .border(1.5.dp, cs.outline, CircleShape)
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                    color = cs.onSurface
                )
            }
            Text(
                text = HudPalette.formatHex(argb),
                style = MaterialTheme.typography.labelMedium,
                color = cs.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        SyncedIntSlider(
            label = if (isRussian) "Оттенок (H)" else "Hue (H)",
            value = h.roundToInt(),
            min = 0,
            max = 360,
            unit = "°",
            onValueChange = { onColorChange(HudPalette.hsvToArgb(it.toFloat(), s, v, alpha)) },
            tag = "${tagPrefix}_h"
        )
        SyncedIntSlider(
            label = if (isRussian) "Насыщенность (S)" else "Saturation (S)",
            value = (s * 100f).roundToInt(),
            min = 0,
            max = 100,
            unit = "%",
            onValueChange = { onColorChange(HudPalette.hsvToArgb(h, it / 100f, v, alpha)) },
            tag = "${tagPrefix}_s"
        )
        SyncedIntSlider(
            label = if (isRussian) "Яркость (V)" else "Value (V)",
            value = (v * 100f).roundToInt(),
            min = 0,
            max = 100,
            unit = "%",
            onValueChange = { onColorChange(HudPalette.hsvToArgb(h, s, it / 100f, alpha)) },
            tag = "${tagPrefix}_v"
        )
    }
}
