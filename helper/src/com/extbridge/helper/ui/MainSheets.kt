package com.extbridge.helper.ui

import com.extbridge.helper.I18n
import com.extbridge.helper.R

import android.appwidget.AppWidgetProviderInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.extbridge.helper.AdbBootstrap
import com.extbridge.helper.BridgeClient
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

data class WidgetCandidateItem(
    val info: AppWidgetProviderInfo,
    val title: String,
    val subtitle: String,
    val iconBitmap: ImageBitmap?,
)

@Composable
fun DiagnosticsSheet(
    show: Boolean,
    status: BridgeClient.Status,
    onRebuild: () -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayBottomSheet(
        show = show,
        title = I18n.s(R.string.connection_render_pipeline_diagnostics),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Card(
                insideMargin = PaddingValues(16.dp),
            ) {
                DiagRow(I18n.s(R.string.core_daemon), if (status.connected) I18n.s(R.string.online_binder_connected) else I18n.s(R.string.not_active))
                DiagDivider()
                DiagRow(I18n.s(R.string.current_output_mode), if (status.connected) BridgeClient.mirrorModeLabel(status.mirrorMode) else "--")
                DiagDivider()
                DiagRow(
                    I18n.s(R.string.physical_external_display),
                    if (status.connected && status.extId > 0) {
                        "Display #${status.extId} · ${status.physW}×${status.physH} @ ${String.format("%.1f", status.physFps)}Hz"
                    } else {
                        I18n.s(R.string.no_external_display_detected)
                    },
                )
                DiagDivider()
                DiagRow(
                    I18n.s(R.string.virtual_extended_canvas),
                    if (status.connected && status.vdId > 0) {
                        "Display #${status.vdId} · ${status.virtW}×${status.virtH} (${BridgeClient.rotationLabel(status.virtRot)}) · ${status.virtDpi}dpi"
                    } else {
                        I18n.s(R.string.preset_dpi, status.virtW, status.virtH, status.virtDpi)
                    },
                )
                DiagDivider()
                DiagRow(
                    I18n.s(R.string.compositing_pipeline_frame_rate),
                    if (status.connected) I18n.s(R.string.target_hz, status.renderMode, status.virtFps.toInt()) else "--",
                )
                DiagDivider()
                DiagRow(
                    I18n.s(R.string.keyboard_mouse_routing),
                    if (status.connected) {
                        I18n.s(R.string.external_devices, if (status.inputToExt == 1) I18n.s(R.string.external_display) else I18n.s(R.string.built_in_screen), status.extInputCnt)
                    } else {
                        "--"
                    },
                )
                DiagDivider()
                val injectBlocked = status.connected && status.injectStatus == -1
                DiagRow(
                    I18n.s(R.string.input_injection_permission),
                    if (!status.connected) "--" else if (injectBlocked) I18n.s(R.string.blocked_by_the_system_1) else I18n.s(R.string.available),
                    valueColor = if (injectBlocked) HyperRed else if (status.connected) HyperGreen else MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            if (status.connected && status.injectStatus == -1) {
                Card(
                    colors = CardDefaults.defaultColors(color = HyperRed.copy(alpha = 0.12f)),
                    insideMargin = PaddingValues(14.dp),
                ) {
                    Text(
                        text = BridgeClient.getOemInjectHint(),
                        fontSize = 12.5.sp,
                        color = HyperRed,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (status.connected) {
                    TextButton(
                        text = I18n.s(R.string.rebuild_render_pipeline),
                        onClick = {
                            onRebuild()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    )
                }
                TextButton(
                    text = I18n.s(R.string.done),
                    onClick = onDismiss,
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DiagRow(
    label: String,
    value: String,
    valueColor: Color = MiuixTheme.colorScheme.onSurfaceContainer,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.5.sp,
            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            modifier = Modifier.padding(end = 12.dp),
        )
        Text(
            text = value,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DiagDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.6.dp)
            .background(MiuixTheme.colorScheme.dividerLine),
    )
}

@Composable
fun ActivationSheet(
    show: Boolean,
    initialTab: Int,
    hasSuHint: Boolean,
    autoRootEnabled: Boolean,
    onAutoRootChange: (Boolean) -> Unit,
    shizukuAlive: Boolean,
    shizukuGranted: Boolean,
    shizukuInstalled: Boolean,
    shizukuRationale: Boolean,
    shizukuSummary: String,
    autoShizukuEnabled: Boolean,
    onAutoShizukuChange: (Boolean) -> Unit,
    mdnsHint: String,
    pairHost: String,
    onPairHostChange: (String) -> Unit,
    pairPort: String,
    onPairPortChange: (String) -> Unit,
    pairCode: String,
    onPairCodeChange: (String) -> Unit,
    connPort: String,
    onConnPortChange: (String) -> Unit,
    actStatusText: String,
    actStatusColor: Color,
    working: Boolean,
    pcAdbCommand: String,
    onSelectWirelessTab: () -> Unit,
    onRefreshShizuku: () -> Unit,
    onRunOrAuthShizuku: () -> Unit,
    onOpenShizukuApp: () -> Unit,
    onRunRoot: () -> Unit,
    onOpenDevOptions: () -> Unit,
    onSendPairNotif: () -> Unit,
    onRunWirelessPair: () -> Unit,
    onRunWirelessConnect: () -> Unit,
    onCopyAdbCmd: () -> Unit,
    onSkip: () -> Unit,
) {
    var tabIdx by remember(show, initialTab) { mutableIntStateOf(initialTab) }

    OverlayBottomSheet(
        show = show,
        title = I18n.s(R.string.activate_extbridge_core_service),
        onDismissRequest = onSkip,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = I18n.s(R.string.after_the_first_install_or),
                fontSize = 12.5.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            TabRowWithContour(
                tabs = listOf(I18n.s(R.string.wireless), "Shizuku", "Root", I18n.s(R.string.pc_adb)),
                selectedTabIndex = tabIdx,
                onTabSelected = { next ->
                    tabIdx = next
                    if (next == 0) onSelectWirelessTab()
                    if (next == 1) onRefreshShizuku()
                },
                modifier = Modifier.fillMaxWidth(),
            )

            when (tabIdx) {
                0 -> {
                    Card(
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.primary.copy(alpha = 0.10f),
                        ),
                        insideMargin = PaddingValues(12.dp),
                    ) {
                        Text(
                            text = mdnsHint.ifBlank { I18n.s(R.string.scanning_via_mdns_for_this) },
                            fontSize = 12.sp,
                            color = MiuixTheme.colorScheme.primary,
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            text = I18n.s(R.string.s_1_turn_on_wireless_debugging),
                            onClick = onOpenDevOptions,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = I18n.s(R.string.resend_pairing_notification),
                            onClick = onSendPairNotif,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    ExtTextField(
                        value = pairHost,
                        onValueChange = onPairHostChange,
                        label = I18n.s(R.string.device_ip_address_e_g),
                        singleLine = true,
                        resetKey = show,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExtTextField(
                            value = pairPort,
                            onValueChange = onPairPortChange,
                            label = I18n.s(R.string.pairing_port),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            resetKey = show,
                            modifier = Modifier.weight(1f),
                        )
                        ExtTextField(
                            value = pairCode,
                            onValueChange = onPairCodeChange,
                            label = I18n.s(R.string.s_6_digit_pairing_code),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            resetKey = show,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    ExtTextField(
                        value = connPort,
                        onValueChange = onConnPortChange,
                        label = I18n.s(R.string.connection_port_enough_alone_if),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        resetKey = show,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TextButton(
                            text = I18n.s(R.string.pair_activate),
                            enabled = !working,
                            onClick = onRunWirelessPair,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(
                            text = I18n.s(R.string.paired_connect),
                            enabled = !working,
                            onClick = onRunWirelessConnect,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                1 -> {
                    val bannerColor = when {
                        shizukuAlive && shizukuGranted -> HyperGreen.copy(alpha = 0.12f)
                        shizukuAlive -> MiuixTheme.colorScheme.primary.copy(alpha = 0.10f)
                        else -> MiuixTheme.colorScheme.secondaryContainer
                    }
                    val bannerTextColor = when {
                        shizukuAlive && shizukuGranted -> HyperGreen
                        shizukuAlive -> MiuixTheme.colorScheme.primary
                        else -> MiuixTheme.colorScheme.onSurfaceVariantSummary
                    }
                    Card(
                        colors = CardDefaults.defaultColors(color = bannerColor),
                        insideMargin = PaddingValues(13.dp),
                    ) {
                        Text(
                            text = shizukuSummary,
                            fontSize = 12.5.sp,
                            color = bannerTextColor,
                        )
                    }

                    Card(insideMargin = PaddingValues(14.dp)) {
                        val primaryText = when {
                            working -> I18n.s(R.string.activating_via_shizuku)
                            shizukuAlive && shizukuGranted -> I18n.s(R.string.activate_service_with_shizuku)
                            shizukuAlive && shizukuRationale -> I18n.s(R.string.grant_access_manually_in_shizuku)
                            shizukuAlive -> I18n.s(R.string.grant_shizuku_access_activate)
                            shizukuInstalled -> I18n.s(R.string.open_shizuku_to_start_its)
                            else -> I18n.s(R.string.about_download_shizuku)
                        }
                        TextButton(
                            text = primaryText,
                            enabled = !working,
                            onClick = {
                                if (shizukuAlive && !shizukuRationale) {
                                    onRunOrAuthShizuku()
                                } else {
                                    onOpenShizukuApp()
                                }
                            },
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Spacer(Modifier.height(8.dp))
                        if (shizukuAlive) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                TextButton(
                                    text = I18n.s(R.string.open_shizuku),
                                    onClick = onOpenShizukuApp,
                                    modifier = Modifier.weight(1f),
                                )
                                TextButton(
                                    text = I18n.s(R.string.refresh_status),
                                    onClick = onRefreshShizuku,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        } else {
                            TextButton(
                                text = I18n.s(R.string.refresh_shizuku_status),
                                onClick = onRefreshShizuku,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    Card {
                        SwitchPreference(
                            title = I18n.s(R.string.auto_activate_with_shizuku_on),
                            summary = I18n.s(R.string.silently_starts_the_daemon_when),
                            checked = autoShizukuEnabled,
                            onCheckedChange = onAutoShizukuChange,
                        )
                    }
                }

                2 -> {
                    Card(insideMargin = PaddingValues(14.dp)) {
                        Text(
                            text = if (hasSuHint) {
                                I18n.s(R.string.su_environment_detected_magisk_kernelsu)
                            } else {
                                I18n.s(R.string.for_rooted_devices_magisk_kernelsu)
                            },
                            fontSize = 13.sp,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(12.dp))
                        TextButton(
                            text = if (working) I18n.s(R.string.requesting_root_access) else I18n.s(R.string.register_activate_service_with_root),
                            enabled = !working,
                            onClick = onRunRoot,
                            colors = ButtonDefaults.textButtonColorsPrimary(),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Card {
                        SwitchPreference(
                            title = I18n.s(R.string.auto_activate_with_root_on),
                            summary = I18n.s(R.string.silently_start_the_daemon_if),
                            checked = autoRootEnabled,
                            onCheckedChange = onAutoRootChange,
                        )
                    }
                }

                else -> {
                    Text(
                        text = I18n.s(R.string.with_a_computer_connected_to),
                        fontSize = 12.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Card(
                        colors = CardDefaults.defaultColors(
                            color = MiuixTheme.colorScheme.secondaryContainer,
                        ),
                        insideMargin = PaddingValues(14.dp),
                    ) {
                        Text(
                            text = pcAdbCommand,
                            fontSize = 11.5.sp,
                            fontFamily = FontFamily.Monospace,
                            color = MiuixTheme.colorScheme.onSurfaceContainer,
                        )
                    }
                    TextButton(
                        text = I18n.s(R.string.copy_adb_activation_command),
                        onClick = onCopyAdbCmd,
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            if (actStatusText.isNotBlank()) {
                Card(insideMargin = PaddingValues(12.dp)) {
                    Text(
                        text = actStatusText,
                        fontSize = 12.sp,
                        color = actStatusColor,
                    )
                }
            }

            TextButton(
                text = I18n.s(R.string.not_now_browse_the_console),
                onClick = onSkip,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun PermissionChecklistDialog(
    show: Boolean,
    isDevGate: Boolean,
    notifOk: Boolean,
    overlayOk: Boolean,
    a11yOk: Boolean,
    onGrantNotif: () -> Unit,
    onGrantOverlay: () -> Unit,
    onGrantA11y: () -> Unit,
    onOpenRestricted: () -> Unit,
    onSkipOrContinue: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = if (isDevGate) I18n.s(R.string.before_developer_options_grant_permissio) else I18n.s(R.string.permission_health_check),
        summary = if (isDevGate) {
            I18n.s(R.string.for_the_wireless_debugging_pairing)
        } else {
            I18n.s(R.string.the_external_desktop_dock_mouse)
        },
        onDismissRequest = onSkipOrContinue,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            PermItemRow(I18n.s(R.string.persistent_notification_pairing_prompt), notifOk, onGrantNotif)
            PermItemRow(I18n.s(R.string.overlay_external_cursor), overlayOk, onGrantOverlay)
            PermItemRow(I18n.s(R.string.accessibility_gestures_overlay_required), a11yOk, onGrantA11y)

            if (!a11yOk) {
                TextButton(
                    text = I18n.s(R.string.accessibility_switch_greyed_out_open),
                    onClick = onOpenRestricted,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            Spacer(Modifier.height(4.dp))
            TextButton(
                text = if (notifOk && overlayOk && a11yOk) {
                    I18n.s(R.string.all_set_done)
                } else if (isDevGate) {
                    I18n.s(R.string.skip_for_now_go_to)
                } else {
                    I18n.s(R.string.later_in_settings)
                },
                colors = if (notifOk && overlayOk && a11yOk) {
                    ButtonDefaults.textButtonColorsPrimary()
                } else {
                    ButtonDefaults.textButtonColors()
                },
                onClick = onSkipOrContinue,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun PermItemRow(
    title: String,
    granted: Boolean,
    onGrant: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MiuixTheme.colorScheme.secondaryContainer)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Medium,
                color = MiuixTheme.colorScheme.onSurfaceContainer,
            )
            Text(
                text = if (granted) I18n.s(R.string.granted) else I18n.s(R.string.not_granted),
                fontSize = 11.5.sp,
                color = if (granted) HyperGreen else HyperAmber,
            )
        }
        if (!granted) {
            TextButton(
                text = I18n.s(R.string.turn_on),
                onClick = onGrant,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                insideMargin = PaddingValues(horizontal = 14.dp, vertical = 7.dp),
            )
        } else {
            StatusPillBadge(label = I18n.s(R.string.ready), dotColor = HyperGreen)
        }
    }
}

@Composable
fun DevOptionsGuideDialog(
    show: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayDialog(
        show = show,
        title = I18n.s(R.string.guide_first_visit_to_developer),
        summary = I18n.s(R.string.a_wireless_debugging_pairing_notificatio),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Card(
                colors = CardDefaults.defaultColors(color = MiuixTheme.colorScheme.secondaryContainer),
                insideMargin = PaddingValues(14.dp),
            ) {
                Text(
                    text = I18n.s(R.string.s_1_wireless_debugging_tap_pair) +
                        I18n.s(R.string.s_2_usb_debugging_security_settings),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceContainer,
                )
            }
            TextButton(
                text = I18n.s(R.string.got_it_open_developer_options),
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColorsPrimary(),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun CustomResolutionDialog(
    show: Boolean,
    initialW: Int,
    initialH: Int,
    onApply: (Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var wText by remember(show, initialW) { mutableStateOf(initialW.toString()) }
    var hText by remember(show, initialH) { mutableStateOf(initialH.toString()) }

    OverlayDialog(
        show = show,
        title = I18n.s(R.string.custom_render_resolution),
        summary = I18n.s(R.string.range_640_480_7680_4320),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ExtTextField(
                    value = wText,
                    onValueChange = { wText = it },
                    label = I18n.s(R.string.width_w),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    resetKey = show,
                    modifier = Modifier.weight(1f),
                )
                Text("×", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                ExtTextField(
                    value = hText,
                    onValueChange = { hText = it },
                    label = I18n.s(R.string.height_h),
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    resetKey = show,
                    modifier = Modifier.weight(1f),
                )
            }
            TextButton(
                text = I18n.s(R.string.swap_w_h),
                onClick = {
                    val tmp = wText
                    wText = hText
                    hText = tmp
                },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(
                    text = I18n.s(R.string.cancel),
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    text = I18n.s(R.string.apply),
                    onClick = {
                        val cw = wText.trim().toIntOrNull() ?: initialW
                        val ch = hText.trim().toIntOrNull() ?: initialH
                        if (maxOf(cw, ch) in 640..7680 && minOf(cw, ch) in 480..4320) {
                            onApply(cw, ch)
                            onDismiss()
                        }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun EdidAndRefreshSheet(
    show: Boolean,
    selectedFps: Float,
    modesRaw: String,
    selectedPhysModeId: Int,
    onSelectFps: (Float) -> Unit,
    onSelectPhysMode: (Int, Int, Int, Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val fpsPresets = listOf(60f, 75f, 90f, 120f, 144f, 165f)
    val parsedModes = remember(modesRaw) {
        if (modesRaw.isBlank()) emptyList()
        else modesRaw.split(";").mapNotNull { item ->
            val kv = item.split(":")
            if (kv.size != 2) return@mapNotNull null
            val id = kv[0].toIntOrNull() ?: return@mapNotNull null
            val rf = kv[1].split("@")
            if (rf.size != 2) return@mapNotNull null
            val wh = rf[0].split("x")
            if (wh.size != 2) return@mapNotNull null
            val pw = wh[0].toIntOrNull() ?: return@mapNotNull null
            val ph = wh[1].toIntOrNull() ?: return@mapNotNull null
            val pf = rf[1].toFloatOrNull() ?: 60f
            QuadMode(id, pw, ph, pf)
        }
    }

    OverlayBottomSheet(
        show = show,
        title = I18n.s(R.string.physical_signal_target_refresh_rate),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = I18n.s(R.string.note_on_some_hyperos_models),
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            SmallTitle(I18n.s(R.string.target_render_refresh_rate), insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                fpsPresets.take(3).forEach { f ->
                    val sel = kotlin.math.abs(f - selectedFps) < 1f && selectedPhysModeId == -1
                    TextButton(
                        text = "${f.toInt()} Hz",
                        onClick = { onSelectFps(f) },
                        colors = if (sel) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                fpsPresets.drop(3).forEach { f ->
                    val sel = kotlin.math.abs(f - selectedFps) < 1f && selectedPhysModeId == -1
                    TextButton(
                        text = "${f.toInt()} Hz",
                        onClick = { onSelectFps(f) },
                        colors = if (sel) ButtonDefaults.textButtonColorsPrimary() else ButtonDefaults.textButtonColors(),
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            SmallTitle(I18n.s(R.string.modes_reported_by_the_display), insideMargin = PaddingValues(horizontal = 4.dp, vertical = 2.dp))
            if (parsedModes.isEmpty()) {
                Card(insideMargin = PaddingValues(14.dp)) {
                    Text(
                        text = I18n.s(R.string.no_edid_mode_data_from),
                        fontSize = 13.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            } else {
                Card(insideMargin = PaddingValues(vertical = 6.dp)) {
                    parsedModes.forEachIndexed { idx, m ->
                        if (idx > 0) DiagDivider()
                        val sel = (m.id == selectedPhysModeId)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectPhysMode(m.id, m.w, m.h, m.fps)
                                    onDismiss()
                                }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "${m.w} × ${m.h} @ ${String.format("%.1f", m.fps)} Hz",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (sel) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.onSurfaceContainer,
                                )
                                Text(
                                    text = I18n.s(R.string.hardware_mode_id, m.id),
                                    fontSize = 11.5.sp,
                                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                )
                            }
                            if (sel) {
                                StatusPillBadge(I18n.s(R.string.selected), MiuixTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

private data class QuadMode(val id: Int, val w: Int, val h: Int, val fps: Float)

@Composable
fun MirrorPresetManagerSheet(
    show: Boolean,
    slots: List<String>,
    onUpdateSlots: (List<String>) -> Unit,
    onEditMemo: () -> Unit,
    onResetDefault: () -> Unit,
    onDismiss: () -> Unit,
) {
    var pickingSlotIdx by remember(show) { mutableStateOf<Int?>(null) } // null=list, -1=add, >=0=replace

    OverlayBottomSheet(
        show = show,
        title = if (pickingSlotIdx == null) I18n.s(R.string.manage_sidebar_info_cards) else if (pickingSlotIdx == -1) I18n.s(R.string.add_sidebar_card) else I18n.s(R.string.replace_card),
        onDismissRequest = {
            if (pickingSlotIdx != null) pickingSlotIdx = null else onDismiss()
        },
    ) {
        if (pickingSlotIdx != null) {
            val targetIdx = pickingSlotIdx ?: -1
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(BridgeClient.MIRROR_PRESET_KEYS.indices.toList()) { i ->
                        val key = BridgeClient.MIRROR_PRESET_KEYS[i]
                        val title = BridgeClient.MIRROR_PRESET_TITLES[i]
                        val desc = BridgeClient.MIRROR_PRESET_DESCS[i]
                        Card(
                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                            onClick = {
                                val next = slots.toMutableList()
                                if (targetIdx >= 0 && targetIdx < next.size) {
                                    next[targetIdx] = key
                                } else {
                                    next.add(key)
                                }
                                onUpdateSlots(next)
                                pickingSlotIdx = null
                            },
                        ) {
                            Text(title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Text(desc, fontSize = 12.sp, color = MiuixTheme.colorScheme.onSurfaceVariantSummary)
                        }
                    }
                }
                TextButton(
                    text = I18n.s(R.string.back_to_enabled_list),
                    onClick = { pickingSlotIdx = null },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 480.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = I18n.s(R.string.enabled_cards_tap_a_name, slots.size),
                    fontSize = 12.5.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(slots.indices.toList()) { idx ->
                        val key = slots[idx]
                        Card(
                            insideMargin = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { pickingSlotIdx = idx },
                                ) {
                                    Text(
                                        text = "${idx + 1}. ${BridgeClient.mirrorPresetTitle(key)}",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    val pIdx = BridgeClient.mirrorPresetIndex(key)
                                    if (pIdx >= 0) {
                                        Text(
                                            text = BridgeClient.MIRROR_PRESET_DESCS[pIdx],
                                            fontSize = 11.5.sp,
                                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                                if (key == "memo") {
                                    TextButton(
                                        text = I18n.s(R.string.note),
                                        onClick = onEditMemo,
                                        insideMargin = PaddingValues(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                IconButton(
                                    enabled = idx > 0,
                                    onClick = {
                                        val next = slots.toMutableList()
                                        val item = next.removeAt(idx)
                                        next.add(idx - 1, item)
                                        onUpdateSlots(next)
                                    },
                                ) {
                                    Icon(ExtVectorIcons.ArrowUp, I18n.s(R.string.move_up), modifier = Modifier.size(18.dp))
                                }
                                IconButton(
                                    enabled = idx < slots.lastIndex,
                                    onClick = {
                                        val next = slots.toMutableList()
                                        val item = next.removeAt(idx)
                                        next.add(idx + 1, item)
                                        onUpdateSlots(next)
                                    },
                                ) {
                                    Icon(ExtVectorIcons.ArrowDown, I18n.s(R.string.move_down), modifier = Modifier.size(18.dp))
                                }
                                if (slots.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val next = slots.toMutableList()
                                            next.removeAt(idx)
                                            onUpdateSlots(next)
                                        },
                                    ) {
                                        Icon(
                                            ExtVectorIcons.TrashDelete,
                                            I18n.s(R.string.remove),
                                            tint = HyperRed,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TextButton(
                        text = I18n.s(R.string.add_card),
                        onClick = { pickingSlotIdx = -1 },
                        colors = ButtonDefaults.textButtonColorsPrimary(),
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        text = I18n.s(R.string.reset_to_default),
                        onClick = onResetDefault,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
fun MirrorMemoDialog(
    show: Boolean,
    initialText: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var memo by remember(show, initialText) { mutableStateOf(initialText) }
    OverlayDialog(
        show = show,
        title = I18n.s(R.string.edit_sidebar_quick_note),
        summary = I18n.s(R.string.syncs_to_the_sidebar_on),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            ExtTextField(
                value = memo,
                onValueChange = { memo = it },
                label = I18n.s(R.string.type_a_to_do_meeting),
                minLines = 3,
                maxLines = 6,
                resetKey = show,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(I18n.s(R.string.cancel), onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = I18n.s(R.string.save_sync),
                    onClick = {
                        onSave(memo.trim())
                        onDismiss()
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun CustomMirrorColorDialog(
    show: Boolean,
    initialColorInt: Int,
    onApplyColor: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var hex by remember(show, initialColorInt) {
        mutableStateOf(String.format("#%06X", 0xFFFFFF and initialColorInt))
    }
    val swatches = listOf(
        I18n.s(R.string.midnight_navy) to 0xFF0B132B.toInt(),
        I18n.s(R.string.deep_sea_teal) to 0xFF072227.toInt(),
        I18n.s(R.string.dark_wine) to 0xFF2B0B18.toInt(),
        I18n.s(R.string.titanium_grey) to 0xFF1C1E26.toInt(),
        I18n.s(R.string.matcha_white) to 0xFFE8F3EA.toInt(),
        I18n.s(R.string.warm_cream) to 0xFFFBF6EE.toInt(),
    )

    OverlayDialog(
        show = show,
        title = I18n.s(R.string.custom_external_screen_background),
        summary = I18n.s(R.string.enter_a_rrggbb_hex_value),
        onDismissRequest = onDismiss,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            ExtTextField(
                value = hex,
                onValueChange = { hex = it },
                label = "#RRGGBB",
                singleLine = true,
                resetKey = show,
                modifier = Modifier.fillMaxWidth(),
            )
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                swatches.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        pair.forEach { (name, cInt) ->
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MiuixTheme.colorScheme.secondaryContainer)
                                    .clickable { hex = String.format("#%06X", 0xFFFFFF and cInt) }
                                    .padding(horizontal = 10.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .background(Color(cInt))
                                        .border(1.dp, Color.Gray.copy(alpha = 0.4f), CircleShape),
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(name, fontSize = 12.5.sp, maxLines = 1)
                            }
                        }
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TextButton(I18n.s(R.string.cancel), onClick = onDismiss, modifier = Modifier.weight(1f))
                TextButton(
                    text = I18n.s(R.string.apply_colour),
                    onClick = {
                        val normalized = if (hex.trim().startsWith("#")) hex.trim() else "#${hex.trim()}"
                        runCatching { android.graphics.Color.parseColor(normalized) }
                            .onSuccess { parsed ->
                                onApplyColor(parsed)
                                onDismiss()
                            }
                    },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun MirrorWidgetSlotSheet(
    show: Boolean,
    slotIndex: Int,
    boundWidgetLabel: String?,
    currentRatioIdx: Int,
    candidates: List<WidgetCandidateItem>,
    loading: Boolean,
    onChangeRatio: (Int) -> Unit,
    onClearWidget: () -> Unit,
    onPickCandidate: (AppWidgetProviderInfo) -> Unit,
    onDismiss: () -> Unit,
) {
    var query by remember(show) { mutableStateOf("") }
    val filtered = remember(candidates, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) candidates
        else candidates.filter {
            it.title.lowercase().contains(q) || it.subtitle.lowercase().contains(q)
        }
    }

    OverlayBottomSheet(
        show = show,
        title = I18n.s(R.string.sidebar_widget_slot, slotIndex + 1),
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 500.dp)
                .padding(bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (boundWidgetLabel != null) {
                Card {
                    OverlayDropdownPreference(
                        title = I18n.s(R.string.current_widget, boundWidgetLabel),
                        summary = I18n.s(R.string.adjust_the_widget_s_aspect),
                        items = BridgeClient.MIRROR_WIDGET_RATIO_LABELS.toList(),
                        selectedIndex = currentRatioIdx.coerceIn(0, BridgeClient.MIRROR_WIDGET_RATIO_LABELS.lastIndex),
                        onSelectedIndexChange = onChangeRatio,
                    )
                }
                TextButton(
                    text = I18n.s(R.string.remove_this_slot_s_widget),
                    onClick = {
                        onClearWidget()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            ExtTextField(
                value = query,
                onValueChange = { query = it },
                label = I18n.s(R.string.search_widgets_by_name_or),
                singleLine = true,
                resetKey = show,
                modifier = Modifier.fillMaxWidth(),
            )

            if (loading) {
                Text(
                    text = I18n.s(R.string.loading_installed_widgets),
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(filtered) { item ->
                        Card(
                            insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                            onClick = {
                                onDismiss()
                                onPickCandidate(item.info)
                            },
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (item.iconBitmap != null) {
                                    Image(
                                        bitmap = item.iconBitmap,
                                        contentDescription = item.title,
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(RoundedCornerShape(9.dp)),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        item.subtitle,
                                        fontSize = 11.5.sp,
                                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
