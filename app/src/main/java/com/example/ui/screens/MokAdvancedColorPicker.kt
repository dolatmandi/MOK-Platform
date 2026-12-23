package com.example.ui.screens

import com.example.ui.cms.MokText

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Colorize
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Gradient
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CreamBg
import com.example.ui.theme.DarkBrown
import com.example.ui.theme.DeepGold
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldLight
import com.example.ui.theme.LuxuryBlack
import com.example.ui.theme.MokCardColorOverride
import com.example.ui.theme.MokColorPropertyRole
import com.example.ui.theme.TraditionalJade
import com.example.ui.theme.WarmWhite
import com.example.ui.theme.angledLinearGradient
import com.example.ui.theme.colorToHex
import com.example.ui.theme.colorToHsv
import com.example.ui.theme.hsvToColor
import com.example.ui.theme.normalizeHexColor
import com.example.ui.theme.parseHexColorOrDefault
import com.example.ui.theme.wcagContrastRatio
import com.example.ui.theme.TextPrimary
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

class MokAdvancedPickerState {
    var hue by mutableFloatStateOf(40f)
    var saturation by mutableFloatStateOf(0.65f)
    var valueBrightness by mutableFloatStateOf(0.85f)
    var isGradientMode by mutableStateOf(false)
    var gradientStops by mutableStateOf(listOf("#0E3B2E", "#D1A450"))
    var activeGradientStopIndex by mutableIntStateOf(0)
    var gradientAngleDeg by mutableIntStateOf(90)

    fun syncFromTarget(
        activeRole: MokColorPropertyRole,
        currentOverride: MokCardColorOverride?
    ) {
        if (activeRole == MokColorPropertyRole.GRADIENT) {
            isGradientMode = true
        }
        val existingStops = currentOverride?.gradientColors
            ?.mapNotNull { normalizeHexColor(it) }
            ?.take(3)
            .orEmpty()
        if (existingStops.size >= 2) {
            gradientStops = existingStops
            gradientAngleDeg = currentOverride?.gradientAngleDeg ?: 90
        }
        val existingHex = currentOverride?.hexForRole(activeRole) ?: currentOverride?.resolveHex()
        if (existingHex != null) {
            val parsed = parseHexColorOrDefault(existingHex, GoldAccent)
            val hsv = colorToHsv(parsed)
            hue = hsv.first
            saturation = hsv.second.coerceAtLeast(0.08f)
            valueBrightness = hsv.third.coerceAtLeast(0.15f)
        }
    }

    val currentColor: Color
        get() = hsvToColor(hue, saturation, valueBrightness)

    val currentHex: String
        get() = colorToHex(currentColor)
}

@OptIn(ExperimentalLayoutApi::class)
fun LazyListScope.mokAdvancedColorPickerItems(
    pickerState: MokAdvancedPickerState,
    targetTitleFa: String,
    activeRole: MokColorPropertyRole,
    currentOverride: MokCardColorOverride?,
    hexInput: String,
    hexValidationError: String?,
    onHexInputChanged: (String) -> Unit,
    onApplyHex: (String) -> Unit,
    onClearRole: () -> Unit,
    onApplyGradient: (colors: List<String>, angleDeg: Int) -> Unit,
    onClearGradient: () -> Unit
) {
    fun pushLiveColorSelection(h: Float, s: Float, v: Float) {
        val c = hsvToColor(h, s, v)
        val hex = colorToHex(c)
        onHexInputChanged(hex)
        if (pickerState.isGradientMode) {
            val safeIdx = pickerState.activeGradientStopIndex.coerceIn(0, pickerState.gradientStops.lastIndex)
            val nextStops = pickerState.gradientStops.toMutableList()
            nextStops[safeIdx] = hex
            pickerState.gradientStops = nextStops
            onApplyGradient(nextStops, pickerState.gradientAngleDeg)
        } else {
            onApplyHex(hex)
        }
    }

    // 1. Header + Solid / Gradient Mode Toggle
    item(key = "picker_mode_toggle") {
        val existingHex = currentOverride?.hexForRole(activeRole) ?: currentOverride?.resolveHex()
        LaunchedEffect(existingHex, activeRole) {
            if (existingHex != null) {
                val parsed = parseHexColorOrDefault(existingHex, GoldAccent)
                val hsv = colorToHsv(parsed)
                pickerState.hue = hsv.first
                pickerState.saturation = hsv.second
                pickerState.valueBrightness = hsv.third
                if (hexInput.isBlank() || normalizeHexColor(hexInput) != existingHex) {
                    onHexInputChanged(existingHex)
                }
            }
            if (activeRole == MokColorPropertyRole.GRADIENT) {
                pickerState.isGradientMode = true
            }
        }

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = WarmWhite,
            border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Colorize, contentDescription = null, tint = DeepGold, modifier = Modifier.size(19.dp))
                        Column {
                            MokText(
                                text = "انتخابگر پیشرفته رنگ (دایره رنگ، HSV و HEX)",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextPrimary,
                                fontWeight = FontWeight.Normal
                            )
                            MokText(
                                text = "هدف: $targetTitleFa • ویژگی: ${activeRole.titleFa}",
                                style = MaterialTheme.typography.labelSmall,
                                color = DeepGold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (currentOverride?.hexForRole(activeRole) != null || (pickerState.isGradientMode && currentOverride?.hasValidGradient == true)) {
                        OutlinedButton(
                            onClick = {
                                if (pickerState.isGradientMode) onClearGradient() else onClearRole()
                            },
                            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("theme_clear_role_btn")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("بازنشانی ویژگی", color = ErrorRed, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Normal)
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !pickerState.isGradientMode,
                        onClick = { pickerState.isGradientMode = false },
                        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { MokText("رنگ ثابت (Solid)", fontWeight = FontWeight.Normal) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_fill_mode_solid")
                    )
                    FilterChip(
                        selected = pickerState.isGradientMode,
                        onClick = { pickerState.isGradientMode = true },
                        leadingIcon = { Icon(Icons.Default.Gradient, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        label = { MokText("گرادیانت (Gradient)", fontWeight = FontWeight.Normal) },
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("theme_fill_mode_gradient")
                    )
                }
            }
        }
    }

    // 2. Gradient Builder Card (when Gradient mode is active)
    if (pickerState.isGradientMode) {
        item(key = "picker_gradient_builder") {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = CreamBg,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val gradColors = pickerState.gradientStops.map { parseHexColorOrDefault(it, GoldAccent) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(angledLinearGradient(gradColors, pickerState.gradientAngleDeg))
                            .border(1.dp, DarkBrown.copy(alpha = 0.3f), RoundedCornerShape(10.dp))
                            .testTag("theme_gradient_preview_strip")
                    )
                    MokText(
                        text = "نقاط رنگ گرادیانت (یک نقطه را انتخاب کنید و از دایره/پالت رنگ بدهید):",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        pickerState.gradientStops.forEachIndexed { idx, stopHex ->
                            val stopColor = parseHexColorOrDefault(stopHex, WarmWhite)
                            val selected = pickerState.activeGradientStopIndex == idx
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    pickerState.activeGradientStopIndex = idx
                                    val hsv = colorToHsv(stopColor)
                                    pickerState.hue = hsv.first
                                    pickerState.saturation = hsv.second
                                    pickerState.valueBrightness = hsv.third
                                    onHexInputChanged(stopHex)
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(stopColor)
                                            .border(1.dp, DarkBrown.copy(alpha = 0.5f), CircleShape)
                                    )
                                },
                                label = { MokText("رنگ ${idx + 1} ($stopHex)", style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_gradient_stop_$idx")
                            )
                        }
                        if (pickerState.gradientStops.size < 3) {
                            OutlinedButton(
                                onClick = {
                                    val next = pickerState.gradientStops + pickerState.currentHex
                                    pickerState.gradientStops = next
                                    pickerState.activeGradientStopIndex = next.lastIndex
                                    onApplyGradient(next, pickerState.gradientAngleDeg)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_gradient_add_stop_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                MokText("افزودن رنگ ۳", style = MaterialTheme.typography.labelSmall)
                            }
                        } else {
                            OutlinedButton(
                                onClick = {
                                    val next = pickerState.gradientStops.take(2)
                                    pickerState.gradientStops = next
                                    pickerState.activeGradientStopIndex = pickerState.activeGradientStopIndex.coerceIn(0, 1)
                                    onApplyGradient(next, pickerState.gradientAngleDeg)
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_gradient_remove_stop_btn")
                            ) {
                                Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                MokText("۲ رنگه", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            0 to "افقی ۰°",
                            45 to "مورب ۴۵°",
                            90 to "عمودی ۹۰°",
                            135 to "مورب ۱۳۵°"
                        ).forEach { (deg, label) ->
                            FilterChip(
                                selected = pickerState.gradientAngleDeg == deg,
                                onClick = {
                                    pickerState.gradientAngleDeg = deg
                                    onApplyGradient(pickerState.gradientStops, deg)
                                },
                                label = { MokText(label, style = MaterialTheme.typography.labelSmall) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("theme_gradient_angle_$deg")
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { onApplyGradient(pickerState.gradientStops, pickerState.gradientAngleDeg) },
                            colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = WarmWhite),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("theme_gradient_apply_btn")
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            MokText("اعمال گرادیانت", fontWeight = FontWeight.Normal)
                        }
                        OutlinedButton(
                            onClick = onClearGradient,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("theme_gradient_clear_btn")
                        ) {
                            MokText("حذف گرادیانت", color = ErrorRed)
                        }
                    }
                }
            }
        }
    }

    // 3. Circular Color Wheel + Live Info Card
    item(key = "picker_color_wheel") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularHsvColorWheel(
                    hue = pickerState.hue,
                    saturation = pickerState.saturation,
                    value = pickerState.valueBrightness,
                    onHueSaturationChange = { nextHue, nextSat ->
                        pickerState.hue = nextHue
                        pickerState.saturation = nextSat
                        pushLiveColorSelection(nextHue, nextSat, pickerState.valueBrightness)
                    },
                    modifier = Modifier
                        .size(160.dp)
                        .testTag("theme_color_wheel_canvas")
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(pickerState.currentColor)
                            .border(1.5.dp, DarkBrown.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .testTag("theme_wheel_active_swatch")
                    )
                    MokText(
                        text = "کد فعال: ${pickerState.currentHex}",
                        style = MaterialTheme.typography.labelLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Normal
                    )
                    MokText(
                        text = "Hue: ${pickerState.hue.toInt()}° | Sat: ${(pickerState.saturation * 100).toInt()}% | Val: ${(pickerState.valueBrightness * 100).toInt()}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = DeepGold
                    )
                    val whiteContrast = wcagContrastRatio(Color.White, pickerState.currentColor)
                    val blackContrast = wcagContrastRatio(LuxuryBlack, pickerState.currentColor)
                    val best = maxOf(whiteContrast, blackContrast)
                    val wcagOk = best >= 4.5
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (!wcagOk) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(14.dp))
                        }
                        MokText(
                            text = String.format(Locale.US, "کنتراست WCAG: %.1f:1 (%s)", best, if (wcagOk) "عالی" else "نیاز به بررسی"),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (wcagOk) TraditionalJade else ErrorRed,
                            fontWeight = FontWeight.Normal
                        )
                    }
                }
            }
        }
    }

    // 4. HSV Sliders Card
    item(key = "picker_hsv_sliders") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                MokText(
                    text = "فام رنگ (Hue: ${pickerState.hue.toInt()}°)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Red,
                                    Color.Yellow,
                                    Color.Green,
                                    Color.Cyan,
                                    Color.Blue,
                                    Color.Magenta,
                                    Color.Red
                                )
                            )
                        )
                )
                Slider(
                    value = pickerState.hue,
                    onValueChange = { nextHue ->
                        pickerState.hue = nextHue
                        pushLiveColorSelection(nextHue, pickerState.saturation, pickerState.valueBrightness)
                    },
                    valueRange = 0f..360f,
                    colors = SliderDefaults.colors(
                        thumbColor = hsvToColor(pickerState.hue, 1f, 1f),
                        activeTrackColor = DeepGold,
                        inactiveTrackColor = GoldLight.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_hsv_hue_slider")
                )

                MokText(
                    text = "اشباع رنگ (Saturation: ${(pickerState.saturation * 100).toInt()}٪)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Slider(
                    value = pickerState.saturation,
                    onValueChange = { nextSat ->
                        pickerState.saturation = nextSat
                        pushLiveColorSelection(pickerState.hue, nextSat, pickerState.valueBrightness)
                    },
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = pickerState.currentColor,
                        activeTrackColor = DeepGold,
                        inactiveTrackColor = GoldLight.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_hsv_sat_slider")
                )

                MokText(
                    text = "روشنایی (Brightness / Value: ${(pickerState.valueBrightness * 100).toInt()}٪)",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.Normal
                )
                Slider(
                    value = pickerState.valueBrightness,
                    onValueChange = { nextVal ->
                        pickerState.valueBrightness = nextVal
                        pushLiveColorSelection(pickerState.hue, pickerState.saturation, nextVal)
                    },
                    valueRange = 0.04f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = pickerState.currentColor,
                        activeTrackColor = DeepGold,
                        inactiveTrackColor = GoldLight.copy(alpha = 0.4f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_hsv_val_slider")
                )
            }
        }
    }

    // 5. HEX Direct Input Card
    item(key = "picker_hex_input") {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WarmWhite,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val liveHexColor = normalizeHexColor(hexInput)?.let { parseHexColorOrDefault(it, WarmWhite) }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(liveHexColor ?: pickerState.currentColor)
                            .border(1.5.dp, DarkBrown.copy(alpha = 0.35f), CircleShape)
                    )
                    OutlinedTextField(
                        value = hexInput,
                        onValueChange = { raw ->
                            onHexInputChanged(raw)
                            normalizeHexColor(raw)?.let { norm ->
                                val parsed = parseHexColorOrDefault(norm, pickerState.currentColor)
                                val hsv = colorToHsv(parsed)
                                pickerState.hue = hsv.first
                                pickerState.saturation = hsv.second
                                pickerState.valueBrightness = hsv.third
                            }
                        },
                        label = { MokText("کد رنگ HEX (مثلاً #E25454)") },
                        singleLine = true,
                        isError = hexValidationError != null,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("theme_custom_hex_input")
                    )
                    Button(
                        onClick = { onApplyHex(hexInput) },
                        colors = ButtonDefaults.buttonColors(containerColor = DeepGold, contentColor = WarmWhite),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("theme_apply_custom_hex_btn")
                    ) {
                        MokText("اعمال", fontWeight = FontWeight.Normal)
                    }
                }
                if (!hexValidationError.isNullOrBlank()) {
                    MokText(
                        text = hexValidationError,
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorRed
                    )
                }
            }
        }
    }
}

@Composable
fun CircularHsvColorWheel(
    hue: Float,
    saturation: Float,
    value: Float,
    onHueSaturationChange: (hue: Float, saturation: Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val latestOnHueSaturationChange by rememberUpdatedState(onHueSaturationChange)
    fun updateFromOffset(offset: Offset, width: Float, height: Float) {
        val cx = width / 2f
        val cy = height / 2f
        val radius = (minOf(width, height) / 2f) - 6f
        if (radius <= 1f) return
        val dx = offset.x - cx
        val dy = offset.y - cy
        val dist = hypot(dx, dy).coerceAtMost(radius)
        val angleRad = atan2(dy, dx)
        var nextHue = (angleRad * 180f / PI.toFloat())
        if (nextHue < 0f) nextHue += 360f
        val nextSat = (dist / radius).coerceIn(0f, 1f)
        latestOnHueSaturationChange(nextHue, nextSat)
    }

    val sweepColors = remember {
        listOf(
            Color(0xFFFF0000),
            Color(0xFFFFFF00),
            Color(0xFF00FF00),
            Color(0xFF00FFFF),
            Color(0xFF0000FF),
            Color(0xFFFF00FF),
            Color(0xFFFF0000)
        )
    }

    Canvas(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromOffset(offset, size.width.toFloat(), size.height.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    updateFromOffset(change.position, size.width.toFloat(), size.height.toFloat())
                }
            }
    ) {
        val radius = (minOf(size.width, size.height) / 2f) - 6f
        val center = Offset(size.width / 2f, size.height / 2f)
        if (radius <= 1f) return@Canvas

        drawCircle(
            brush = Brush.sweepGradient(colors = sweepColors, center = center),
            radius = radius,
            center = center
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color.White, Color.White.copy(alpha = 0f)),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )
        val darkness = (1f - value.coerceIn(0f, 1f)).coerceIn(0f, 0.92f)
        if (darkness > 0.01f) {
            drawCircle(
                color = Color.Black.copy(alpha = darkness),
                radius = radius,
                center = center
            )
        }
        drawCircle(
            color = GoldAccent.copy(alpha = 0.75f),
            radius = radius,
            center = center,
            style = Stroke(width = 2.dp.toPx())
        )

        val rad = (hue * PI.toFloat() / 180f)
        val thumbDist = saturation.coerceIn(0f, 1f) * radius
        val thumbCenter = Offset(
            x = center.x + cos(rad) * thumbDist,
            y = center.y + sin(rad) * thumbDist
        )
        val selectedColor = hsvToColor(hue, saturation, value)
        drawCircle(
            color = Color.White,
            radius = 9.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = selectedColor,
            radius = 6.dp.toPx(),
            center = thumbCenter
        )
        drawCircle(
            color = LuxuryBlack,
            radius = 9.dp.toPx(),
            center = thumbCenter,
            style = Stroke(width = 1.6.dp.toPx())
        )
    }
}
