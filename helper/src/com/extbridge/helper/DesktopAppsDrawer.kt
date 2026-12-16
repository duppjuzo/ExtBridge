package com.extbridge.helper

import android.app.ActivityOptions
import android.app.NotificationManager
import android.appwidget.AppWidgetHost
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProviderInfo
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import java.io.File
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.util.DisplayMetrics
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.snap
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import com.extbridge.helper.ui.ActivationSheet
import com.extbridge.helper.ui.CustomMirrorColorDialog
import com.extbridge.helper.ui.CustomResolutionDialog
import com.extbridge.helper.ui.DevOptionsGuideDialog
import com.extbridge.helper.ui.DiagnosticsSheet
import com.extbridge.helper.ui.EdidAndRefreshSheet
import com.extbridge.helper.ui.ExtHyperTheme
import com.extbridge.helper.ui.ExtTextField
import com.extbridge.helper.ui.ExtThemePrefs
import com.extbridge.helper.ui.ExtVectorIcons
import com.extbridge.helper.ui.HyperAmber
import com.extbridge.helper.ui.HyperBentoTile
import com.extbridge.helper.ui.HyperBlue
import com.extbridge.helper.ui.HyperGreen
import com.extbridge.helper.ui.HyperPurple
import com.extbridge.helper.ui.HyperRed
import com.extbridge.helper.ui.MirrorLayoutSelectorGrid
import com.extbridge.helper.ui.MirrorMemoDialog
import com.extbridge.helper.ui.MirrorPresetManagerSheet
import com.extbridge.helper.ui.MirrorWidgetSlotSheet
import com.extbridge.helper.ui.PermissionChecklistDialog
import com.extbridge.helper.ui.StatusPillBadge
import com.extbridge.helper.ui.WidgetCandidateItem
import com.extbridge.helper.ui.isEffectiveDark
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.MiuixScrollBehavior
import top.yukonga.miuix.kmp.basic.NavigationBar
import top.yukonga.miuix.kmp.basic.NavigationBarItem
import top.yukonga.miuix.kmp.basic.NavigationRail
import top.yukonga.miuix.kmp.basic.NavigationRailItem
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.SmallTopAppBar
import top.yukonga.miuix.kmp.basic.Switch
import top.yukonga.miuix.kmp.basic.TabRowWithContour
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TopAppBar
import top.yukonga.miuix.kmp.overlay.OverlayBottomSheet
import top.yukonga.miuix.kmp.overlay.OverlayDialog
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference
import top.yukonga.miuix.kmp.preference.SliderPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.utils.PressFeedbackType
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Column count of the desktop app drawer grid; the drag math derives slot geometry from it. */
private const val DRAG_COLUMNS = 6

@Composable
private fun DesktopAppTile(
    app: MainActivity.AppRuleEntry,
    blacklisted: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (app.icon != null) {
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                colorFilter = if (blacklisted) {
                    ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
                } else null,
                modifier = Modifier.size(48.dp),
            )
        } else {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(MiuixTheme.colorScheme.secondaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    app.label.take(1),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(if (blacklisted) HyperRed else Color.Transparent),
            )
            Spacer(Modifier.width(2.dp))
            Text(
                text = app.label,
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun DesktopAppsDrawer(
    show: Boolean,
    onDismiss: () -> Unit,
) {
    val appCtx = LocalContext.current
    val drawerScope = rememberCoroutineScope()
    val desktopAppCandidates = remember { mutableStateListOf<MainActivity.AppRuleEntry>() }
    var desktopBlacklist by remember { mutableStateOf<Set<String>>(emptySet()) }
    var desktopIconSize by remember { mutableIntStateOf(DesktopAppsPolicy.ICON_MEDIUM) }
    var desktopWallpaperId by remember { mutableIntStateOf(DesktopAppsPolicy.WALLPAPER_MIN) }
    var desktopWallpaperUri by remember { mutableStateOf("") }
    var desktopPrivacy by remember { mutableStateOf(false) }
    var desktopAppsLoading by remember { mutableStateOf(false) }
    val desktopPrivacyRunning = remember { mutableStateListOf<String>() }

    fun notifyDesktopAppsPolicyChanged() {
        appCtx.sendBroadcast(DesktopAppsPolicy.changedBroadcast(appCtx))
    }

    fun desktopWallpaperBrush(id: Int): Brush = when (id) {
        DesktopAppsPolicy.WALLPAPER_MIN + 1 -> Brush.linearGradient(
            listOf(Color(0xFF3B1D18), Color(0xFF8A3A20), Color(0xFF20100F))
        )
        DesktopAppsPolicy.WALLPAPER_MIN + 2 -> Brush.linearGradient(
            listOf(Color(0xFF062E2B), Color(0xFF0F766E), Color(0xFF071A1A))
        )
        DesktopAppsPolicy.WALLPAPER_MIN + 3 -> Brush.linearGradient(
            listOf(Color(0xFF1F2937), Color(0xFF4B5563), Color(0xFF0B1120))
        )
        else -> Brush.linearGradient(
            listOf(Color(0xFF0B1120), Color(0xFF16213E), Color(0xFF0F172A))
        )
    }

    fun applyDesktopIconSize(size: Int) {
        desktopIconSize = size
        DesktopAppsPolicy.setIconSize(appCtx, size)
        notifyDesktopAppsPolicyChanged()
    }

    fun applyDesktopWallpaper(id: Int) {
        desktopWallpaperId = id
        desktopWallpaperUri = ""
        DesktopAppsPolicy.setWallpaperId(appCtx, id)
        notifyDesktopAppsPolicyChanged()
    }

    fun toggleDesktopBlacklist(pkg: String) {
        val next = desktopBlacklist.toMutableSet()
        if (!next.add(pkg)) next.remove(pkg)
        desktopBlacklist = next
        DesktopAppsPolicy.setBlacklist(appCtx, next)
        if (desktopPrivacy) desktopPrivacyRunning.remove(pkg)
        notifyDesktopAppsPolicyChanged()
    }

    fun drawableToImageBitmap(d: Drawable?, maxPx: Int): ImageBitmap? {
        if (d == null) return null
        return runCatching {
            val w = d.intrinsicWidth.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val h = d.intrinsicHeight.takeIf { it > 0 }?.coerceAtMost(maxPx) ?: maxPx
            val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            d.setBounds(0, 0, w, h)
            d.draw(canvas)
            bmp.asImageBitmap()
        }.getOrNull()
    }

    fun storeWallpaperCopy(uri: Uri): String? = runCatching {
        val dir = File(appCtx.filesDir, "desktop")
        if (!dir.isDirectory && !dir.mkdirs()) return@runCatching null
        val target = File(dir, "wallpaper.img")
        val source = appCtx.contentResolver.openInputStream(uri) ?: return@runCatching null
        source.use { input ->
            target.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
        }
        Uri.fromFile(target).toString()
    }.getOrNull()

    fun launchDesktopApp(pkg: String) {
        val launch = appCtx.packageManager.getLaunchIntentForPackage(pkg)
        val cls = launch?.component?.className
        if (cls.isNullOrEmpty()) {
            Toast.makeText(appCtx, "无法解析应用启动入口", Toast.LENGTH_SHORT).show()
            return
        }
        Thread {
            val ok = BridgeClient.launchComponent(pkg, cls)
            drawerScope.launch {
                if (ok) {
                    if (desktopPrivacy && pkg !in desktopPrivacyRunning) {
                        desktopPrivacyRunning.add(pkg)
                    }
                    val label = desktopAppCandidates.firstOrNull { it.pkg == pkg }?.label ?: pkg
                    Toast.makeText(appCtx, "已在大屏打开：$label", Toast.LENGTH_SHORT).show()
                } else {
                    val displayId = BridgeClient.getStatus().vdId
                    if (displayId > 0) {
                        runCatching {
                            val opts = ActivityOptions.makeBasic().setLaunchDisplayId(displayId)
                            launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            appCtx.startActivity(launch, opts.toBundle())
                            if (desktopPrivacy && pkg !in desktopPrivacyRunning) {
                                desktopPrivacyRunning.add(pkg)
                            }
                        }.onFailure {
                            Toast.makeText(appCtx, "请先在控制台激活扩展桌面", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(appCtx, "请先在控制台激活扩展桌面", Toast.LENGTH_SHORT).show()
                    }
                }
            }
        }.start()
    }

    fun loadDesktopAppCandidatesAsync() {
        if (desktopAppsLoading) return
        desktopAppsLoading = true
        Thread {
            val pm = appCtx.packageManager
            val q = Intent(Intent.ACTION_MAIN, null).addCategory(Intent.CATEGORY_LAUNCHER)
            val ris = pm.queryIntentActivities(q, 0)
            val dedup = LinkedHashMap<String, MainActivity.AppRuleEntry>()
            for (ri in ris) {
                val ai = ri.activityInfo ?: continue
                val pkg = ai.packageName
                if (pkg == appCtx.packageName || dedup.containsKey(pkg)) continue
                val label = ri.loadLabel(pm).toString().ifBlank { pkg }
                val iconBmp = runCatching { drawableToImageBitmap(ri.loadIcon(pm), 72) }.getOrNull()
                dedup[pkg] = MainActivity.AppRuleEntry(pkg = pkg, label = label, icon = iconBmp, mode = 0)
            }
            val ordered = ArrayList<MainActivity.AppRuleEntry>(dedup.size)
            val remaining = LinkedHashMap(dedup)
            for (pkg in DesktopAppsPolicy.getOrder(appCtx)) {
                remaining.remove(pkg)?.let { ordered.add(it) }
            }
            ordered.addAll(remaining.values.sortedBy { it.label.lowercase(Locale.getDefault()) })
            drawerScope.launch {
                desktopAppCandidates.clear()
                desktopAppCandidates.addAll(ordered)
                desktopBlacklist = DesktopAppsPolicy.getBlacklist(appCtx)
                desktopIconSize = DesktopAppsPolicy.getIconSize(appCtx)
                desktopWallpaperId = DesktopAppsPolicy.getWallpaperId(appCtx)
                desktopWallpaperUri = DesktopAppsPolicy.getWallpaperUri(appCtx)
                desktopPrivacy = DesktopAppsPolicy.isPrivacyMode(appCtx)
                desktopAppsLoading = false
            }
        }.start()
    }

    var menuPkg by remember(show) { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val gridState = rememberLazyGridState()
    // Real spacing between cells; it is part of the slot pitch and must never be dropped.
    val hGapPx = with(density) { 2.dp.toPx() }
    val vGapPx = with(density) { 4.dp.toPx() }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var settlingId by remember { mutableStateOf<String?>(null) }
    // INVARIANT: the list order is never touched while a drag is in progress.  Only these
    // values change, and they describe a purely *visual* displacement; the reorder is
    // committed exactly once, on release.  Reading geometry out of a list that was mutating
    // in the same frame is what produced every earlier bug.
    /** Accumulated finger movement since the grab. */
    var dragTotal by remember { mutableStateOf(Offset.Zero) }
    /** List index of the dragged item, frozen for the whole gesture. */
    var dragFromIndex by remember { mutableIntStateOf(-1) }
    /** Slot index under the finger; equal to dragFromIndex means "no move at all". */
    var dragToIndex by remember { mutableIntStateOf(-1) }
    /** Pointer position at the grab, in grid viewport coordinates. */
    var dragGrabPoint by remember { mutableStateOf(Offset.Zero) }
    /** Layout top-left of the dragged item at the grab, in grid viewport coordinates. */
    var dragAnchorTopLeft by remember { mutableStateOf(Offset.Zero) }
    /** One slot step: measured cell extent plus the real gap. */
    var dragPitch by remember { mutableStateOf(Offset.Zero) }
    /** Layout top-left of the slot under the finger, captured while it is visible. */
    var dragToTopLeft by remember { mutableStateOf(Offset.Zero) }
    var dragTranslation by remember { mutableStateOf(Offset.Zero) }
    var gridOrigin by remember { mutableStateOf(Offset.Zero) }
    var sheetOrigin by remember { mutableStateOf(Offset.Zero) }
    var gridHeightPx by remember { mutableIntStateOf(0) }
    var suppressTapUntil by remember { mutableLongStateOf(0L) }
    // Settle animation is driven by a *token*, so the starting offset can be written in the
    // same frame as the reorder.  Recreating the progress Animatable per release makes it
    // start at exactly 0 without a suspend call, which removes the one stale frame that made
    // the landing look chaotic.
    // Settle generation counter.  Bumping it invalidates any settle still in flight, so a
    // stale coroutine can never write a translation into a newer gesture.
    var settleGen by remember { mutableIntStateOf(0) }
    val dragScale = remember { Animatable(1f) }

    fun itemTopLeft(index: Int): Offset? =
        gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.index == index }
            ?.let { Offset(it.offset.x.toFloat(), it.offset.y.toFloat()) }

    /**
     * The item occupying [point], in grid viewport coordinates.
     *
     * Hit tests the *measured rectangles* the grid reported.  No hand-computed slot grid is
     * involved, so nothing can drift, and a cell only wins once the pointer is inside it --
     * which is exactly the "must cross the boundary" rule that keeps a stationary long press
     * from reordering anything.
     */
    fun itemAt(point: Offset): Int {
        val visible = gridState.layoutInfo.visibleItemsInfo
        if (visible.isEmpty()) return -1
        visible.firstOrNull { info ->
            point.x >= info.offset.x && point.x < info.offset.x + info.size.width &&
                point.y >= info.offset.y && point.y < info.offset.y + info.size.height
        }?.let { return it.index }
        // Pointer sits in a gap between cells, or outside the grid: snap to the nearest one.
        return visible.minByOrNull { info ->
            val dx = point.x - (info.offset.x + info.size.width / 2f)
            val dy = point.y - (info.offset.y + info.size.height / 2f)
            dx * dx + dy * dy
        }?.index ?: -1
    }

    /**
     * Visual displacement of item [index] while [from] is dragged onto [to].
     *
     * Each affected item takes its neighbour's slot, i.e. a plain index shift; turning that
     * into pixels through the column count handles row wrapping without special cases.
     */
    fun displaceFor(index: Int, from: Int, to: Int, pitch: Offset): Offset {
        if (from < 0 || to < 0 || from == to) return Offset.Zero
        val dir = if (to > from) -1 else 1
        val affected = if (dir < 0) index in (from + 1)..to else index in to until from
        if (!affected) return Offset.Zero
        val shifted = index + dir
        if (shifted < 0) return Offset.Zero
        return Offset(
            ((shifted % DRAG_COLUMNS) - (index % DRAG_COLUMNS)) * pitch.x,
            ((shifted / DRAG_COLUMNS) - (index / DRAG_COLUMNS)) * pitch.y,
        )
    }

    /**
     * Same displacement as [displaceFor], but in the grid's *own* coordinates.
     *
     * Multiplying a cell pitch cannot agree with the real layout: every cell is laid out on
     * integer pixels, while the pitch is a float, so the error grows with the distance between
     * the two cells.  Simply reading where the destination cell already is makes the entry sit
     * exactly where it will land, so releasing cannot nudge it by those one to three pixels.
     * Falls back to the arithmetic when either cell is outside the viewport.
     */
    fun shiftToNeighbourOf(index: Int): Offset {
        if (dragFromIndex < 0 || dragToIndex < 0) return Offset.Zero
        if (dragFromIndex == dragToIndex) return Offset.Zero
        val dir = if (dragToIndex > dragFromIndex) -1 else 1
        val affected = if (dir < 0) {
            index in (dragFromIndex + 1)..dragToIndex
        } else {
            index in dragToIndex until dragFromIndex
        }
        if (!affected) return Offset.Zero
        val here = itemTopLeft(index)
        val there = itemTopLeft(index + dir)
        return if (here != null && there != null) {
            there - here
        } else {
            displaceFor(index, dragFromIndex, dragToIndex, dragPitch)
        }
    }

    fun visibleInfoFor(pkg: String) =
        gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == pkg }

    // Auto-scroll while the pointer rests near the top / bottom edge of the grid.  The scroll
    // itself lives in its own effect: this loop only nudges the state, and [scrollWatcher]
    // re-glues the tile afterwards, once the new layout actually exists.
    LaunchedEffect(draggingId, settlingId) {
        if (draggingId == null || settlingId != null) return@LaunchedEffect
        while (true) {
            // Pace the scroll to the frame clock instead of a 16 ms timer.  `dispatchRawDelta`
            // updates the scroll position immediately, but `layoutInfo` only catches up on the
            // next measure pass; a timer can fire several times between two frames (the debug
            // build easily drops frames) and the layout then trails the real scroll position by
            // a whole row.  That stale geometry is what `itemAt` and `itemTopLeft` read when the
            // finger lifts, so the drop was aimed at a slot already scrolled out of sight.
            withFrameNanos { }
            // Stop the very frame the finger leaves: the effect is only cancelled once the
            // recomposition reaches it, and every extra tick scrolls the grid by another step,
            // which moves the slot out from under the release position.
            if (draggingId == null || settlingId != null) break
            if (gridHeightPx <= 0) continue
            // Keep this in grid-local coordinates.  Mixing the grid's root position with a
            // local offset made the zones depend on where the grid happened to sit, and the
            // downward zone is the one that reaches past the grid into the button area.
            val localY = dragGrabPoint.y + dragTotal.y
            val edge = with(density) { 56.dp.toPx() }
            val step = with(density) { 10.dp.toPx() }
            val delta = when {
                localY < edge -> -step
                localY > gridHeightPx - edge -> step
                else -> 0f
            }
            if (delta != 0f) gridState.dispatchRawDelta(delta)
        }
    }

    // Fires after every layout pass.  The tile itself never needs this: it is drawn outside
    // the scrolling content, so its position is purely finger-driven and scrolling must not
    // move it.  What does change while the content scrolls under a resting finger is which
    // slot the finger is over, so that is re-resolved here -- no pointer event is generated
    // for it.
    LaunchedEffect(draggingId, settlingId) {
        if (draggingId == null || settlingId != null) return@LaunchedEffect
        snapshotFlow {
            val first = gridState.layoutInfo.visibleItemsInfo.firstOrNull()
            (first?.index ?: -1) to (first?.offset?.y ?: 0)
        }.collect {
            val hit = itemAt(dragGrabPoint + dragTotal)
            if (hit >= 0) {
                dragToIndex = hit
                itemTopLeft(hit)?.let { dragToTopLeft = it }
            }
        }
    }

    fun persistOrder() {
        DesktopAppsPolicy.setOrder(appCtx, desktopAppCandidates.map { it.pkg })
        notifyDesktopAppsPolicyChanged()
    }

    /** Resolves the tile under [at] and takes over the gesture. */
    fun beginDrag(at: Offset) {
        val index = itemAt(at)
        val app = desktopAppCandidates.getOrNull(index) ?: return
        val info = gridState.layoutInfo.visibleItemsInfo
            .firstOrNull { it.index == index } ?: return
        val topLeft = Offset(info.offset.x.toFloat(), info.offset.y.toFloat())
        dragPitch = Offset(info.size.width + hGapPx, info.size.height + vGapPx)
        draggingId = app.pkg
        settlingId = null
        // Invalidate any settle still running from a previous gesture.
        settleGen += 1
        dragFromIndex = index
        dragToIndex = index
        dragToTopLeft = topLeft
        dragAnchorTopLeft = topLeft
        dragGrabPoint = at
        dragTotal = Offset.Zero
        dragTranslation = Offset.Zero
        scope.launch {
            dragScale.snapTo(1f)
            dragScale.animateTo(1.1f, spring(dampingRatio = 0.6f, stiffness = 900f))
        }
        suppressTapUntil = SystemClock.uptimeMillis() + 10_000L
    }

    fun continueDrag(total: Offset) {
        dragTotal = total
        // Drawn outside the scrolling content, so the tile maps 1:1 onto the finger: no
        // scroll compensation, otherwise auto-scroll drags it away from the pointer.
        dragTranslation = total
        // Which slot is the finger over?  Purely measured rectangles, so an unmoved finger
        // keeps resolving to the original slot and nothing reorders.
        val hit = itemAt(dragGrabPoint + dragTotal)
        if (hit >= 0) {
            dragToIndex = hit
            itemTopLeft(hit)?.let { dragToTopLeft = it }
        }
    }

    fun finishDrag(pkg: String, cancelled: Boolean, dragged: Boolean) {
        val from = dragFromIndex
        val to = dragToIndex
        // Commit only now, and only if the finger really left the original slot.  Because the
        // list was never touched during the gesture, this is the single write that can move
        // an item, which makes an accidental reorder on a plain long press impossible.
        val reorder = !cancelled && from >= 0 && to >= 0 && to != from

        // Where the lifted tile has to end up, expressed as a translation from the slot it
        // started in.  It keeps animating the *same* state object, starting from its current
        // value, so the release frame cannot jump: there is no source swap at all.
        val slotNow = if (reorder) (itemTopLeft(to) ?: dragToTopLeft) else Offset.Zero
        val settleTarget = if (reorder) slotNow - dragAnchorTopLeft else Offset.Zero
        settleGen += 1
        val gen = settleGen

        if (reorder) {
            // The lazy grid re-anchors its scroll position by item *key*: it keeps the first
            // visible entry pinned to the same pixel.  Removing an entry from above the viewport
            // moves every later entry one cell back, so that pinned entry also changes row
            // (index 18 at row 3 col 0 becomes index 17 at row 2 col 5) and the whole board
            // slides up by a full row.  Grid geometry is cell based, so restoring the same
            // (index, offset) keeps every pixel where it was and only the contents of the cells
            // change -- which is exactly what a reorder is.
            val preFirst = gridState.firstVisibleItemIndex
            val preOff = gridState.firstVisibleItemScrollOffset
            // One atomic snapshot: the grid must never observe the half-reordered list.
            Snapshot.withMutableSnapshot {
                val item = desktopAppCandidates.removeAt(from)
                desktopAppCandidates.add(to, item)
                settlingId = pkg
                dragFromIndex = -1
                dragToIndex = -1
            }
            gridState.requestScrollToItem(preFirst, preOff)
            persistOrder()
        } else {
            Snapshot.withMutableSnapshot {
                if (!cancelled && dragTranslation != Offset.Zero) settlingId = pkg
                dragFromIndex = -1
                dragToIndex = -1
            }
        }

        val needsSettle = reorder || dragTranslation != Offset.Zero
        val startAt = dragTranslation
        scope.launch {
            launch { dragScale.animateTo(1f, spring(dampingRatio = 0.82f, stiffness = 780f)) }
            // Read the landing slot only now.  The measurement above was taken before the
            // commit and before the auto-scroller's last tick had been laid out, so it could
            // point a whole row away from the row the item actually ends up in; that made the
            // tile fly to the previous row and then jump down once the list caught up.
            var target = settleTarget
            if (reorder) {
                withFrameNanos { }
                target = (itemTopLeft(to) ?: slotNow) - dragAnchorTopLeft
            }
            if (needsSettle) {
                val cursor = Animatable(startAt, Offset.VectorConverter)
                cursor.animateTo(
                    target,
                    spring(dampingRatio = 1f, stiffness = 560f),
                ) {
                    if (settleGen == gen) dragTranslation = value
                }
            }
            if (settleGen == gen) {
                dragTranslation = target
                settlingId = null
                // Dropping the overlay and revealing the list entry happen together, and the
                // entry already sits in exactly the slot the overlay just animated into.
                draggingId = null
                dragTranslation = Offset.Zero
            }
        }
        // A long press that never became a drag opens the per-app menu.  "Never became a drag"
        // is decided by the gesture detector crossing touch slop, not by the net distance, so
        // a small in-cell wiggle can no longer pop the menu.
        if (!cancelled && !dragged && !reorder) {
            menuPkg = pkg
        }
        suppressTapUntil = SystemClock.uptimeMillis() + 260L
    }

    val wallpaperPicker = rememberLauncherForActivityResult(
        // The system photo picker, not a document browser: a wallpaper is always an image and
        // picking one out of a file tree was a needless detour through folders.
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                // The picker only grants a short-lived read on its result, while the desktop
                // reads the wallpaper back on every later launch, so keep our own copy.
                val stored = withContext(Dispatchers.IO) { storeWallpaperCopy(uri) }
                val value = stored ?: uri.toString()
                desktopWallpaperUri = value
                DesktopAppsPolicy.setWallpaperUri(appCtx, value)
                notifyDesktopAppsPolicyChanged()
            }
        }
    }

    LaunchedEffect(show) {
        if (show && desktopAppCandidates.isEmpty() && !desktopAppsLoading) {
            loadDesktopAppCandidatesAsync()
        }
    }

    OverlayBottomSheet(
        show = show,
        title = "扩展桌面应用",
        onDismissRequest = { onDismiss() },
    ) {
        // The sheet body is wrapped so the dragged tile can be drawn as the *last* child.
        // It used to live in a box around the grid only, which meant dragging downwards put
        // it underneath the "完成" button and it vanished behind it.  The lifted tile has to
        // float above the whole sheet, including the parts below the grid.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .onGloballyPositioned { sheetOrigin = it.positionInRoot() },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    // The sheet now sizes itself instead of hugging its content: the grid
                    // below takes whatever is left, so the drawer is as tall as the screen
                    // allows and every spare dp becomes a visible row of icons.
                    .heightIn(max = 700.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp),
            ) {
            Text(
                text = "列表顺序就是外接屏顺序。点击打开，长按拖动排序；原地松手可加入黑名单。",
                fontSize = 12.sp,
                color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(30.dp),
            ) {
                // 图标大小
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "图标大小",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(MiuixTheme.colorScheme.secondaryContainer)
                            .padding(3.dp),
                    ) {
                        listOf(
                            DesktopAppsPolicy.ICON_SMALL to "小",
                            DesktopAppsPolicy.ICON_MEDIUM to "中",
                            DesktopAppsPolicy.ICON_LARGE to "大",
                        ).forEach { (value, label) ->
                            DesktopSizeChip(
                                label = label,
                                selected = desktopIconSize == value,
                                onClick = { applyDesktopIconSize(value) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
                // 大屏壁纸
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "大屏壁纸",
                        fontSize = 12.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(11.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (id in DesktopAppsPolicy.WALLPAPER_MIN..DesktopAppsPolicy.WALLPAPER_MAX) {
                            val active = desktopWallpaperId == id && desktopWallpaperUri.isEmpty()
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(desktopWallpaperBrush(id))
                                    .border(
                                        width = if (active) 2.5.dp else 1.dp,
                                        color = if (active) HyperBlue else Color.White.copy(alpha = 0.24f),
                                        shape = CircleShape,
                                    )
                                    .clickable { applyDesktopWallpaper(id) },
                            ) {
                                if (active) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(10.dp)
                                            .clip(CircleShape)
                                            .background(Color.White),
                                    )
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(MiuixTheme.colorScheme.secondaryContainer)
                                .border(
                                    width = if (desktopWallpaperUri.isNotEmpty()) 2.5.dp else 1.dp,
                                    color = if (desktopWallpaperUri.isNotEmpty()) {
                                        HyperBlue
                                    } else {
                                        Color.White.copy(alpha = 0.24f)
                                    },
                                    shape = CircleShape,
                                )
                                .clickable {
                                    wallpaperPicker.launch(
                                        PickVisualMediaRequest(
                                            ActivityResultContracts.PickVisualMedia.ImageOnly,
                                        ),
                                    )
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text("+", fontSize = 18.sp, fontWeight = FontWeight.Medium)
                        }
                    }
                }
            }
            // 隐私模式
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("隐私模式", fontSize = 12.sp)
                    Text(
                        text = if (desktopPrivacy) {
                            "大屏初始为空白，从平板打开应用后才显示"
                        } else {
                            "关闭时大屏直接显示全部应用"
                        },
                        fontSize = 10.5.sp,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
                Switch(
                    checked = desktopPrivacy,
                    onCheckedChange = { next ->
                        desktopPrivacy = next
                        if (!next) desktopPrivacyRunning.clear()
                        DesktopAppsPolicy.setPrivacyMode(appCtx, next)
                        notifyDesktopAppsPolicyChanged()
                    },
                    modifier = Modifier.height(24.dp),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "${desktopAppCandidates.size} 个应用 · ${desktopBlacklist.size} 个已隐藏",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "红点 = 不显示在大屏",
                    fontSize = 11.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                )
            }

            when {
                desktopAppsLoading -> Text(
                    text = "正在读取已安装应用…",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                desktopAppCandidates.isEmpty() -> Text(
                    text = "没有读取到可启动的应用",
                    fontSize = 13.sp,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(vertical = 16.dp),
                )
                else -> Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .heightIn(min = 220.dp)
                        .onGloballyPositioned {
                            gridOrigin = it.positionInRoot()
                            gridHeightPx = it.size.height
                        },
                ) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(DRAG_COLUMNS),
                        state = gridState,
                        modifier = Modifier
                            .fillMaxSize()
                            // The gesture lives on the container, not on the tiles.  A tile
                            // can be removed from composition mid-drag (its slot scrolls
                            // away), and that would cancel a per-item pointerInput -- which
                            // is exactly what made long drags "let go" on their own.
                            .pointerInput(Unit) {
                                detectDesktopDragTap(
                                    onTap = { at ->
                                        if (SystemClock.uptimeMillis() >= suppressTapUntil) {
                                            val index = itemAt(at)
                                            val pkg = desktopAppCandidates
                                                .getOrNull(index)?.pkg
                                            if (pkg != null) launchDesktopApp(pkg)
                                        }
                                    },
                                    onDragStart = { at -> beginDrag(at) },
                                    onDrag = { total -> continueDrag(total) },
                                    onDragEnd = { dragged ->
                                        draggingId?.let { finishDrag(it, false, dragged) }
                                    },
                                    onDragCancel = {
                                        draggingId?.let { finishDrag(it, true, true) }
                                    },
                                )
                            },
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        userScrollEnabled = draggingId == null,
                    ) {
                        gridItems(desktopAppCandidates, key = { it.pkg }) { app ->
                            val isSource = draggingId == app.pkg
                            // Neighbours make room while the drag is live.  This is a pure
                            // visual offset: the list order itself does not change until
                            // release.
                            val selfIndex = desktopAppCandidates.indexOfFirst { it.pkg == app.pkg }
                            // Only while the finger is still down; once the reorder is
                            // committed their layout already holds the new slots.
                            val dragActive = draggingId != null && settlingId == null
                            // Where this entry has to be while the finger holds it aside: one
                            // whole cell per affected entry.
                            val targetShift = if (dragActive && !isSource) {
                                shiftToNeighbourOf(selfIndex)
                            } else {
                                Offset.Zero
                            }
                            // An explicit Animatable, not `animateOffsetAsState`: that helper
                            // captures its AnimationSpec inside a LaunchedEffect that never
                            // restarts, so the spec handed in at first composition is the one
                            // used forever -- which is why tuning the spring there had no
                            // effect and it kept overshooting a few pixels.  Keying the effect
                            // on the target re-reads the spec every time.
                            val shiftAnim = remember {
                                Animatable(Offset.Zero, Offset.VectorConverter)
                            }
                            LaunchedEffect(dragActive, targetShift) {
                                if (dragActive) {
                                    // Every entry glides, including the ones wrapping to the
                                    // previous row's last cell (they have to travel the full
                                    // width).  Snapping those looked inconsistent: the icon
                                    // landing in the last column appeared there while all of its
                                    // neighbours were still sliding.  The tween is kept short so
                                    // a long wrap does not read as an icon flying over the row.
                                    shiftAnim.animateTo(
                                        targetShift,
                                        tween(
                                            durationMillis = 180,
                                            easing = FastOutSlowInEasing,
                                        ),
                                    )
                                } else {
                                    // Release: the committed layout already holds the new
                                    // slots, so the offset must not animate out.
                                    shiftAnim.snapTo(Offset.Zero)
                                }
                            }
                            val neighbourShift = if (dragActive) shiftAnim.value else Offset.Zero
                            // The dragged tile is drawn by the overlay above the grid, so the
                            // list entry is just an invisible placeholder that keeps the gap.
                            DesktopAppTile(
                                app = app,
                                blacklisted = desktopBlacklist.contains(app.pkg),
                                modifier = Modifier
                                    .height(92.dp)
                                    .graphicsLayer {
                                        translationX = if (isSource) 0f else neighbourShift.x
                                        translationY = if (isSource) 0f else neighbourShift.y
                                        alpha = if (isSource) 0f else 1f
                                    }
                                    .padding(horizontal = 2.dp, vertical = 4.dp),
                            )
                        }
                    }

                }
            }

                TextButton(
                    text = "完成",
                    onClick = { onDismiss() },
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // The tile under the finger.  Drawn last, so it stays on top of everything in the
            // sheet -- most importantly the button below the grid, which a downward drag
            // crosses on its way to the bottom edge.
            val liftedApp = draggingId?.let { pkg ->
                desktopAppCandidates.firstOrNull { it.pkg == pkg }
            }
            if (liftedApp != null) {
                Box(
                    modifier = Modifier
                        .offset {
                            val at = gridOrigin - sheetOrigin +
                                dragAnchorTopLeft + dragTranslation
                            IntOffset(at.x.roundToInt(), at.y.roundToInt())
                        }
                        .width(
                            with(density) {
                                (dragPitch.x - hGapPx).coerceAtLeast(0f).toDp()
                            },
                        )
                        .height(
                            with(density) {
                                (dragPitch.y - vGapPx).coerceAtLeast(0f).toDp()
                            },
                        )
                        .graphicsLayer {
                            scaleX = dragScale.value
                            scaleY = dragScale.value
                        },
                ) {
                    DesktopAppTile(
                        app = liftedApp,
                        blacklisted = desktopBlacklist.contains(liftedApp.pkg),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 2.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }

    val menuApp = menuPkg?.let { pkg -> desktopAppCandidates.firstOrNull { it.pkg == pkg } }
    OverlayDialog(
        show = menuApp != null,
        title = menuApp?.label ?: "",
        summary = if (menuApp != null && desktopBlacklist.contains(menuApp.pkg)) {
            "已隐藏，不会出现在大屏桌面"
        } else {
            "正在大屏桌面显示"
        },
        onDismissRequest = { menuPkg = null },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            TextButton(
                text = "打开",
                onClick = {
                    menuApp?.let { launchDesktopApp(it.pkg) }
                    menuPkg = null
                },
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(
                text = if (menuApp != null && desktopBlacklist.contains(menuApp.pkg)) "移出黑名单" else "加入黑名单",
                onClick = {
                    menuApp?.let { toggleDesktopBlacklist(it.pkg) }
                    menuPkg = null
                },
                colors = ButtonDefaults.textButtonColors(
                    color = HyperRed.copy(alpha = 0.12f),
                    textColor = HyperRed,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}


@Composable
private fun DesktopSizeChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) HyperBlue else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) Color.White else MiuixTheme.colorScheme.onSurfaceVariantSummary,
        )
    }
}

