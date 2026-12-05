package app.alarm.dusk.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.alarm.dusk.data.Holidays
import app.alarm.dusk.data.Sound
import app.alarm.dusk.data.ThemeMode
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun SettingsPopup(vm: AlarmViewModel) {
    val t = T
    Box(Modifier.fillMaxSize()) {
        // Tapping outside closes it.
        Box(
            Modifier.fillMaxSize().clickable(
                interactionSource = remember { MutableInteractionSource() }, indication = null,
            ) { vm.toggleSettings() },
        )
        Box(Modifier.statusBarsPadding().navigationBarsPadding().padding(top = 70.dp, start = 10.dp, end = 10.dp, bottom = 12.dp).fillMaxWidth()) {
            val shape = RoundedCornerShape(18.dp)
            Column(
                Modifier.fillMaxWidth().heightIn(max = 740.dp)
                    .shadow(16.dp, shape, ambientColor = t.shadow, spotColor = t.shadow)
                    .clip(shape).background(t.panel).border(1.dp, t.panelEdge, shape)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { }
                    .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
            ) {
                // Each view scrolls its own content; Done stays pinned at the bottom of the panel.
                // The holiday list keeps the main menu's height, so the panel doesn't jump when switching.
                var mainH by remember { mutableIntStateOf(0) }
                val density = androidx.compose.ui.platform.LocalDensity.current
                val sameHeight = if (vm.settingsView == SettingsView.HOLIDAYS && mainH > 0) {
                    Modifier.height(with(density) { mainH.toDp() })
                } else Modifier
                Box(Modifier.weight(1f, fill = false).then(sameHeight)) {
                    AnimatedContent(
                        vm.settingsView,
                        transitionSpec = {
                            val dir = if (targetState == SettingsView.HOLIDAYS) 1 else -1
                            (slideInHorizontally { dir * it / 14 } + fadeIn()) togetherWith fadeOut()
                        },
                        label = "settingsView",
                    ) { view ->
                        if (view == SettingsView.MAIN) {
                            val scroll = rememberScrollState()
                            Box(Modifier.scrollBar(scroll, flashOnOpen = false).verticalScroll(scroll)) {
                                Box(Modifier.onSizeChanged { mainH = it.height }) { MainSettings(vm) }
                            }
                        } else HolidaySettings(vm)
                    }
                }
                PillButton("Done", Icons.Check, { vm.toggleSettings() }, Modifier.padding(top = 16.dp).fillMaxWidth().height(44.dp), fill = t.fill, fg = t.onFill, fontSize = 15.sp)
            }
            Canvas(Modifier.align(Alignment.TopEnd).offset(x = (-12).dp, y = (-8).dp).size(16.dp).rotate(45f)) {
                drawRect(t.panel)
                val w = 1.dp.toPx()
                drawLine(t.panelEdge, Offset(0f, w / 2), Offset(size.width, w / 2), w)
                drawLine(t.panelEdge, Offset(w / 2, 0f), Offset(w / 2, size.height), w)
            }
        }
    }
}

@Composable
private fun MainSettings(vm: AlarmViewModel) {
    val t = T
    val s = vm.settings
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("SETTINGS", fontFamily = Outfit, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = t.muted)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("All alarms", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = t.ink)
                DuskSwitch(s.allOn, "All alarms") { vm.updateSettings { it.copy(allOn = !it.allOn) } }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(t.line))
        Dropdown(
            "Theme", s.theme, listOf(ThemeMode.SYSTEM to "System default", ThemeMode.DUSK to "Dusk", ThemeMode.LIGHT to "Light"),
        ) { v -> vm.updateSettings { it.copy(theme = v) } }
        Dropdown("Time format", s.clock24, listOf(true to "24-hour", false to "12-hour")) { v -> vm.updateSettings { it.copy(clock24 = v) } }
        Dropdown("Sound", s.sound, Sound.entries.map { it to it.label }, detail = { it.composer }) { v -> vm.pickSound(v) }
        Dropdown("Snooze", s.snooze, listOf(5, 10, 15, 20).map { it to "$it minutes" }) { v -> vm.updateSettings { it.copy(snooze = v) } }
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Vibration", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink)
            DuskSwitch(s.vibrate, "Vibration") { vm.updateSettings { it.copy(vibrate = !it.vibrate) } }
        }
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                .border(1.dp, t.line, RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { vm.settingsView = SettingsView.HOLIDAYS }
                .padding(start = 14.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text("Public holidays", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink)
                val code = Holidays.resolve(s.country)
                val list = Holidays.upcoming(code, vm.now.toLocalDate())
                Text(
                    "${Holidays.name(code)} · ${list.count { it.key !in s.holRing }} of ${list.size} skipped",
                    fontFamily = Outfit, fontSize = 12.sp, color = t.muted,
                )
            }
            Icon(Icons.ChevronRight, t.muted)
        }
        Row(
            Modifier.heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp)).clickable(role = Role.Button) { vm.openIntro() }.padding(horizontal = 2.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(Icons.Help, t.accentText)
            Text("How it works", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = t.accentText)
        }
    }
}

@Composable
private fun <V> Dropdown(label: String, value: V, options: List<Pair<V, String>>, detail: (V) -> String? = { null }, onPick: (V) -> Unit) {
    val t = T
    var open by remember { mutableStateOf(false) }
    val rot by animateFloatAsState(if (open) 180f else 0f, label = "chev")
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink)
        Box {
            Row(
                Modifier.size(170.dp, 44.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                    .border(1.5.dp, if (open) t.accent else t.line, RoundedCornerShape(12.dp))
                    .clickable(role = Role.DropdownList) { open = !open }
                    .padding(start = 14.dp, end = 10.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(options.find { it.first == value }?.second ?: "", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink, maxLines = 1)
                Icon(Icons.ChevronDown, t.muted, Modifier.size(16.dp).rotate(rot))
            }
            DropdownMenu(
                open, { open = false },
                Modifier.width(170.dp), offset = DpOffset(0.dp, 6.dp),
                shape = RoundedCornerShape(14.dp), containerColor = t.menu,
                border = androidx.compose.foundation.BorderStroke(1.dp, t.panelEdge),
            ) {
                options.forEach { (v, name) ->
                    val selected = v == value
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(name, fontFamily = Outfit, fontSize = 14.sp, fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = t.ink)
                                detail(v)?.let { Text(it, fontFamily = Outfit, fontSize = 12.sp, color = t.muted) }
                            }
                        },
                        trailingIcon = if (selected) ({ Icon(Icons.Check, t.accentText, Modifier.size(16.dp)) }) else null,
                        onClick = { onPick(v); open = false },
                        modifier = Modifier.padding(horizontal = 4.dp).clip(RoundedCornerShape(10.dp)).then(if (selected) Modifier.background(t.optSel) else Modifier),
                        colors = MenuDefaults.itemColors(textColor = t.ink),
                    )
                }
            }
        }
    }
}

/** Country field that opens a searchable list: there are a couple of hundred to choose from. */
@Composable
private fun CountryPicker(code: String, onPick: (String) -> Unit) {
    val t = T
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("Country", fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink)
        Row(
            Modifier.size(170.dp, 44.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                .border(1.5.dp, if (open) t.accent else t.line, RoundedCornerShape(12.dp))
                .clickable(role = Role.DropdownList) { open = true }
                .padding(start = 14.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(Holidays.name(code), Modifier.weight(1f), fontFamily = Outfit, fontSize = 14.sp, fontWeight = FontWeight.Medium, color = t.ink, maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
            Icon(Icons.ChevronDown, t.muted, Modifier.size(16.dp))
        }
    }
    if (!open) return
    androidx.compose.ui.window.Dialog(onDismissRequest = { open = false }) {
        var query by remember { mutableStateOf("") }
        val all = Holidays.countries
        val shown = remember(query) {
            val q = query.trim()
            if (q.isEmpty()) all else all.filter { it.name.contains(q, ignoreCase = true) || it.code.equals(q, ignoreCase = true) }
        }
        val listState = androidx.compose.foundation.lazy.rememberLazyListState(
            initialFirstVisibleItemIndex = all.indexOfFirst { it.code == code }.coerceAtLeast(0),
        )
        LaunchedEffect(query) { if (query.isNotEmpty()) listState.scrollToItem(0) }
        Column(
            Modifier.fillMaxWidth().fillMaxHeight(0.8f).clip(RoundedCornerShape(20.dp)).background(t.menu)
                .border(1.dp, t.panelEdge, RoundedCornerShape(20.dp)).padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(12.dp)).background(t.surface2)
                    .border(1.5.dp, t.accent, RoundedCornerShape(12.dp)).padding(horizontal = 14.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) Text("Search countries", fontFamily = Outfit, fontSize = 14.sp, color = t.muted)
                androidx.compose.foundation.text.BasicTextField(
                    query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                    textStyle = androidx.compose.ui.text.TextStyle(fontFamily = Outfit, fontSize = 14.sp, color = t.ink),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(t.accent),
                )
            }
            androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxWidth().weight(1f), state = listState) {
                items(shown.size, key = { shown[it].code }) { i ->
                    val c = shown[i]
                    val selected = c.code == code
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).clip(RoundedCornerShape(10.dp))
                            .then(if (selected) Modifier.background(t.optSel) else Modifier)
                            .clickable { onPick(c.code); open = false }.padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(c.name, Modifier.weight(1f), fontFamily = Outfit, fontSize = 14.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal, color = t.ink)
                        if (selected) Icon(Icons.Check, t.accentText, Modifier.size(16.dp))
                    }
                }
                if (shown.isEmpty()) item { Text("No matching country", Modifier.padding(12.dp), fontFamily = Outfit, fontSize = 14.sp, color = t.muted) }
            }
        }
    }
}

@Composable
private fun HolidaySettings(vm: AlarmViewModel) {
    val t = T
    val s = vm.settings
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM", Locale.ENGLISH)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                Modifier.heightIn(min = 44.dp).offset(x = (-4).dp).clip(RoundedCornerShape(10.dp))
                    .clickable(role = Role.Button) { vm.settingsView = SettingsView.MAIN }.padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Icon(Icons.ChevronLeft, t.accentText, Modifier.size(20.dp))
                Text("Settings", fontFamily = Outfit, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = t.accentText)
            }
            Text("PUBLIC HOLIDAYS", fontFamily = Outfit, fontSize = 13.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp, color = t.muted)
        }
        // The header above stays put; everything below scrolls.
        val scroll = rememberScrollState()
        Column(
            Modifier.weight(1f, fill = false).scrollBar(scroll, flashOnOpen = true).verticalScroll(scroll),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val code = Holidays.resolve(s.country)
            // Changing country starts its holidays fresh: all marked Skip.
            CountryPicker(code) { v -> vm.updateSettings { it.copy(country = v, holRing = emptySet()) } }
            Text(
                "Alarms with ‘Skip holidays’ skips on the days enabled below.\n" +
                    "Tap the ‘Skip’ button to enable or disable any holiday.",
                fontFamily = Outfit, fontSize = 12.sp, lineHeight = 17.sp, color = t.muted,
            )
            Column {
                Holidays.upcoming(code, vm.now.toLocalDate()).forEach { h ->
                    val on = h.key !in s.holRing
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 44.dp).drawBottomLine(t.line),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(h.date.format(fmt), Modifier.width(78.dp), fontFamily = Outfit, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = t.ink)
                        Text(h.name, Modifier.weight(1f), fontFamily = Outfit, fontSize = 13.sp, color = t.ink)
                        val ink = if (on) t.onFill else t.muted
                        Row(
                            Modifier.height(30.dp).clip(CircleShape)
                                .then(if (on) Modifier.background(t.fill) else Modifier.background(t.surface2).border(1.5.dp, t.line, CircleShape))
                                .clickable(role = Role.Checkbox) {
                                    vm.updateSettings { st -> st.copy(holRing = if (h.key in st.holRing) st.holRing - h.key else st.holRing + h.key) }
                                }
                                .padding(start = 8.dp, end = 12.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            // A tick when this holiday is skipped; the space stays so the pill keeps its width.
                            Box(Modifier.size(16.dp), contentAlignment = Alignment.Center) { if (on) Icon(Icons.Check, ink, Modifier.size(14.dp)) }
                            Text("Skip", fontFamily = Outfit, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = ink)
                        }
                    }
                }
            }
        }
    }
}

/**
 * A thin scroll bar in the panel's right margin. It flashes once when the holiday list opens
 * (so you can see it scrolls), shows while scrolling, and fades out shortly after.
 */
@Composable
private fun Modifier.scrollBar(scroll: androidx.compose.foundation.ScrollState, flashOnOpen: Boolean): Modifier {
    val t = T
    val alpha = remember { androidx.compose.animation.core.Animatable(0f) }
    var flash by remember { mutableIntStateOf(0) }
    val handled = remember { intArrayOf(0) }
    LaunchedEffect(Unit) {
        if (flashOnOpen) { kotlinx.coroutines.delay(350); flash++ } // after the slide-in
    }
    LaunchedEffect(scroll.isScrollInProgress, flash) {
        val fade = androidx.compose.animation.core.tween<Float>(400)
        if (!scroll.isScrollInProgress && flash == handled[0]) {
            kotlinx.coroutines.delay(600); alpha.animateTo(0f, fade); return@LaunchedEffect
        }
        handled[0] = flash
        if (scroll.maxValue > 0) alpha.animateTo(1f, androidx.compose.animation.core.tween(150))
        if (!scroll.isScrollInProgress) { kotlinx.coroutines.delay(1000); alpha.animateTo(0f, fade) }
    }
    return this.drawWithContent {
        drawContent()
        val a = alpha.value
        val max = scroll.maxValue
        if (a <= 0f || max <= 0 || max == Int.MAX_VALUE) return@drawWithContent
        val viewH = size.height
        val thumbH = (viewH * viewH / (viewH + max)).coerceAtLeast(28.dp.toPx())
        val top = (viewH - thumbH) * scroll.value / max
        val w = 3.dp.toPx()
        drawRoundRect(
            t.muted.copy(alpha = 0.7f * a),
            topLeft = Offset(size.width + 6.5.dp.toPx(), top),
            size = androidx.compose.ui.geometry.Size(w, thumbH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w / 2),
        )
    }
}

private fun Modifier.drawBottomLine(c: androidx.compose.ui.graphics.Color) = this.then(
    Modifier.drawBehind {
        drawLine(c, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 1.dp.toPx())
    },
)
