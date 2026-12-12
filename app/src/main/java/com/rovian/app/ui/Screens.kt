package com.rovian.app.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rovian.app.R
import com.rovian.app.data.Release
import com.rovian.app.data.RovianApp
import com.rovian.app.design.BlackPill
import com.rovian.app.design.Chip
import com.rovian.app.design.CircleButton
import com.rovian.app.design.FlowerShape
import com.rovian.app.design.Grow
import com.rovian.app.design.Rovian
import com.rovian.app.design.Tag
import com.rovian.app.design.TwoTone
import com.rovian.app.design.press
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.absoluteValue

/** Where an app stands on this phone. */
enum class State { INSTALLED, UPDATE, AVAILABLE, PC_ONLY, SOON, WEB }

fun stateOf(app: RovianApp, installed: String?): State = when {
    app.status["all"] == "web" -> State.WEB
    installed != null && app.android != null && installed != "installed" && !app.android.version.trimStart('v').startsWith(installed.trimStart('v')) && installed != app.android.version -> State.UPDATE
    installed != null -> State.INSTALLED
    app.android != null -> State.AVAILABLE
    app.windows != null || app.status.containsKey("windows") -> State.PC_ONLY
    else -> State.SOON
}

fun mb(bytes: Long) = if (bytes >= 1_000_000) "%.1f MB".format(bytes / 1_000_000f) else "${bytes / 1000} KB"

/** How an app's logo sits on its artwork: the logo, the ground it sits on, and how much of the width it takes. */
private data class Brand(val logo: Int?, val ground: Brush, val scale: Float, val fill: Boolean = false)

private fun brandOf(id: String, from: Color, to: Color): Brand = when (id) {
    "nebula" -> Brand(R.drawable.logo_nebula, Brush.linearGradient(listOf(Color(0xFF6200FE), Color(0xFF6200FE))), 1f, fill = true)
    "rovianapp" -> Brand(R.drawable.logo_rovian, Brush.verticalGradient(listOf(Color(0xFFFFFCFA), Color(0xFFF0DCCF))), 0.58f)
    "defender" -> Brand(R.drawable.logo_defender, Brush.verticalGradient(listOf(Color(0xFF0E2340), Color(0xFF0B3A57))), 0.5f)
    "mood" -> Brand(R.drawable.logo_mood, Brush.verticalGradient(listOf(Color(0xFFEEEDE9), Color(0xFFE4E1DA))), 0.72f)
    "wave" -> Brand(R.drawable.logo_wave, Brush.verticalGradient(listOf(Color.White, Color(0xFFEDEDED))), 0.62f)
    "nude" -> Brand(R.drawable.logo_nude, Brush.verticalGradient(listOf(Color(0xFFF6F4F1), Color(0xFFEDE7DF))), 0.36f)
    "capture" -> Brand(R.drawable.capture_wordmark, Brush.verticalGradient(listOf(Color(0xFFFFFCFA), Color(0xFFF3C9B1))), 0.7f)
    // PassGate is being reworked (no logo yet); Forma, R3cket and the portal have none yet: their colours and initial.
    else -> Brand(null, Brush.linearGradient(listOf(from, to)), 1f)
}

/** The app's own artwork: its logo on its own colours (or its initial, for the apps whose logos haven't arrived). */
@Composable
fun Artwork(app: RovianApp, modifier: Modifier, big: Boolean = false) {
    val i = app.info
    val b = brandOf(app.id, i.from, i.to)
    Box(modifier.background(b.ground), contentAlignment = if (big && !b.fill) Alignment.TopCenter else Alignment.Center) {
        when {
            b.logo != null && b.fill -> Image(painterResource(b.logo), app.name, contentScale = androidx.compose.ui.layout.ContentScale.Crop, modifier = Modifier.fillMaxSize())
            b.logo != null -> Image(painterResource(b.logo), app.name, contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                modifier = Modifier.fillMaxWidth(if (big) b.scale * 0.85f else b.scale).then(if (big) Modifier.padding(top = 90.dp) else Modifier))
            else -> Text(app.name.take(1), style = Rovian.hero.copy(color = Color.White.copy(alpha = 0.92f), fontSize = if (big) 120.sp else 40.sp, lineHeight = if (big) 120.sp else 40.sp, fontWeight = FontWeight.Light))
        }
    }
}

// ------------------------------------------------------------------------------------------------ Home

enum class Shelf(val label: String) { ALL("All"), INSTALLED("Installed"), UPDATES("Updates"), SOON("Coming soon") }

/** "Hey, Catherine", for Rovian: your name, your shelves, the apps as big cards. */
@Composable
fun HomeScreen(
    name: String, apps: List<RovianApp>, states: Map<String, State>, pinned: Set<String>, shelf: Shelf,
    onShelf: (Shelf) -> Unit, onPin: (RovianApp) -> Unit, onAction: (RovianApp) -> Unit, onSearch: () -> Unit, onUpdates: () -> Unit,
    progress: Map<String, Float>, pager: PagerState? = null,
) {
    val shown = apps.filter { a ->
        val s = states[a.id] ?: State.SOON
        when (shelf) {
            Shelf.ALL -> s != State.WEB
            Shelf.INSTALLED -> s == State.INSTALLED || s == State.UPDATE
            Shelf.UPDATES -> s == State.UPDATE
            Shelf.SOON -> s == State.SOON || s == State.PC_ONLY
        }
    }.sortedByDescending { it.id in pinned }
    val updates = states.values.count { it == State.UPDATE }
    Column(Modifier.fillMaxSize().background(Rovian.warmBrush).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(CircleShape).background(Rovian.Blush), contentAlignment = Alignment.Center) {
                Text(name.take(1).uppercase().ifBlank { "R" }, style = Rovian.heading.copy(color = Rovian.OrangeDeep))
            }
            Grow()
            CircleButton(Icons.Rounded.Search, "Search", onColour = true, onClick = onSearch)
            Spacer(Modifier.width(10.dp))
            CircleButton(Icons.Rounded.Notifications, "Updates", onColour = true, badge = updates, onClick = onUpdates)
        }
        TwoTone("Hey,", name.ifBlank { "there" }, mutedColor = Color.White.copy(alpha = 0.6f), strongColor = Color.White, modifier = Modifier.padding(start = 22.dp, top = 14.dp))
        LazyRow(Modifier.padding(top = 18.dp), contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Shelf.entries.toList()) { s -> Chip(s.label, selected = s == shelf, onColour = true) { onShelf(s) } }
        }
        Spacer(Modifier.height(20.dp))
        if (shown.isEmpty()) {
            Text(when (shelf) { Shelf.UPDATES -> "Everything's up to date."; Shelf.INSTALLED -> "No Rovian apps on this phone yet."; else -> "Nothing here." },
                style = Rovian.body.copy(color = Color.White), modifier = Modifier.padding(24.dp))
            return@Column
        }
        val ps = pager ?: rememberPagerState { shown.size }
        HorizontalPager(ps, Modifier.weight(1f).fillMaxWidth(), contentPadding = PaddingValues(horizontal = 20.dp), pageSpacing = 12.dp, key = { shown.getOrNull(it)?.id ?: it }) { page ->
            val app = shown.getOrNull(page) ?: return@HorizontalPager
            val off = (ps.currentPage - page + ps.currentPageOffsetFraction).absoluteValue.coerceAtMost(1f)
            AppCard(app, states[app.id] ?: State.SOON, app.id in pinned, progress[app.id], onPin = { onPin(app) }, onAction = { onAction(app) },
                modifier = Modifier.graphicsLayer { val k = 1f - 0.06f * off; scaleX = k; scaleY = k; alpha = 1f - 0.3f * off })
        }
    }
}

@Composable
private fun AppCard(app: RovianApp, state: State, pinned: Boolean, progress: Float?, onPin: () -> Unit, onAction: () -> Unit, modifier: Modifier) {
    Box(modifier.fillMaxSize().padding(bottom = 16.dp)) {
        // The card behind it, as in the design: a lighter sheet peeking over the top.
        Box(Modifier.align(Alignment.TopCenter).fillMaxWidth(0.88f).height(60.dp).offset(y = (-14).dp).clip(Rovian.CardShape).background(Color(0x40FFFFFF)))
        Box(Modifier.fillMaxSize().clip(Rovian.CardShape)) {
            Artwork(app, Modifier.fillMaxSize(), big = true)
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.45f to Color.Transparent, 1f to Color(0xB3000000))))
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(app.name, style = Rovian.title.copy(color = Color.White, fontSize = 30.sp))
                Text(app.info.kind, style = Rovian.small.copy(color = Color.White.copy(alpha = 0.65f)))
                Text(app.info.tagline, style = Rovian.small.copy(color = Color.White.copy(alpha = 0.85f)), textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, bottom = 14.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val label = when {
                        progress != null -> "Downloading ${(progress * 100).toInt()}%"
                        state == State.INSTALLED -> "Open"
                        state == State.UPDATE -> "Update"
                        state == State.AVAILABLE -> "Install"
                        state == State.PC_ONLY -> "On your PC"
                        state == State.WEB -> "Open on the web"
                        else -> "Coming soon"
                    }
                    BlackPill(label, onClick = onAction)
                    Grow()
                    Column(Modifier.size(54.dp).clip(CircleShape).background(Color.White), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                        val size = app.android?.let { mb(it.size) }
                        Text(size?.substringBefore(" ") ?: if (state == State.PC_ONLY) "PC" else "—", style = Rovian.label.copy(color = Rovian.Ink, fontSize = 13.sp, lineHeight = 14.sp))
                        if (size != null) Text(size.substringAfter(" "), style = Rovian.tiny.copy(color = Rovian.Muted, fontSize = 9.sp, lineHeight = 10.sp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(Modifier.size(54.dp).press(onPin).clip(CircleShape).background(Rovian.Ink), contentAlignment = Alignment.Center) {
                        Icon(if (pinned) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder, if (pinned) "Unpin" else "Pin", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            }
        }
    }
}

// ------------------------------------------------------------------------------------------------ Apps

/** Every app in a flower frame (the design's people), with its size on top and where it stands underneath. Pick several to install. */
@Composable
fun AppsScreen(
    apps: List<RovianApp>, states: Map<String, State>, selected: Set<String>,
    onToggle: (RovianApp) -> Unit, onSelectAll: () -> Unit, onClear: () -> Unit, onInstall: () -> Unit, onBack: () -> Unit,
) {
    val list = apps.filter { states[it.id] != State.WEB && it.id != "rovianapp" }
    val total = list.filter { it.id in selected }.sumOf { it.android?.size ?: 0L }
    Column(Modifier.fillMaxSize().background(Rovian.canvasBrush).statusBarsPadding()) {
        Row(Modifier.padding(horizontal = 20.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            CircleButton(Icons.AutoMirrored.Rounded.ArrowBack, "Back", onClick = onBack)
            Grow()
            CircleButton(Icons.Rounded.Tune, "Filters", badge = selected.size.takeIf { it > 0 }) {}
        }
        Box(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 10.dp)) {
                for (col in 0..2) {
                    Column(Modifier.weight(1f).padding(top = if (col == 1) 0.dp else 90.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(26.dp)) {
                        list.filterIndexed { i, _ -> i % 3 == col }.forEach { a -> FlowerApp(a, states[a.id] ?: State.SOON, a.id in selected) { onToggle(a) } }
                    }
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("To download", style = Rovian.small.copy(color = Rovian.Ink))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 20.dp)) {
                CircleButton(Icons.Rounded.Remove, "Clear", dark = true, size = 54.dp, onClick = onClear)
                Grow()
                Text(if (total == 0L) "0" else mb(total).substringBefore(" "), style = Rovian.number.copy(color = Rovian.Ink))
                Text(if (total >= 1_000_000 || total == 0L) "MB" else "KB", style = Rovian.label.copy(color = Rovian.Ink), modifier = Modifier.padding(start = 4.dp, top = 14.dp))
                Grow()
                CircleButton(Icons.Rounded.Add, "Select everything available", dark = true, size = 54.dp, onClick = onSelectAll)
            }
        }
        Row(Modifier.fillMaxWidth().clip(Rovian.SheetShape).background(Rovian.Ink).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text("Apps", style = Rovian.small.copy(color = Color.White.copy(alpha = 0.7f)))
                Text("${list.count { (states[it.id] ?: State.SOON) in setOf(State.INSTALLED, State.UPDATE) }} on this phone", style = Rovian.label.copy(color = Rovian.Badge))
            }
            Spacer(Modifier.width(22.dp))
            Column {
                Text("Selected", style = Rovian.small.copy(color = Color.White.copy(alpha = 0.7f)))
                Text("${selected.size}", style = Rovian.label.copy(color = Color.White))
            }
            Grow()
            BlackPill("Install", white = true, onClick = onInstall)
        }
    }
}

@Composable
private fun FlowerApp(a: RovianApp, state: State, selected: Boolean, onClick: () -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.press(onClick)) {
        Tag(a.android?.let { mb(it.size) } ?: if (state == State.PC_ONLY) "PC" else "Soon")
        Spacer(Modifier.height(6.dp))
        Box(contentAlignment = Alignment.Center) {
            Box(Modifier.size(108.dp).offset(x = 6.dp, y = 6.dp).clip(FlowerShape(6, 0.12f)).background(Color(0xFF2A2523)))
            Artwork(a, Modifier.size(104.dp).clip(FlowerShape(6, 0.12f)).border(if (selected) 3.dp else 0.dp, Rovian.Ink, FlowerShape(6, 0.12f)))
            if (selected) Box(Modifier.align(Alignment.TopEnd).size(26.dp).clip(CircleShape).background(Rovian.Ink), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
            }
        }
        Text(when (state) { State.INSTALLED -> "Installed"; State.UPDATE -> "Update ready"; State.AVAILABLE -> "Available"; State.PC_ONLY -> "For PC"; State.SOON -> "Coming soon"; State.WEB -> "Web" },
            style = Rovian.tiny.copy(color = Rovian.Ink), modifier = Modifier.offset(y = (-10).dp).clip(CircleShape).background(Color.White).padding(horizontal = 9.dp, vertical = 3.dp))
        Text(a.name, style = Rovian.label.copy(color = Rovian.Ink), maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(a.info.kind, style = Rovian.small.copy(color = Rovian.Muted))
    }
}

// ------------------------------------------------------------------------------------------------ Releases

/** "Booking Calendar", for Rovian: the days an app had a release, a month at a time. */
@Composable
fun ReleasesScreen(apps: List<RovianApp>, releases: List<Release>, name: String, onOpen: (RovianApp) -> Unit) {
    val zone = ZoneId.systemDefault()
    val withReleases = apps.filter { a -> releases.any { it.app == a.id } }
    var appId by remember { mutableStateOf(withReleases.firstOrNull()?.id ?: apps.firstOrNull()?.id) }
    val app = apps.firstOrNull { it.id == appId }
    val mine = releases.filter { it.app == appId }
    var month by remember { mutableStateOf(mine.firstOrNull()?.let { YearMonth.from(it.published.atZone(zone)) } ?: YearMonth.now()) }
    val byDay = mine.groupBy { it.published.atZone(zone).toLocalDate() }
    var day by remember { mutableStateOf<LocalDate?>(byDay.keys.filter { YearMonth.from(it) == month }.maxOrNull()) }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFFFFFCFA), Color(0xFFF6E9E4)))).statusBarsPadding()) {
        Column(Modifier.weight(1f).padding(horizontal = 20.dp).verticalScroll(rememberScrollState())) {
            Row(Modifier.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(Rovian.Blush), contentAlignment = Alignment.Center) {
                    Text(name.take(1).uppercase().ifBlank { "R" }, style = Rovian.heading.copy(color = Rovian.OrangeDeep))
                }
                Grow()
                CircleButton(Icons.Rounded.Search, "Search") {}
            }
            Spacer(Modifier.height(18.dp))
            Row {
                Text(app?.name ?: "", style = Rovian.label.copy(color = Rovian.Ink, fontSize = 20.sp))
                Text("  ·  ${app?.info?.kind ?: ""}", style = Rovian.label.copy(color = Rovian.Muted, fontSize = 20.sp))
            }
            Text("Release Calendar", style = Rovian.hero.copy(color = Rovian.Ink, fontSize = 40.sp), modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(16.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Chip(month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()), selected = true, icon = Icons.Rounded.CalendarMonth) {
                        val months = byDay.keys.map { YearMonth.from(it) }.distinct().sortedDescending()
                        month = months.getOrNull((months.indexOf(month) + 1) % months.size.coerceAtLeast(1)) ?: month
                        day = byDay.keys.filter { YearMonth.from(it) == month }.maxOrNull()
                    }
                }
                items(withReleases) { a -> Chip(a.name, selected = false, removable = a.id == appId) {
                    appId = a.id
                    val first = releases.firstOrNull { it.app == a.id }
                    month = first?.let { YearMonth.from(it.published.atZone(zone)) } ?: YearMonth.now()
                    day = first?.published?.atZone(zone)?.toLocalDate()
                } }
            }
            Spacer(Modifier.height(20.dp))
            Row(Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { Text(it, style = Rovian.small.copy(color = Rovian.Muted), textAlign = TextAlign.Center, modifier = Modifier.weight(1f)) }
            }
            val first = month.atDay(1)
            val lead = first.dayOfWeek.value - 1
            val cells = lead + month.lengthOfMonth()
            for (w in 0 until (cells + 6) / 7) {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    for (d in 0..6) {
                        val n = w * 7 + d - lead + 1
                        Box(Modifier.weight(1f).height(52.dp), contentAlignment = Alignment.Center) {
                            if (n in 1..month.lengthOfMonth()) {
                                val date = month.atDay(n)
                                val has = byDay.containsKey(date)
                                val on = date == day
                                Box(Modifier.size(48.dp).clip(CircleShape).background(if (on) Rovian.Ink else if (has) Color.White else Color.Transparent)
                                    .press { if (has) day = date }, contentAlignment = Alignment.Center) {
                                    Text("$n", style = Rovian.label.copy(color = if (on) Color.White else if (has) Rovian.Ink else Rovian.Faint, fontSize = 17.sp))
                                }
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(18.dp))
            val today = day?.let { byDay[it] }.orEmpty()
            Text(if (today.isEmpty()) "No release on the chosen day" else "Released that day", style = Rovian.label.copy(color = Rovian.Ink, fontSize = 18.sp))
            Row(Modifier.padding(vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                today.take(2).forEachIndexed { i, r ->
                    Box(Modifier.weight(1f).height(54.dp).clip(CircleShape).background(if (i == 0) Rovian.Ink else Color.White), contentAlignment = Alignment.Center) {
                        Text(r.tag, style = Rovian.label.copy(color = if (i == 0) Color.White else Rovian.Ink, fontSize = 17.sp))
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().clip(Rovian.SheetShape).background(Rovian.Ink).navigationBarsPadding().padding(horizontal = 22.dp, vertical = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(day?.let { "${it.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())}, ${it.dayOfMonth}" } ?: "No releases yet", style = Rovian.heading.copy(color = Color.White))
                Text(byDay[day]?.firstOrNull()?.name ?: (app?.name ?: ""), style = Rovian.small.copy(color = Color.White.copy(alpha = 0.7f)), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (app != null) BlackPill("Get ${app.name}", white = true) { onOpen(app) }
        }
    }
}

// ------------------------------------------------------------------------------------------------ You

@Composable
fun YouScreen(name: String, onName: () -> Unit, apps: Int, checkedAt: String?) {
    Column(Modifier.fillMaxSize().background(Rovian.canvasBrush).statusBarsPadding().padding(horizontal = 22.dp)) {
        Spacer(Modifier.height(24.dp))
        TwoTone("You,", name.ifBlank { "there" }, style = Rovian.title)
        Spacer(Modifier.height(24.dp))
        Row(Modifier.fillMaxWidth().clip(Rovian.TileShape).background(Color.White).press(onName).padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("What Rovian calls you", style = Rovian.small.copy(color = Rovian.Muted))
                Text(name.ifBlank { "Not set" }, style = Rovian.label.copy(color = Rovian.Ink))
            }
            Text("Change", style = Rovian.label.copy(color = Rovian.OrangeDeep))
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(Rovian.TileShape).background(Color.White).padding(18.dp)) {
            Text("Rovian ID", style = Rovian.small.copy(color = Rovian.Muted))
            Text("Signing in with your Rovian ID arrives once Rovian ID is ready. Until then your name stays on this phone.", style = Rovian.body.copy(color = Rovian.Ink))
        }
        Spacer(Modifier.height(12.dp))
        Column(Modifier.fillMaxWidth().clip(Rovian.TileShape).background(Color.White).padding(18.dp)) {
            Text("Catalogue", style = Rovian.small.copy(color = Rovian.Muted))
            Text("$apps apps, from each app's own GitHub release. Every download is checked against its SHA-256 before Android installs it.", style = Rovian.body.copy(color = Rovian.Ink))
            checkedAt?.let { Text("Checked $it", style = Rovian.small.copy(color = Rovian.Muted), modifier = Modifier.padding(top = 6.dp)) }
        }
    }
}

