package com.extbridge.helper.ui

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.darkColorScheme
import top.yukonga.miuix.kmp.theme.lightColorScheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import com.extbridge.helper.BridgeClient
import java.util.Locale
import kotlin.math.roundToInt

object ExtThemePrefs {
    private const val PREF_NAME = "extbridge_ui_prefs"
    private const val KEY_THEME_MODE = "theme_mode" // 0=System, 1=Light, 2=Dark

    val THEME_LABELS = listOf("跟随系统外观", "澎湃浅色模式", "澎湃深色模式")

    fun getThemeModeIndex(ctx: Context): Int {
        return ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getInt(KEY_THEME_MODE, 0)
            .coerceIn(0, 2)
    }

    fun setThemeModeIndex(ctx: Context, idx: Int) {
        ctx.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_MODE, idx.coerceIn(0, 2))
            .apply()
    }

    fun toColorSchemeMode(idx: Int): ColorSchemeMode = when (idx) {
        1 -> ColorSchemeMode.Light
        2 -> ColorSchemeMode.Dark
        else -> ColorSchemeMode.System
    }
}

val HyperBlue = Color(0xFF0D84FF)
val HyperGreen = Color(0xFF28C76F)
val HyperAmber = Color(0xFFFF9F0A)
val HyperRed = Color(0xFFE94634)
val HyperPurple = Color(0xFF7C5CFA)

@Composable
fun ExtHyperTheme(
    themeModeIndex: Int,
    content: @Composable () -> Unit,
) {
    val lightScheme = remember {
        lightColorScheme(
            primary = HyperBlue,
            primaryVariant = Color(0xFF0070E0),
            surface = Color(0xFFF4F6FA),
            background = Color(0xFFF4F6FA),
            surfaceContainer = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFFFFFFF),
            secondaryContainer = Color(0xFFEEF1F6),
            secondaryVariant = Color(0xFFEAECEF),
            dividerLine = Color(0xFFE5E8EF),
            outline = Color(0xFFDDE2EC),
        )
    }
    val darkScheme = remember {
        darkColorScheme(
            primary = HyperBlue,
            primaryVariant = Color(0xFF3395FF),
            surface = Color(0xFF0B0D12),
            background = Color(0xFF0B0D12),
            surfaceContainer = Color(0xFF171A21),
            surfaceVariant = Color(0xFF171A21),
            secondaryContainer = Color(0xFF222630),
            secondaryVariant = Color(0xFF252934),
            dividerLine = Color(0xFF272B36),
            outline = Color(0xFF2F3442),
        )
    }
    val mode = ExtThemePrefs.toColorSchemeMode(themeModeIndex)
    val controller = remember(mode) {
        ThemeController(
            colorSchemeMode = mode,
            lightColors = lightScheme,
            darkColors = darkScheme,
        )
    }
    MiuixTheme(controller = controller, content = content)
}

@Composable
fun isEffectiveDark(themeModeIndex: Int): Boolean = when (themeModeIndex) {
    1 -> false
    2 -> true
    else -> isSystemInDarkTheme()
}

@Composable
fun StatusPillBadge(
    label: String,
    dotColor: Color,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(dotColor.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = dotColor,
            maxLines = 1,
        )
    }
}

/**
 * Xiaomi HyperOS Control Center style quick-action Bento tile.
 */
@Composable
fun HyperBentoTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    activeColor: Color = HyperBlue,
) {
    val containerColor = if (active) activeColor else MiuixTheme.colorScheme.surfaceContainer
    val titleColor = if (active) Color.White else MiuixTheme.colorScheme.onSurfaceContainer
    val subColor = if (active) Color.White.copy(alpha = 0.82f) else MiuixTheme.colorScheme.onSurfaceVariantSummary
    val iconBg = if (active) Color.White.copy(alpha = 0.20f) else MiuixTheme.colorScheme.secondaryContainer
    val iconTint = if (active) Color.White else MiuixTheme.colorScheme.primary

    Card(
        modifier = modifier,
        cornerRadius = 18.dp,
        insideMargin = PaddingValues(horizontal = 14.dp, vertical = 13.dp),
        colors = CardDefaults.defaultColors(
            color = containerColor,
            contentColor = titleColor,
        ),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(iconBg),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = iconTint,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(11.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    fontSize = 11.5.sp,
                    color = subColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * 2x2 Visual Mirror Layout Selector Cards with custom Canvas mini-monitor illustrations.
 */
@Composable
fun MirrorLayoutSelectorGrid(
    selectedMode: Int,
    onSelectMode: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val items = listOf(
        Triple(0, "纯黑居中", "无边栏 · 100% 纯画面"),
        Triple(1, "主屏靠左", "右侧融合宽边栏 · 推荐"),
        Triple(2, "主屏靠右", "左侧融合宽边栏"),
        Triple(3, "主屏居中", "左右对称双信息条"),
    )
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        for (rowIdx in 0..1) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (colIdx in 0..1) {
                    val (modeVal, title, sub) = items[rowIdx * 2 + colIdx]
                    MirrorLayoutVisualCard(
                        mode = modeVal,
                        title = title,
                        subtitle = sub,
                        selected = (selectedMode == modeVal),
                        onClick = { onSelectMode(modeVal) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun MirrorLayoutVisualCard(
    mode: Int,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MiuixTheme.colorScheme.primary
    val borderMod = if (selected) {
        Modifier.border(1.8.dp, accent, RoundedCornerShape(16.dp))
    } else {
        Modifier.border(1.dp, MiuixTheme.colorScheme.dividerLine, RoundedCornerShape(16.dp))
    }
    val cardBg = if (selected) {
        accent.copy(alpha = 0.10f)
    } else {
        MiuixTheme.colorScheme.surfaceContainer
    }

    Card(
        modifier = modifier.then(borderMod),
        cornerRadius = 16.dp,
        insideMargin = PaddingValues(12.dp),
        colors = CardDefaults.defaultColors(color = cardBg),
        pressFeedbackType = PressFeedbackType.Sink,
        showIndication = true,
        onClick = onClick,
    ) {
        val screenFrameColor = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.45f)
        val mainScreenFill = if (selected) accent.copy(alpha = 0.85f) else MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.35f)
        val sideBarFill = if (selected) HyperPurple.copy(alpha = 0.55f) else MiuixTheme.colorScheme.secondaryContainer

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp),
        ) {
            val mw = size.width * 0.78f
            val mh = size.height * 0.88f
            val mx = (size.width - mw) * 0.5f
            val my = (size.height - mh) * 0.5f
            val pad = 4.dp.toPx()

            drawRoundRect(
                color = screenFrameColor,
                topLeft = Offset(mx, my),
                size = Size(mw, mh),
                cornerRadius = CornerRadius(6.dp.toPx()),
                style = Stroke(width = 1.6.dp.toPx()),
            )

            val iw = mw - pad * 2
            val ih = mh - pad * 2
            val ix = mx + pad
            val iy = my + pad
            val r = CornerRadius(3.5.dp.toPx())
            val gap = 3.dp.toPx()

            when (mode) {
                0 -> {
                    // Pure centered main screen, black sidebars
                    val cw = iw * 0.62f
                    drawRoundRect(
                        color = mainScreenFill,
                        topLeft = Offset(ix + (iw - cw) * 0.5f, iy),
                        size = Size(cw, ih),
                        cornerRadius = r,
                    )
                }
                1 -> {
                    // Main screen left, wide sidebar right
                    val lw = iw * 0.63f
                    drawRoundRect(mainScreenFill, Offset(ix, iy), Size(lw, ih), r)
                    drawRoundRect(sideBarFill, Offset(ix + lw + gap, iy), Size(iw - lw - gap, ih), r)
                }
                2 -> {
                    // Wide sidebar left, main screen right
                    val sw = iw * 0.34f
                    drawRoundRect(sideBarFill, Offset(ix, iy), Size(sw, ih), r)
                    drawRoundRect(mainScreenFill, Offset(ix + sw + gap, iy), Size(iw - sw - gap, ih), r)
                }
                else -> {
                    // Symmetric dual wings + centered main screen
                    val wing = iw * 0.18f
                    val cw = iw - wing * 2 - gap * 2
                    drawRoundRect(sideBarFill, Offset(ix, iy), Size(wing, ih), r)
                    drawRoundRect(mainScreenFill, Offset(ix + wing + gap, iy), Size(cw, ih), r)
                    drawRoundRect(sideBarFill, Offset(ix + wing + cw + gap * 2, iy), Size(wing, ih), r)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = title,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) accent else MiuixTheme.colorScheme.onSurfaceContainer,
            maxLines = 1,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = subtitle,
            fontSize = 11.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * Visual dual-screen arrangement & mouse edge auto-crossing selector for DeX mode.
 * Positions represent where the phone/tablet internal screen [2] sits relative to external monitor [1]:
 * 0 = Off (manual only), 1 = Bottom, 2 = Left, 3 = Right, 4 = Top.
 */
@Composable
fun DexDualScreenArrangeCard(
    selectedPos: Int,
    onSelectPos: (Int) -> Unit,
    dwellMs: Int,
    cooldownMs: Int,
    triggerPxX10: Int,
    deadzonePx: Int,
    onApplyTuning: (Int, Int, Int, Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = MiuixTheme.colorScheme.primary
    val options = remember {
        listOf(
            0 to "关闭",
            1 to "下侧",
            2 to "左侧",
            3 to "右侧",
            4 to "上侧",
        )
    }
    val speedOptions = remember {
        listOf(
            BridgeClient.DEX_EDGE_PRESET_FAST to "快",
            BridgeClient.DEX_EDGE_PRESET_MEDIUM to "中",
            BridgeClient.DEX_EDGE_PRESET_SLOW to "慢",
            BridgeClient.DEX_EDGE_PRESET_CUSTOM to "自定义",
        )
    }
    val matchedPreset = BridgeClient.matchDexEdgePreset(dwellMs, cooldownMs, triggerPxX10, deadzonePx)
    var customExpanded by remember { mutableStateOf(matchedPreset == BridgeClient.DEX_EDGE_PRESET_CUSTOM) }
    var draftDwell by remember { mutableIntStateOf(dwellMs) }
    var draftCooldown by remember { mutableIntStateOf(cooldownMs) }
    var draftTriggerX10 by remember { mutableIntStateOf(triggerPxX10) }
    var draftDeadzone by remember { mutableIntStateOf(deadzonePx) }

    LaunchedEffect(dwellMs, cooldownMs, triggerPxX10, deadzonePx) {
        draftDwell = dwellMs
        draftCooldown = cooldownMs
        draftTriggerX10 = triggerPxX10
        draftDeadzone = deadzonePx
        if (BridgeClient.matchDexEdgePreset(dwellMs, cooldownMs, triggerPxX10, deadzonePx) == BridgeClient.DEX_EDGE_PRESET_CUSTOM) {
            customExpanded = true
        }
    }

    val activeSpeedIdx = if (customExpanded) BridgeClient.DEX_EDGE_PRESET_CUSTOM else matchedPreset
    val triggerText = String.format(Locale.US, "%.1f", triggerPxX10 / 10f)
    val activeRuleDesc = when (selectedPos) {
        1 -> "外接屏底边 ⇅ 本机屏顶边自动跨屏，物理键盘焦点同步跟随"
        2 -> "外接屏左边 ⇄ 本机屏右边自动跨屏，物理键盘焦点同步跟随"
        3 -> "外接屏右边 ⇄ 本机屏左边自动跨屏，物理键盘焦点同步跟随"
        4 -> "外接屏顶边 ⇅ 本机屏底边自动跨屏，物理键盘焦点同步跟随"
        else -> "仅通过 Dock、主控台磁贴或广播手动切换键鼠归属屏"
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        insideMargin = PaddingValues(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "本机屏相对外接屏方位",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "鼠标移至拼接边缘轻推即可自动跨屏",
                    fontSize = 11.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(
                        if (selectedPos != 0) accent.copy(alpha = 0.14f)
                        else MiuixTheme.colorScheme.secondaryContainer,
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = if (selectedPos != 0) "已启用" else "手动模式",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (selectedPos != 0) accent else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // Interactive dual-screen relative layout schematic
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                .border(1.dp, MiuixTheme.colorScheme.dividerLine, RoundedCornerShape(12.dp))
                .padding(10.dp),
            contentAlignment = Alignment.Center,
        ) {
            val extBox: @Composable (Modifier) -> Unit = { mod ->
                Box(
                    modifier = mod
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.20f))
                        .border(1.6.dp, accent, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "外接屏 1",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                }
            }
            val phoneBox: @Composable (Modifier) -> Unit = { mod ->
                val phoneColor = if (selectedPos != 0) HyperPurple else MiuixTheme.colorScheme.onSurfaceVariantSummary
                Box(
                    modifier = mod
                        .clip(RoundedCornerShape(8.dp))
                        .background(phoneColor.copy(alpha = if (selectedPos != 0) 0.18f else 0.10f))
                        .border(
                            width = if (selectedPos != 0) 1.5.dp else 1.dp,
                            color = phoneColor.copy(alpha = if (selectedPos != 0) 0.9f else 0.45f),
                            shape = RoundedCornerShape(8.dp),
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "本机屏 2",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = phoneColor,
                    )
                }
            }

            when (selectedPos) {
                1 -> {
                    // Phone below external monitor
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        extBox(Modifier.width(136.dp).height(58.dp))
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        phoneBox(Modifier.width(86.dp).height(34.dp))
                    }
                }
                4 -> {
                    // Phone above external monitor
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        phoneBox(Modifier.width(86.dp).height(34.dp))
                        Box(
                            modifier = Modifier
                                .width(56.dp)
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        extBox(Modifier.width(136.dp).height(58.dp))
                    }
                }
                2 -> {
                    // Phone on left of external monitor
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        phoneBox(Modifier.width(68.dp).height(48.dp))
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        extBox(Modifier.width(132.dp).height(72.dp))
                    }
                }
                3 -> {
                    // Phone on right of external monitor
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        extBox(Modifier.width(132.dp).height(72.dp))
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(40.dp)
                                .clip(CircleShape)
                                .background(accent),
                        )
                        phoneBox(Modifier.width(68.dp).height(48.dp))
                    }
                }
                else -> {
                    // Disabled / manual toggle only
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        extBox(Modifier.width(116.dp).height(64.dp))
                        Text(
                            text = "×",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary.copy(alpha = 0.65f),
                        )
                        phoneBox(Modifier.width(68.dp).height(46.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            options.forEach { (posVal, label) ->
                val active = (selectedPos == posVal)
                TextButton(
                    text = label,
                    onClick = { onSelectPos(posVal) },
                    colors = if (active) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                    insideMargin = PaddingValues(horizontal = 4.dp, vertical = 7.dp),
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = activeRuleDesc,
            fontSize = 11.5.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )

        if (selectedPos != BridgeClient.DEX_EDGE_OFF) {
            Spacer(Modifier.height(12.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(0.8.dp)
                    .background(MiuixTheme.colorScheme.dividerLine),
            )
            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "触发速度与边缘判定",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                )
                Text(
                    text = when (activeSpeedIdx) {
                        BridgeClient.DEX_EDGE_PRESET_FAST -> "灵敏直达"
                        BridgeClient.DEX_EDGE_PRESET_SLOW -> "稳健防误触"
                        BridgeClient.DEX_EDGE_PRESET_CUSTOM -> "自定义参数"
                        else -> "标准均衡"
                    },
                    fontSize = 11.5.sp,
                    color = accent,
                    fontWeight = FontWeight.Medium,
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                speedOptions.forEach { (presetIdx, label) ->
                    val active = (activeSpeedIdx == presetIdx)
                    TextButton(
                        text = label,
                        onClick = {
                            if (presetIdx == BridgeClient.DEX_EDGE_PRESET_CUSTOM) {
                                customExpanded = true
                            } else {
                                customExpanded = false
                                val p = BridgeClient.DEX_EDGE_PRESET_VALUES[presetIdx]
                                draftDwell = p[0]
                                draftCooldown = p[1]
                                draftTriggerX10 = p[2]
                                draftDeadzone = p[3]
                                onApplyTuning(p[0], p[1], p[2], p[3])
                            }
                        },
                        colors = if (active) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        insideMargin = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = "当前：驻留 ${dwellMs}ms · 冷却 ${cooldownMs}ms · 边缘 ${triggerText}px · 四角死区 ${deadzonePx}px",
                fontSize = 11.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            if (customExpanded) {
                Spacer(Modifier.height(8.dp))
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MiuixTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f))
                        .padding(vertical = 4.dp),
                ) {
                    SliderPreference(
                        title = "贴边驻留时间",
                        summary = "贴边保持多久后触发跨屏（0ms 即碰即切）",
                        value = draftDwell.coerceIn(0, 400).toFloat(),
                        valueRange = 0f..400f,
                        valueText = "${draftDwell} ms",
                        showKeyPoints = true,
                        keyPoints = listOf(35f, 95f, 180f, 300f),
                        onValueChange = { v ->
                            draftDwell = ((v / 5f).roundToInt() * 5).coerceIn(0, 400)
                        },
                    )
                    SliderPreference(
                        title = "跨屏防回弹冷却",
                        summary = "切屏后短时间锁定边界，防止来回抖动",
                        value = draftCooldown.coerceIn(100, 1000).toFloat(),
                        valueRange = 100f..1000f,
                        valueText = "${draftCooldown} ms",
                        showKeyPoints = true,
                        keyPoints = listOf(220f, 380f, 560f, 800f),
                        onValueChange = { v ->
                            draftCooldown = ((v / 20f).roundToInt() * 20).coerceIn(100, 1000)
                        },
                    )
                    SliderPreference(
                        title = "边缘触发宽度",
                        summary = "距离拼接边多近算贴边（越大越易触发）",
                        value = (draftTriggerX10.coerceIn(10, 120) / 10f),
                        valueRange = 1.0f..12.0f,
                        valueText = "${String.format(Locale.US, "%.1f", draftTriggerX10 / 10f)} px",
                        showKeyPoints = true,
                        keyPoints = listOf(1.5f, 2.5f, 4.0f, 8.0f),
                        onValueChange = { v ->
                            draftTriggerX10 = ((v * 2f).roundToInt() * 5).coerceIn(10, 120)
                        },
                    )
                    SliderPreference(
                        title = "四角防误触死区",
                        summary = "两端角落保留区，避免点关闭/开始按钮误跳屏",
                        value = draftDeadzone.coerceIn(0, 80).toFloat(),
                        valueRange = 0f..80f,
                        valueText = "${draftDeadzone} px",
                        showKeyPoints = true,
                        keyPoints = listOf(0f, 16f, 24f, 40f, 64f),
                        onValueChange = { v ->
                            draftDeadzone = ((v / 4f).roundToInt() * 4).coerceIn(0, 80)
                        },
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            text = "应用自定义参数",
                            onClick = {
                                onApplyTuning(draftDwell, draftCooldown, draftTriggerX10, draftDeadzone)
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1.25f),
                        )
                        TextButton(
                            text = "恢复标准默认",
                            onClick = {
                                val defP = BridgeClient.DEX_EDGE_PRESET_VALUES[BridgeClient.DEX_EDGE_PRESET_MEDIUM]
                                draftDwell = defP[0]
                                draftCooldown = defP[1]
                                draftTriggerX10 = defP[2]
                                draftDeadzone = defP[3]
                                customExpanded = false
                                onApplyTuning(defP[0], defP[1], defP[2], defP[3])
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Cursor-safe wrapper around Miuix [TextField] using the [TextFieldValue] overload.
 *
 * Miuix's `OverlayBottomSheet` / `OverlayDialog` (`MiuixPopupUtils.DialogLayout`) forwards its
 * content lambda to `MiuixPopupHost` inside a `SideEffect`, introducing a 1-frame delay for plain
 * `String` state hoisted outside the overlay. Calling `TextField(value: String, ...)` inside an
 * overlay causes `BasicTextField(String)` to clamp `TextFieldValue.selection` against the previous
 * frame's shorter string (e.g. `""` -> `TextRange(0, 0)` when typing the 1st digit, jumping the
 * cursor before the character). Keeping `TextFieldValue` state locally inside the popup composition
 * preserves cursor selection and IME composition spans across async/deferred parent recompositions.
 */
@Composable
fun ExtTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String = "",
    enabled: Boolean = true,
    readOnly: Boolean = false,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    resetKey: Any? = Unit,
) {
    var tfv by remember(resetKey) {
        mutableStateOf(TextFieldValue(text = value, selection = TextRange(value.length)))
    }
    var lastExternalValue by remember(resetKey) { mutableStateOf(value) }
    val pendingEchoes = remember(resetKey) { ArrayDeque<String>() }

    if (value != lastExternalValue) {
        lastExternalValue = value
        val echoIdx = pendingEchoes.indexOf(value)
        if (echoIdx >= 0) {
            repeat(echoIdx + 1) { pendingEchoes.removeFirst() }
        } else {
            pendingEchoes.clear()
            if (value != tfv.text) {
                tfv = TextFieldValue(text = value, selection = TextRange(value.length))
            }
        }
    }

    TextField(
        value = tfv,
        onValueChange = { next ->
            val prevText = tfv.text
            tfv = next
            if (next.text != prevText) {
                if (pendingEchoes.size >= 32) {
                    pendingEchoes.removeFirst()
                }
                pendingEchoes.addLast(next.text)
                onValueChange(next.text)
            }
        },
        modifier = modifier,
        label = label,
        enabled = enabled,
        readOnly = readOnly,
        singleLine = singleLine,
        maxLines = maxLines,
        minLines = minLines,
        keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
    )
}
