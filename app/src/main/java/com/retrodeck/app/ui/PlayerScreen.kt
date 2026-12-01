package com.retrodeck.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.retrodeck.app.media.NowPlaying
import com.retrodeck.app.media.PlayerRepository
import com.retrodeck.app.ui.skins.PlayerActions
import com.retrodeck.app.ui.skins.Posture
import com.retrodeck.app.ui.skins.Skin
import com.retrodeck.app.ui.skins.SkinCatalog
import com.retrodeck.app.ui.skins.SkinEnv
import com.retrodeck.app.ui.skins.Txt

@Composable
fun PlayerScreen(
    np: NowPlaying,
    skinId: String,
    fold: Posture?,
    accessGranted: Boolean,
    demo: Boolean,
    onSelectSkin: (String) -> Unit,
    onGrantAccess: () -> Unit,
    onToggleDemo: () -> Unit,
    onAddWidget: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var pickerOpen by rememberSaveable { mutableStateOf(false) }
    val skin = SkinCatalog.byId(skinId)
    val actions = remember(context) {
        object : PlayerActions {
            override fun playPause() = PlayerRepository.playPause(context)
            override fun next() = PlayerRepository.next(context)
            override fun previous() = PlayerRepository.previous(context)
            override fun stop() = PlayerRepository.pause(context)
            override fun seekBy(deltaMs: Long) = PlayerRepository.seekBy(deltaMs)
            override fun seekTo(positionMs: Long) = PlayerRepository.seekTo(positionMs)
            override fun volumeUp() = PlayerRepository.volumeUp(context)
            override fun volumeDown() = PlayerRepository.volumeDown(context)
            override fun volumeFraction() = PlayerRepository.volumeFraction(context)
            override fun openMenu() { pickerOpen = true }
        }
    }

    Crossfade(skin, label = "skin") { s ->
        BoxWithConstraints(Modifier.fillMaxSize().background(s.backdrop)) {
            val posture = fold ?: if (maxWidth > maxHeight * 1.05f) Posture.Wide else Posture.Portrait
            SkinHost(s, SkinEnv(np, actions, posture))
        }
    }

    // Top chrome: skin name + access state. Kept small so the device is the star.
    Box(Modifier.fillMaxSize().statusBarsPadding()) {
        Row(
            Modifier.align(Alignment.TopCenter).padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Chip("◐  ${skin.name}") { pickerOpen = true }
            if (!accessGranted && !demo) Chip("Connect music", highlight = true, onClick = onGrantAccess)
            if (demo) Chip("Demo ✕", onClick = onToggleDemo)
        }
    }

    if (!accessGranted && !np.hasTrack && !demo && !pickerOpen) {
        Onboarding(onGrantAccess, onToggleDemo)
    } else if (accessGranted && !np.hasTrack && !demo && !pickerOpen) {
        Box(Modifier.fillMaxSize().navigationBarsPadding(), contentAlignment = Alignment.BottomCenter) {
            Chip("Nothing playing — open Spotify, or try the demo", Modifier.padding(bottom = 10.dp), onClick = onToggleDemo)
        }
    }

    AnimatedVisibility(pickerOpen, enter = fadeIn() + slideInVertically { it / 3 }, exit = fadeOut() + slideOutVertically { it / 3 }) {
        BackHandler { pickerOpen = false }
        SkinPicker(skinId, onPick = { onSelectSkin(it); pickerOpen = false }, onDismiss = { pickerOpen = false }, onAddWidget = onAddWidget)
    }
}

/** Lays the skin out for the current posture, splitting it along the hinge on half-folded phones. */
@Composable
private fun SkinHost(skin: Skin, env: SkinEnv) {
    val density = LocalDensity.current
    when (val p = env.posture) {
        is Posture.Tabletop -> Column(Modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 14.dp)) {
            val topDp = with(density) { p.hingeTopPx.toDp() }
            val hingeDp = with(density) { (p.hingeBottomPx - p.hingeTopPx).toDp() }
            // Top half: the screen. Bottom half (flat on the desk): the controls.
            skin.shell(Modifier.fillMaxWidth().height(topDp - 40.dp).padding(top = 30.dp, bottom = 10.dp)) {
                skin.screen(env, Modifier.fillMaxSize())
            }
            Spacer(Modifier.height(hingeDp + 20.dp))
            skin.shell(Modifier.fillMaxWidth().weight(1f).padding(bottom = 10.dp)) {
                skin.controls(env, Modifier.fillMaxSize())
            }
        }
        is Posture.Book -> Row(Modifier.fillMaxSize().safeDrawingPadding().padding(vertical = 14.dp)) {
            val leftDp = with(density) { p.hingeLeftPx.toDp() }
            val hingeDp = with(density) { (p.hingeRightPx - p.hingeLeftPx).toDp() }
            skin.shell(Modifier.width(leftDp - 24.dp).fillMaxSize().padding(start = 12.dp, top = 30.dp)) { skin.screen(env, Modifier.fillMaxSize()) }
            Spacer(Modifier.width(hingeDp + 24.dp))
            skin.shell(Modifier.weight(1f).fillMaxSize().padding(end = 12.dp, top = 30.dp)) { skin.controls(env, Modifier.fillMaxSize()) }
        }
        else -> BoxWithConstraints(
            Modifier.fillMaxSize().safeDrawingPadding().padding(start = 16.dp, end = 16.dp, top = 44.dp, bottom = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val wide = p is Posture.Wide
            val aspect = if (wide) skin.wideAspect else skin.portraitAspect
            val fitsHeight = maxWidth / maxHeight > aspect
            val device = Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = fitsHeight).widthIn(max = 1100.dp)
            val body = skin.body
            if (body != null) {
                body(env, wide, device)
            } else {
                skin.shell(device) {
                    if (wide) {
                        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            skin.screen(env, Modifier.weight(skin.screenWeight).fillMaxSize())
                            skin.controls(env, Modifier.weight(1f - skin.screenWeight).fillMaxSize())
                        }
                    } else {
                        Column(Modifier.fillMaxSize()) {
                            skin.screen(env, Modifier.weight(skin.screenWeight).fillMaxWidth())
                            skin.controls(env, Modifier.weight(1f - skin.screenWeight).fillMaxWidth())
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Chip(text: String, modifier: Modifier = Modifier, highlight: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(if (highlight) Color(0xFFFF5A36) else Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp),
    ) {
        Txt(text, TextStyle(color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun Onboarding(onGrant: () -> Unit, onDemo: () -> Unit) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(remember { MutableInteractionSource() }, null) {}
            .safeDrawingPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF1C1D22))
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Txt("RetroDeck", TextStyle(color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Black))
            Spacer(Modifier.height(10.dp))
            Txt(
                "Play music in Spotify (or any player) and RetroDeck shows it on a retro device you can actually press, spin and scrub.",
                TextStyle(color = Color(0xFFCFD2DA), fontSize = 15.sp, textAlign = TextAlign.Center, lineHeight = 21.sp),
                maxLines = 6,
            )
            Spacer(Modifier.height(10.dp))
            Txt(
                "To see what's playing, Android needs you to allow notification access. RetroDeck only reads the now-playing card — never your messages.",
                TextStyle(color = Color(0xFF8E93A0), fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 18.sp),
                maxLines = 6,
            )
            Spacer(Modifier.height(20.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFFF5A36))
                    .clickable(onClick = onGrant)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Txt("Allow access", TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)) }
            Spacer(Modifier.height(10.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .border(1.dp, Color(0xFF3A3C44), RoundedCornerShape(14.dp))
                    .clickable(onClick = onDemo)
                    .padding(vertical = 14.dp),
                contentAlignment = Alignment.Center,
            ) { Txt("Try the demo first", TextStyle(color = Color.White, fontSize = 15.sp)) }
        }
    }
}

@Composable
private fun SkinPicker(current: String, onPick: (String) -> Unit, onDismiss: () -> Unit, onAddWidget: (() -> Unit)?) {
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable(remember { MutableInteractionSource() }, null, onClick = onDismiss)
            .safeDrawingPadding()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier
                .widthIn(max = 720.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color(0xFF16171B))
                .clickable(remember { MutableInteractionSource() }, null) {}
                .padding(16.dp),
        ) {
            Txt("Choose your device", TextStyle(color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Black))
            Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Txt("Your home screen widget follows this too.", TextStyle(color = Color(0xFF8E93A0), fontSize = 13.sp), Modifier.weight(1f))
                if (onAddWidget != null) Chip("+ Add widget", onClick = onAddWidget)
            }
            LazyVerticalGrid(GridCells.Adaptive(150.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(SkinCatalog.all, key = { it.id }) { s ->
                    val selected = s.id == current
                    Column(
                        Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF22242A))
                            .border(2.dp, if (selected) Color(0xFFFF5A36) else Color.Transparent, RoundedCornerShape(16.dp))
                            .clickable { onPick(s.id) }
                            .padding(12.dp),
                    ) {
                        Box(Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(10.dp)).background(s.backdrop), contentAlignment = Alignment.Center) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                s.swatch.forEach { c -> Box(Modifier.size(20.dp).clip(CircleShape).background(c).border(1.dp, Color.White.copy(alpha = 0.4f), CircleShape)) }
                            }
                        }
                        Txt(s.name, TextStyle(color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold), Modifier.padding(top = 8.dp))
                        Txt("${s.inspiredBy} · ${s.era}", TextStyle(color = Color(0xFF8E93A0), fontSize = 11.sp), maxLines = 2)
                    }
                }
            }
        }
    }
}
