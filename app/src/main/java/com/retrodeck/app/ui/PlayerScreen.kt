package com.retrodeck.app.ui

import androidx.activity.compose.BackHandler
import com.retrodeck.app.R
import androidx.compose.ui.res.stringResource
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import kotlinx.coroutines.delay
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrodeck.app.SkinPrefs
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.skins.CoachTarget
import com.retrodeck.app.ui.skins.Form
import com.retrodeck.app.ui.skins.PlayerActions
import com.retrodeck.app.ui.skins.Skin
import com.retrodeck.app.ui.skins.SkinCatalog
import com.retrodeck.app.ui.skins.SkinEnv
import com.retrodeck.app.ui.skins.SpotShape
import com.retrodeck.app.ui.skins.Txt
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import com.retrodeck.app.ui.skins.VARIANT_CUSTOM
import com.retrodeck.app.ui.skins.VARIANT_DYNAMIC
import com.retrodeck.app.ui.skins.resolveBodyColor
import com.retrodeck.app.ui.skins.drawTips
import com.retrodeck.app.ui.render.Align
import com.retrodeck.app.ui.render.Faces
import com.retrodeck.app.ui.render.text

@Composable
fun PlayerScreen(
    np: NowPlaying,
    skinId: String,
    variants: Map<String, Int>,
    customs: Map<String, Int>,
    tabletop: Form.Tabletop?,
    accessGranted: Boolean,
    audioGranted: Boolean,
    onGrantAccess: () -> Unit,
    onRequestAudio: () -> Unit,
    onAddWidget: (() -> Unit)?,
) {
    val context = LocalContext.current
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    var libraryOpen by rememberSaveable { mutableStateOf(false) }
    var menuAnchor by remember(skinId) { mutableStateOf<CoachTarget?>(null) }
    var artAnchor by remember(skinId) { mutableStateOf<CoachTarget?>(null) }
    var musicAnchor by remember(skinId) { mutableStateOf<CoachTarget?>(null) }
    val flags by SkinPrefs.flags.collectAsState()
    val skin = SkinCatalog.byId(skinId)
    // The music menu shown on the device's own screen (MENU on the click wheel, the handhelds' MENU pill).
    val browser = remember(context) { com.retrodeck.app.ui.skins.MusicBrowser(context) }
    val askMusic = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { ok -> browser.permissionResult(ok) }
    browser.onThemes = { pickerOpen = true }
    browser.askPermission = { askMusic.launch(com.retrodeck.app.media.LocalLibrary.permission) }
    LaunchedEffect(skinId) { browser.close() }
    BackHandler(enabled = browser.isOpen && !pickerOpen && !libraryOpen) { browser.back() }
    // Asked for when it's needed: on the first visit, and when Play is pressed with nothing to play yet
    var connectOpen by rememberSaveable { mutableStateOf(false) }
    val nothingToPlay by rememberUpdatedState(!accessGranted && !np.hasTrack)
    val actions = remember(context) {
        object : PlayerActions {
            override fun playPause() {
                if (nothingToPlay && com.retrodeck.app.media.LastSource.get(context) == null) connectOpen = true
                else PlayerRepository.playPause(context)
            }
            override fun next() = PlayerRepository.next(context)
            override fun previous() = PlayerRepository.previous(context)
            override fun stop() = PlayerRepository.pause(context)
            override fun seekBy(deltaMs: Long) = PlayerRepository.seekBy(deltaMs)
            override fun seekTo(positionMs: Long) = PlayerRepository.seekTo(positionMs)
            override fun volumeUp() = PlayerRepository.volumeUp(context)
            override fun volumeDown() = PlayerRepository.volumeDown(context)
            override fun openMenu() { pickerOpen = true }
            override fun toggleShuffle() = PlayerRepository.toggleShuffle()
            override fun cycleRepeat() = PlayerRepository.cycleRepeat()
            override fun toggleRawArt() = SkinPrefs.toggleFlag("raw_" + SkinPrefs.skinId.value)
            override fun openLibrary() { libraryOpen = true }
            override fun nextVariant() {
                val s = SkinCatalog.byId(SkinPrefs.skinId.value)
                val cur = SkinPrefs.variantOf(s.id)
                if (s.variants.size > 1) SkinPrefs.selectVariant(s.id, if (cur < 0) 0 else (cur + 1) % s.variants.size)
            }
        }
    }

    // The phone face is the device: no backdrop, no margins, no app chrome.
    Crossfade(skin, animationSpec = tween(350), label = "skin") { s ->
        BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
            val form = tabletop ?: if (maxWidth > maxHeight) Form.Landscape else Form.Portrait
            val v = variants[s.id] ?: 0
            s.device(
                SkinEnv(
                    np, actions, form, v,
                    custom = resolveBodyColor(v, customs[s.id], np.art),
                    rawArt = "raw_${s.id}" in flags,
                    onMenuAnchor = { if (s.id == skinId && it != menuAnchor) menuAnchor = it },
                    onArtAnchor = { if (s.id == skinId && it != artAnchor) artAnchor = it },
                    onMusicAnchor = { if (s.id == skinId && it != musicAnchor) musicAnchor = it },
                    browser = browser,
                ),
            )
        }
    }

    // A friendly nudge to rate, shown rarely and only once the person has used the app for real
    val activity = context as? android.app.Activity
    LaunchedEffect(np.hasTrack) {
        RateApp.noteUse(context, np.hasTrack)
        if (activity != null && np.hasTrack && RateApp.shouldPrompt(context)) {
            kotlinx.coroutines.delay(25_000)
            if (PlayerRepository.state.value.isPlaying && !pickerOpen && !libraryOpen) RateApp.askInApp(activity)
        }
    }

    // First-run flow: pick what to play (or just look around) → the widget → this skin's tips → live meters,
    // and those only once a song is really playing.
    val firstVisit = "welcomed" !in flags
    val leaveWelcome = { connectOpen = false; SkinPrefs.setFlag("welcomed", true) }
    val hasWidget = remember(flags) {
        android.appwidget.AppWidgetManager.getInstance(context)
            .getAppWidgetIds(android.content.ComponentName(context, com.retrodeck.app.widget.RetroWidgetReceiver::class.java)).isNotEmpty()
    }
    when {
        pickerOpen || libraryOpen -> Unit
        !accessGranted && !np.hasTrack && (firstVisit || connectOpen) -> Onboarding(
            onGrant = { leaveWelcome(); onGrantAccess() },
            onLibrary = { leaveWelcome(); libraryOpen = true },
            onLook = leaveWelcome,
        )
        onAddWidget != null && !firstVisit && "widget_offer" !in flags && !hasWidget -> WidgetOffer(
            onAdd = { SkinPrefs.setFlag("widget_offer", true); onAddWidget() },
            onSkip = { SkinPrefs.setFlag("widget_offer", true) },
        )
        "tips_v2_${skin.id}" !in flags -> {
            // Small one-at-a-time hints instead of the big tips card (TipsOverlay, switched off for now).
            val m = menuAnchor
            val a = artAnchor
            val mu = musicAnchor
            if (m != null && a != null) {
                val steps = listOfNotNull(
                    // on devices whose MENU is the music menu, the menu tip below already says so
                    mu?.takeIf { it.rect != m.rect }?.let { it to stringResource(R.string.hint_music) },
                    m to stringResource(R.string.hint_menu),
                    a to stringResource(R.string.hint_art),
                )
                CoachMarks(skin.id, steps) {
                    SkinPrefs.setFlag("tips_v2_${skin.id}", true)
                    SkinPrefs.setFlag("music_hint_${skin.id}", true)
                }
            }
        }
        !audioGranted && np.isPlaying && "asked_audio" !in flags -> AudioPrompt(
            onAllow = { SkinPrefs.setFlag("asked_audio", true); onRequestAudio() },
            onSkip = { SkinPrefs.setFlag("asked_audio", true) },
        )
        // people who already saw the tips get a single pointer to the new music control
        "music_hint_${skin.id}" !in flags && musicAnchor != null && !browser.isOpen -> {
            CoachMarks("music_" + skin.id, listOf(musicAnchor!! to stringResource(R.string.hint_music))) {
                SkinPrefs.setFlag("music_hint_${skin.id}", true)
            }
        }
    }

    AnimatedVisibility(pickerOpen, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
        BackHandler { pickerOpen = false }
        SkinPicker(
            current = skinId,
            variants = variants,
            customs = customs,
            art = np.art,
            accessGranted = accessGranted,
            onPick = { SkinPrefs.select(it); pickerOpen = false },
            onVariant = { id, v -> SkinPrefs.select(id); SkinPrefs.selectVariant(id, v); pickerOpen = false },
            onCustom = { id, argb -> SkinPrefs.select(id); SkinPrefs.setCustomColor(id, argb); pickerOpen = false },
            onDismiss = { pickerOpen = false },
            onAddWidget = onAddWidget,
            onGrantAccess = onGrantAccess,
            onShowTips = { SkinPrefs.setFlag("tips_v2_$skinId", false); pickerOpen = false },
            onShare = { shareApp(context) },
            onOpenLibrary = { pickerOpen = false; libraryOpen = true },
        )
    }

    AnimatedVisibility(libraryOpen, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
        BackHandler { libraryOpen = false }
        LibrarySheet(
            np,
            onConnect = if (accessGranted) null else ({ libraryOpen = false; onGrantAccess() }),
            onDismiss = { libraryOpen = false },
        )
    }
}

@Composable
internal fun Chip(text: String, modifier: Modifier = Modifier, highlight: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (highlight) Color(0xFFFF5A36) else Color.White.copy(alpha = 0.1f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Txt(text, TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun Card(scrim: Float = 0.72f, alignment: Alignment = Alignment.Center, onOutside: () -> Unit = {}, content: @Composable () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = scrim))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onOutside)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = alignment,
    ) {
        Column(
            Modifier.widthIn(max = 420.dp).clip(RoundedCornerShape(24.dp)).background(Color(0xFF1C1D22))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) { content() }
    }
}

@Composable
internal fun PrimaryButton(text: String, onClick: () -> Unit) = Box(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFFFF5A36)).clickable(onClick = onClick).padding(vertical = 14.dp),
    contentAlignment = Alignment.Center,
) { Txt(text, TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }

@Composable
internal fun SecondaryButton(text: String, onClick: () -> Unit) = Box(
    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).border(1.dp, Color(0xFF3A3C44), RoundedCornerShape(14.dp)).clickable(onClick = onClick).padding(vertical = 14.dp),
    contentAlignment = Alignment.Center,
) { Txt(text, TextStyle(color = Color.White, fontSize = 15.sp)) }

private val Body = TextStyle(color = Color(0xFFCFD2DA), fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 21.sp)
private val Small = TextStyle(color = Color(0xFF8E93A0), fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp)

@Composable
private fun Onboarding(onGrant: () -> Unit, onLibrary: () -> Unit, onLook: () -> Unit) = Card(0.2f, Alignment.BottomCenter, onLook) {
    BackHandler(onBack = onLook)
    Txt(stringResource(R.string.onboarding_title), TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), maxLines = 2)
    Spacer(Modifier.height(10.dp))
    Txt(stringResource(R.string.onboarding_body), Body, maxLines = 4)
    Spacer(Modifier.height(8.dp))
    Txt(stringResource(R.string.onboarding_privacy), Small, maxLines = 6)
    Spacer(Modifier.height(6.dp))
    PrivacyLink()
    Spacer(Modifier.height(20.dp))
    PrimaryButton(stringResource(R.string.onboarding_allow), onGrant)
    Spacer(Modifier.height(10.dp))
    SecondaryButton(stringResource(R.string.onboarding_local), onLibrary)
    Spacer(Modifier.height(4.dp))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(onClick = onLook).padding(vertical = 14.dp), contentAlignment = Alignment.Center) {
        Txt(stringResource(R.string.onboarding_look), TextStyle(color = Color(0xFFCFD2DA), fontSize = 15.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun WidgetOffer(onAdd: () -> Unit, onSkip: () -> Unit) = Card(0.2f, Alignment.BottomCenter, onSkip) {
    BackHandler(onBack = onSkip)
    Txt(stringResource(R.string.widget_offer_title), TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), maxLines = 2)
    Spacer(Modifier.height(10.dp))
    Txt(stringResource(R.string.widget_offer_body), Body, maxLines = 4)
    Spacer(Modifier.height(20.dp))
    PrimaryButton(stringResource(R.string.widget_offer_add), onAdd)
    Spacer(Modifier.height(10.dp))
    SecondaryButton(stringResource(R.string.not_now), onSkip)
}

@Composable
private fun AudioPrompt(onAllow: () -> Unit, onSkip: () -> Unit) = Card {
    Txt(stringResource(R.string.audio_title), TextStyle(color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center), maxLines = 2)
    Spacer(Modifier.height(10.dp))
    Txt(stringResource(R.string.audio_body), Body, maxLines = 4)
    Spacer(Modifier.height(8.dp))
    Txt(stringResource(R.string.audio_privacy), Small, maxLines = 3)
    Spacer(Modifier.height(6.dp))
    PrivacyLink()
    Spacer(Modifier.height(20.dp))
    PrimaryButton(stringResource(R.string.allow), onAllow)
    Spacer(Modifier.height(10.dp))
    SecondaryButton(stringResource(R.string.not_now), onSkip)
}

@Composable
private fun PrivacyLink() {
    val context = LocalContext.current
    val url = "https://alvistech.vercel.app/retrodeck/privacy"
    Txt(stringResource(R.string.privacy_policy), TextStyle(color = Color(0xFFFFB13B), fontSize = 12.sp, fontWeight = FontWeight.SemiBold),
        modifier = Modifier.clickable {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        })
}

/**
 * First-visit hints: one small bubble at a time next to the thing it explains, with a form-fitting
 * spotlight cutout shaped to the target. No blocking scrim; tap the bubble (or wait) to move on.
 */
@Composable
private fun CoachMarks(key: String, steps: List<Pair<CoachTarget, String>>, onDone: () -> Unit) {
    var i by remember(key) { mutableIntStateOf(0) }
    val step = i.coerceAtMost(steps.lastIndex)
    val (target, msg) = steps[step]
    val last = step == steps.lastIndex
    val advance = { if (last) onDone() else i = step + 1 }
    LaunchedEffect(key, step) { delay(7_000); advance() }
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Restart), label = "p")
    val ring = Color(0xFFFFB13B)
    val density = LocalDensity.current
    var bubbleSize by remember { mutableStateOf(IntSize.Zero) }

    fun androidx.compose.ui.graphics.drawscope.DrawScope.drawTargetShape(
        r: Rect,
        shape: SpotShape,
        color: Color,
        style: DrawStyle = Fill,
        blendMode: BlendMode = BlendMode.SrcOver,
    ) {
        when (shape) {
            SpotShape.Oval -> drawOval(color, r.topLeft, r.size, style = style, blendMode = blendMode)
            is SpotShape.RoundRect -> {
                val rad = r.minDimension * shape.cornerFraction
                rotate(shape.angleDegrees, r.center) {
                    drawRoundRect(color, r.topLeft, r.size, CornerRadius(rad, rad), style = style, blendMode = blendMode)
                }
            }
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        Canvas(
            Modifier
                .fillMaxSize()
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val baseRect = target.rect.inflate(5.dp.toPx())
            val pulseRect = baseRect.inflate(pulse * 10.dp.toPx())
            drawRect(Color.Black.copy(alpha = 0.34f))
            drawTargetShape(baseRect, target.shape, Color.Black, style = Fill, blendMode = BlendMode.Clear)
            drawTargetShape(baseRect, target.shape, ring, style = Stroke(2.5.dp.toPx()))
            drawTargetShape(pulseRect, target.shape, ring.copy(alpha = (1f - pulse) * 0.7f), style = Stroke(2.dp.toPx()))
        }

        val bubbleW = minOf(maxWidth - 32.dp, 280.dp)
        val measuredH = with(density) { if (bubbleSize.height > 0) bubbleSize.height.toDp() else 92.dp }
        val padPx = with(density) { 5.dp.toPx() }
        val baseRect = target.rect.inflate(padPx)
        val angleRad = when (val s = target.shape) {
            is SpotShape.RoundRect -> Math.toRadians(s.angleDegrees.toDouble())
            SpotShape.Oval -> 0.0
        }
        val halfH = (abs(baseRect.height / 2f * cos(angleRad)) + abs(baseRect.width / 2f * sin(angleRad))).toFloat()
        val topBound = with(density) { (baseRect.center.y - halfH).toDp() }
        val bottomBound = with(density) { (baseRect.center.y + halfH).toDp() }
        val cx = with(density) { baseRect.center.x.toDp() }

        val gap = 14.dp
        val vMargin = 20.dp
        val maxY = (maxHeight - measuredH - vMargin).coerceAtLeast(vMargin)
        val belowY = bottomBound + gap
        val aboveY = topBound - measuredH - gap
        val y = when {
            belowY + measuredH <= maxHeight - vMargin -> belowY
            aboveY >= vMargin -> aboveY
            (maxHeight - bottomBound) >= topBound -> belowY.coerceIn(vMargin, maxY)
            else -> aboveY.coerceIn(vMargin, maxY)
        }
        val x = (cx - bubbleW / 2).coerceIn(16.dp, (maxWidth - bubbleW - 16.dp).coerceAtLeast(16.dp))

        Column(
            Modifier
                .offset { androidx.compose.ui.unit.IntOffset(x.roundToPx(), y.roundToPx()) }
                .onSizeChanged { bubbleSize = it }
                .width(bubbleW)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xF01C1D22))
                .border(1.dp, ring.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                .clickable { advance() }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Txt(msg, TextStyle(color = Color.White, fontSize = 14.sp, lineHeight = 19.sp), maxLines = 5)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (steps.size > 1) Txt("${step + 1} / ${steps.size}", TextStyle(color = Color(0xFF8E93A0), fontSize = 12.sp))
                Spacer(Modifier.weight(1f))
                Txt(if (last) stringResource(R.string.got_it) else stringResource(R.string.next), TextStyle(color = ring, fontSize = 14.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}

/**
 * (Switched off for now — replaced by [CoachMarks].) First visit to a skin: its tips, drawn as a real piece of the device (its plastic, screen and button),
 * with spotlights on the theme-menu control and on the tappable album art.
 */
@Composable
private fun TipsOverlay(skin: Skin, body: Color, anchor: Rect?, art: Rect?, onDone: () -> Unit) {
    val look = skin.tipLook ?: com.retrodeck.app.ui.skins.TipLooks.ClickPod
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(1100), RepeatMode.Restart), label = "p")
    val density = LocalDensity.current
    val ringColor = Color(0xFFFFB13B)
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .clickable(remember { MutableInteractionSource() }, null) {}
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawBehind {
                drawRect(Color.Black.copy(alpha = 0.72f))
                fun spot(a: Rect, label: String) {
                    val r = maxOf(a.width, a.height) * 0.6f + 12f
                    drawCircle(Color.Black, r, a.center, blendMode = BlendMode.Clear)
                    drawCircle(ringColor, r + 6f, a.center, style = Stroke(4f))
                    drawCircle(ringColor.copy(alpha = 1f - pulse), r + 6f + pulse * 36f, a.center, style = Stroke(3f))
                    val below = a.center.y + r + 46f < size.height
                    // keep the whole label on screen
                    val half = com.retrodeck.app.ui.render.measureText(label, 30f, Faces.sansBlack, 0.12f) / 2 + 12f
                    text(label, a.center.x.coerceIn(half, size.width - half), if (below) a.center.y + r + 40f else a.center.y - r - 18f, 30f, ringColor, Faces.sansBlack, Align.Center, spacing = 0.12f)
                }
                anchor?.let { spot(it, "THEMES & COLORS") }
                art?.let { spot(it, "TAP ME: ORIGINAL ART") }
            },
    ) {
        val widthPx = with(density) { minOf(maxWidth - 40.dp, 440.dp).toPx() }
        val note = if (anchor != null) stringResource(R.string.hint_menu_ring) else null
        val lay = remember(widthPx, skin.id) { com.retrodeck.app.ui.skins.layoutTips(look, skin.name, skin.tips, note, widthPx) }
        // put the card top or bottom, whichever covers less of the spotlights (art + menu control)
        val hPx = with(density) { maxHeight.toPx() }
        val margin = with(density) { 20.dp.toPx() }
        fun covered(top: Float): Float = listOfNotNull(art, anchor).sumOf { a ->
            val r = a.inflate(maxOf(a.width, a.height) * 0.3f + 40f)
            val ov = minOf(r.bottom, top + lay.height) - maxOf(r.top, top)
            ov.coerceAtLeast(0f).toDouble() * r.width
        }.toFloat()
        val atTop = covered(hPx - margin - lay.height) <= covered(margin)
        Box(
            Modifier
                .align(if (atTop) Alignment.BottomCenter else Alignment.TopCenter)
                .safeDrawingPadding()
                .padding(vertical = 20.dp)
                .size(with(density) { lay.width.toDp() }, with(density) { lay.height.toDp() }),
        ) {
            Canvas(Modifier.fillMaxSize()) { drawTips(look, lay, body) }
            com.retrodeck.app.ui.render.Pressable(
                onDone,
                Modifier
                    .offset { androidx.compose.ui.unit.IntOffset(lay.button.left.toInt(), lay.button.top.toInt()) }
                    .size(with(density) { lay.button.width.toDp() }, with(density) { lay.button.height.toDp() }),
            ) { p -> look.buttonPaint(this, Rect(Offset.Zero, size), p, look.button, body) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SkinPicker(
    current: String,
    variants: Map<String, Int>,
    customs: Map<String, Int>,
    art: android.graphics.Bitmap?,
    accessGranted: Boolean,
    onPick: (String) -> Unit,
    onVariant: (String, Int) -> Unit,
    onCustom: (String, Int) -> Unit,
    onDismiss: () -> Unit,
    onAddWidget: (() -> Unit)?,
    onGrantAccess: () -> Unit,
    onShowTips: () -> Unit,
    onShare: () -> Unit,
    onOpenLibrary: () -> Unit,
) {
    var editing by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val artImg = remember(art) { art?.asImageBitmap() }
    val flags by SkinPrefs.flags.collectAsState()
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
            .safeDrawingPadding()
            .padding(horizontal = 8.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .fillMaxWidth()
                .heightIn(max = 760.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF16171B))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(14.dp),
        ) {
            Txt(stringResource(R.string.menu_title), TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black))
            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(top = 8.dp, bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!accessGranted) Chip(stringResource(R.string.menu_connect_music), highlight = true, onClick = onGrantAccess)
                Chip(stringResource(R.string.menu_my_music), onClick = onOpenLibrary)
                if (onAddWidget != null) Chip(stringResource(R.string.menu_home_widget), onClick = onAddWidget)
                val turnKey = com.retrodeck.app.widget.WidgetTurn.flag(current)
                val turnOn = turnKey in flags
                Chip(if (turnOn) stringResource(R.string.menu_turn_widget_on) else stringResource(R.string.menu_turn_widget)) { SkinPrefs.setFlag(turnKey, !turnOn) }
                if (!RateApp.rated(context)) Chip(stringResource(R.string.menu_rate)) { RateApp.openStore(context); onDismiss() }
                Chip(stringResource(R.string.menu_tips), onClick = onShowTips)
                val sfxOn = "sfx_off" !in flags
                val hapticsOn = "haptics_off" !in flags
                Chip(if (sfxOn) stringResource(R.string.menu_clicks_on) else stringResource(R.string.menu_clicks_off)) { SkinPrefs.setFlag("sfx_off", sfxOn) }
                Chip(if (hapticsOn) stringResource(R.string.menu_haptics_on) else stringResource(R.string.menu_haptics_off)) { SkinPrefs.setFlag("haptics_off", hapticsOn) }
                Chip(stringResource(R.string.menu_share), onClick = onShare)
            }
            // open with the current device in view (it may be at the bottom of the list)
            // equal-height cards (sized to the tallest card's content, not a fixed height)
            val scroll = rememberScrollState()
            var currentTop by remember { mutableStateOf(-1) }
            LaunchedEffect(currentTop) { if (currentTop > 0) scroll.scrollTo(currentTop) }
            Box(Modifier.weight(1f, fill = false).verticalScroll(scroll)) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                EqualHeightGrid(minCell = 148.dp, spacing = 8.dp) {
                SkinCatalog.all.forEach { s ->
                    val selected = s.id == current
                    val v = variants[s.id] ?: 0
                    Column(
                        Modifier
                            .then(if (selected) Modifier.onGloballyPositioned { currentTop = it.positionInParent().y.toInt() } else Modifier)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF22242A))
                            .border(2.dp, if (selected) Color(0xFFFF5A36) else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { onPick(s.id) }
                            .padding(10.dp),
                    ) {
                        Txt(s.name, TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                        Txt(skinDescription(s), TextStyle(color = Color(0xFF8E93A0), fontSize = 11.sp), maxLines = 2)
                        FlowRow(
                            Modifier.padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            s.variants.forEachIndexed { i, variant ->
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape).background(variant.swatch)
                                        .border(2.dp, if (i == v) Color.White else Color.White.copy(alpha = 0.15f), CircleShape)
                                        .clickable { onVariant(s.id, i) },
                                )
                            }
                            // dynamic: color follows the album art
                            Box(
                                Modifier.size(22.dp).clip(CircleShape)
                                    .border(2.dp, if (v == VARIANT_DYNAMIC) Color.White else Color.White.copy(alpha = 0.15f), CircleShape)
                                    .clickable { onVariant(s.id, VARIANT_DYNAMIC) },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (artImg != null) Image(artImg, stringResource(R.string.menu_color_from_art), Modifier.size(22.dp).clip(CircleShape), contentScale = ContentScale.Crop)
                                else Box(Modifier.size(22.dp).background(Brush.linearGradient(listOf(Color(0xFFFF5A36), Color(0xFF6C3CE0)))))
                                Txt("A", TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black))
                            }
                            // custom color: rainbow ring; shows the saved color inside once one is picked
                            val custom = customs[s.id]?.let { Color(it) }
                            Box(
                                Modifier.size(22.dp).clip(CircleShape).background(Brush.sweepGradient(Rainbow))
                                    .border(2.dp, if (v == VARIANT_CUSTOM) Color.White else Color.Transparent, CircleShape)
                                    .clickable { editing = s.id },
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(Modifier.size(12.dp).clip(CircleShape).background(custom ?: Color(0xFF22242A)), contentAlignment = Alignment.Center) {
                                    if (custom == null) Txt("+", TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Black))
                                }
                            }
                        }
                        // body size choice (only the upright cassette player has one)
                        if (s.id == "sidea") {
                            val classic = "sa_full" !in flags
                            Row(
                                Modifier.padding(top = 8.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF15161A)).padding(3.dp),
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                listOf(stringResource(R.string.menu_size_classic) to true, stringResource(R.string.menu_size_full) to false).forEach { (label, isClassic) ->
                                    val on = classic == isClassic
                                    Box(
                                        Modifier.clip(RoundedCornerShape(8.dp))
                                            .background(if (on) Color(0xFFFF5A36) else Color.Transparent)
                                            .clickable { SkinPrefs.setFlag("sa_full", !isClassic) }
                                            .padding(horizontal = 7.dp, vertical = 5.dp),
                                    ) { Txt(label, TextStyle(color = if (on) Color.White else Color(0xFF8E93A0), fontSize = 10.sp, fontWeight = FontWeight.Bold)) }
                                }
                            }
                        }
                    }
                }
                }
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF22242A))
                        .border(1.dp, Color(0xFFFF5A36).copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .clickable { openPlayStoreReview(context) }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Txt(
                        stringResource(R.string.menu_request_title),
                        TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                    )
                    Txt(
                        stringResource(R.string.menu_request_body),
                        TextStyle(color = Color(0xFFB5BAC6), fontSize = 12.sp, lineHeight = 17.sp),
                        maxLines = Int.MAX_VALUE,
                    )
                    Box(
                        Modifier
                            .padding(top = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFFFF5A36))
                            .padding(horizontal = 12.dp, vertical = 7.dp),
                    ) {
                        Txt(
                            stringResource(R.string.menu_request_link),
                            TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                        )
                    }
                }
                }
            }
            Txt(stringResource(R.string.menu_swatch_legend), TextStyle(color = Color(0xFF6E7380), fontSize = 11.sp), Modifier.padding(top = 10.dp), maxLines = 2)
        }
    }
    editing?.let { id ->
        ColorPickerDialog(
            initial = customs[id]?.let { Color(it) } ?: SkinCatalog.byId(id).variants.first().swatch,
            onDismiss = { editing = null },
            onApply = { c -> editing = null; onCustom(id, c.toArgb()) },
        )
    }
}

private val Rainbow = listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)

/** Hue / saturation / brightness picker for a device's custom body color. */
@Composable
private fun ColorPickerDialog(initial: Color, onDismiss: () -> Unit, onApply: (Color) -> Unit) {
    val hsv0 = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial.toArgb(), it) } }
    var hue by remember { mutableFloatStateOf(hsv0[0]) }
    var sat by remember { mutableFloatStateOf(hsv0[1]) }
    var value by remember { mutableFloatStateOf(hsv0[2]) }
    val color = Color.hsv(hue, sat, value)
    BackHandler(onBack = onDismiss)
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.6f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1C1D22))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(color).border(2.dp, Color.White.copy(alpha = 0.3f), CircleShape))
                Column {
                    Txt(stringResource(R.string.color_title), TextStyle(color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Black))
                    Txt("#%06X".format(color.toArgb() and 0xFFFFFF), TextStyle(color = Color(0xFF8E93A0), fontSize = 13.sp))
                }
            }
            GradientBar(stringResource(R.string.color_hue), hue / 360f, Brush.horizontalGradient(Rainbow)) { hue = it * 360f }
            GradientBar(stringResource(R.string.color_saturation), sat, Brush.horizontalGradient(listOf(Color.hsv(hue, 0f, value), Color.hsv(hue, 1f, value)))) { sat = it }
            GradientBar(stringResource(R.string.color_brightness), value, Brush.horizontalGradient(listOf(Color.Black, Color.hsv(hue, sat, 1f)))) { value = it }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(0xFFE53935, 0xFFFB8C00, 0xFFFDD835, 0xFF43A047, 0xFF00ACC1, 0xFF3949AB, 0xFF8E24AA, 0xFF212121, 0xFFF5F5F5).forEach { argb ->
                    Box(
                        Modifier.size(26.dp).clip(CircleShape).background(Color(argb)).border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape).clickable {
                            val hsv = FloatArray(3)
                            android.graphics.Color.colorToHSV(argb.toInt(), hsv)
                            hue = hsv[0]; sat = hsv[1]; value = hsv[2]
                        },
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(Modifier.weight(1f)) { SecondaryButton(stringResource(R.string.cancel), onDismiss) }
                Box(Modifier.weight(1f)) { PrimaryButton(stringResource(R.string.color_apply)) { onApply(color) } }
            }
        }
    }
}

@Composable
private fun GradientBar(label: String, fraction: Float, brush: Brush, onChange: (Float) -> Unit) {
    val change by rememberUpdatedState(onChange)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Txt(label, TextStyle(color = Color(0xFFCFD2DA), fontSize = 13.sp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(28.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(brush)
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown()
                        change((down.position.x / size.width).coerceIn(0f, 1f))
                        while (true) {
                            val ev = awaitPointerEvent()
                            val ch = ev.changes.firstOrNull { it.id == down.id } ?: break
                            if (!ch.pressed) break
                            change((ch.position.x / size.width).coerceIn(0f, 1f))
                            ch.consume()
                        }
                    }
                }
                .drawBehind {
                    val x = fraction * size.width
                    drawCircle(Color.White, size.height * 0.42f, Offset(x.coerceIn(size.height / 2, size.width - size.height / 2), size.height / 2), style = Stroke(3.dp.toPx()))
                },
        )
    }
}

/** Shares RetroDeck's Play Store link through the phone's share sheet (WhatsApp, Messages, etc.). */
private fun shareApp(context: android.content.Context) {
    val link = "https://play.google.com/store/apps/details?id=${context.packageName}"
    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(android.content.Intent.EXTRA_SUBJECT, "RetroDeck")
        putExtra(android.content.Intent.EXTRA_TEXT, context.getString(R.string.share_text, link))
    }
    context.startActivity(android.content.Intent.createChooser(send, context.getString(R.string.share_chooser)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}

/** Opens RetroDeck's Google Play Store listing so users can leave a review / skin request. */
private fun openPlayStoreReview(context: android.content.Context) {
    val pkg = context.packageName
    val market = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse("market://details?id=$pkg"),
    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    val web = android.content.Intent(
        android.content.Intent.ACTION_VIEW,
        android.net.Uri.parse("https://play.google.com/store/apps/details?id=$pkg"),
    ).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(market) }
        .onFailure { runCatching { context.startActivity(web) } }
}


/** Grid whose cards share equal height per row without overflowing narrow phone widths. */
@Composable
private fun EqualHeightGrid(minCell: androidx.compose.ui.unit.Dp, spacing: androidx.compose.ui.unit.Dp, content: @Composable () -> Unit) {
    androidx.compose.ui.layout.Layout(content) { measurables, c ->
        val gap = spacing.roundToPx()
        val minTwoColsWidth = 240.dp.roundToPx()
        val cols = if (c.maxWidth >= minTwoColsWidth) {
            maxOf(2, (c.maxWidth + gap) / (minCell.roundToPx() + gap))
        } else {
            1
        }
        val cw = (c.maxWidth - gap * (cols - 1)) / cols
        val rowChunks = measurables.chunked(cols)
        val rowPlaceables = rowChunks.map { row ->
            val estH = row.maxOfOrNull { it.maxIntrinsicHeight(cw) } ?: 0
            row.map { it.measure(androidx.compose.ui.unit.Constraints(minWidth = cw, maxWidth = cw, minHeight = estH)) }
        }
        val rowHeights = rowPlaceables.map { row -> row.maxOfOrNull { it.height } ?: 0 }
        val totalH = rowHeights.sum() + (rowPlaceables.size - 1).coerceAtLeast(0) * gap
        layout(c.maxWidth, totalH) {
            var y = 0
            rowPlaceables.forEachIndexed { rIdx, row ->
                row.forEachIndexed { cIdx, p -> p.place(cIdx * (cw + gap), y) }
                y += rowHeights[rIdx] + gap
            }
        }
    }
}

/** The device's description in the menu, in the user's language (device names stay as they are). */
@Composable
private fun skinDescription(s: com.retrodeck.app.ui.skins.Skin): String = when (s.id) {
    "console" -> stringResource(R.string.skin_desc_console)
    "pocketboy" -> stringResource(R.string.skin_desc_pocketboy)
    "clickpod" -> stringResource(R.string.skin_desc_clickpod)
    "walktape" -> stringResource(R.string.skin_desc_walktape)
    "sidea" -> stringResource(R.string.skin_desc_sidea)
    "pocketpet" -> stringResource(R.string.skin_desc_pocketpet)
    "spindisc" -> stringResource(R.string.skin_desc_spindisc)
    "streetbox" -> stringResource(R.string.skin_desc_streetbox)
    "analogwood" -> stringResource(R.string.skin_desc_analogwood)
    "dailyspin" -> stringResource(R.string.skin_desc_dailyspin)
    else -> "${s.inspiredBy} · ${s.era}"
}
