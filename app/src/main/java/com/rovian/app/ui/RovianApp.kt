package com.rovian.app.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.collectAsState
import com.rovian.app.account.Account
import com.rovian.app.account.ValeError
import com.rovian.app.account.ValeMe
import com.rovian.app.data.Catalog
import com.rovian.app.data.Release
import com.rovian.app.data.RovianApp
import com.rovian.app.design.BlackPill
import com.rovian.app.design.Rovian
import com.rovian.app.design.TabBar
import com.rovian.app.design.Tag
import com.rovian.app.design.TwoTone
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Everything the Rovian app shows. [apps] null = still loading; [error] = the catalogue couldn't be read. */
@Composable
fun RovianApp(apps: List<RovianApp>?, releases: List<Release>, installed: Map<String, String?>, error: String?, onRetry: () -> Unit, onChanged: () -> Unit,
              authMessage: String? = null, openYou: Int = 0) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("rovian", Context.MODE_PRIVATE) }
    var localName by remember { mutableStateOf(prefs.getString("name", null)) }
    val id = remember { Account.id(ctx) }
    val user by id.user.collectAsState()
    var me by remember { mutableStateOf<ValeMe?>(null) }
    var accountMessage by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(user?.sub) {
        me = null
        if (user != null) me = try { Account.vale(ctx).me() } catch (e: ValeError) { accountMessage = e.userMessage; null }
    }
    // Signed in, Rovian calls you by your Rovian ID's first name; otherwise by the name you gave it on this phone.
    val name = user?.name?.substringBefore(' ')?.takeIf { it.isNotBlank() } ?: localName
    var tab by remember { mutableStateOf(0) }
    var shelf by remember { mutableStateOf(Shelf.ALL) }
    var pinned by remember { mutableStateOf(prefs.getStringSet("pinned", emptySet())!!.toSet()) }
    var selected by remember { mutableStateOf(emptySet<String>()) }
    val progress = remember { mutableStateMapOf<String, Float>() }
    var toast by remember { mutableStateOf<String?>(null) }
    var askName by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(toast) { if (toast != null) { delay(3200); toast = null } }
    LaunchedEffect(openYou) { if (openYou > 0) { tab = 4; askName = false } }
    val signIn: () -> Unit = { scope.launch { accountMessage = Account.signIn(ctx) } }

    if ((name == null && openYou == 0) || askName) {
        NamePrompt(localName.orEmpty(), onSignIn = signIn, message = authMessage ?: accountMessage) { n ->
            prefs.edit().putString("name", n.trim()).apply(); localName = n.trim(); askName = false
        }
        return
    }
    if (apps == null) {
        Box(Modifier.fillMaxSize().background(Rovian.warmBrush), contentAlignment = Alignment.Center) {
            if (error != null) Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(30.dp)) {
                Text(error, style = Rovian.body.copy(color = Color.White))
                Spacer(Modifier.height(16.dp)); BlackPill("Try again", onClick = onRetry)
            } else Text("Getting the Rovian catalogue…", style = Rovian.body.copy(color = Color.White))
        }
        return
    }
    val states = apps.associate { it.id to stateOf(it, installed[it.id]) }

    fun act(a: RovianApp) {
        when (states[a.id]) {
            State.INSTALLED -> if (!Catalog.open(ctx, a)) toast = "Couldn't open ${a.name}"
            State.UPDATE, State.AVAILABLE -> if (a.id !in progress) scope.launch {
                progress[a.id] = 0f
                try { Catalog.install(ctx, a) { p -> progress[a.id] = p }; toast = "Android will ask you to confirm installing ${a.name}" }
                catch (e: Exception) { toast = e.message ?: "Couldn't install ${a.name}" }
                progress.remove(a.id); onChanged()
            }
            State.PC_ONLY -> toast = "${a.name} is for Windows. Get it from the Rovian installer on your PC."
            State.WEB -> runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/thysbango-star")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            else -> toast = "${a.name} is coming soon"
        }
    }

    Box(Modifier.fillMaxSize()) {
        AnimatedContent(tab, transitionSpec = { (fadeIn(spring(stiffness = 500f)) + scaleIn(spring(dampingRatio = 0.86f, stiffness = 420f), initialScale = 0.96f)) togetherWith fadeOut(spring(stiffness = 700f)) }, label = "tabs") { t ->
            Box(Modifier.fillMaxSize().padding(bottom = if (t == 1 || t == 2) 0.dp else 86.dp)) {
                when (t) {
                    0 -> HomeScreen(name.orEmpty(), apps, states, pinned, shelf, onShelf = { shelf = it },
                        onPin = { a -> pinned = if (a.id in pinned) pinned - a.id else pinned + a.id; prefs.edit().putStringSet("pinned", pinned).apply() },
                        onAction = { act(it) }, onSearch = { tab = 2 }, onUpdates = { shelf = Shelf.UPDATES }, progress = progress)
                    1 -> ReleasesScreen(apps, releases, name.orEmpty()) { act(it) }
                    2 -> AppsScreen(apps, states, selected,
                        onToggle = { a -> if (states[a.id] == State.AVAILABLE || states[a.id] == State.UPDATE) selected = if (a.id in selected) selected - a.id else selected + a.id else act(a) },
                        onSelectAll = { selected = apps.filter { states[it.id] == State.AVAILABLE || states[it.id] == State.UPDATE }.map { it.id }.toSet() },
                        onClear = { selected = emptySet() },
                        onInstall = { val go = apps.filter { it.id in selected }; selected = emptySet(); go.forEach { act(it) } },
                        onBack = { tab = 0 })
                    3 -> HomeScreen(name.orEmpty(), apps.filter { it.id in pinned }, states, pinned, Shelf.ALL, onShelf = {}, onPin = { a -> pinned = pinned - a.id; prefs.edit().putStringSet("pinned", pinned).apply() },
                        onAction = { act(it) }, onSearch = { tab = 2 }, onUpdates = { tab = 0; shelf = Shelf.UPDATES }, progress = progress)
                    else -> YouScreen(localName.orEmpty(), onName = { askName = true }, apps = apps.size, checkedAt = null,
                        user = user, me = me, message = authMessage ?: accountMessage, onSignIn = signIn,
                        onSignOut = { id.signOut(); me = null; accountMessage = null })
                }
            }
        }
        if (tab != 1 && tab != 2) TabBar(
            listOf(Icons.Rounded.Home to "Home", Icons.Rounded.CalendarMonth to "Releases", Icons.Rounded.GridView to "All apps", Icons.Rounded.Favorite to "Pinned", Icons.Rounded.Person to "You"),
            selected = tab, modifier = Modifier.align(Alignment.BottomCenter),
        ) { tab = it }
        toast?.let { Box(Modifier.fillMaxSize().navigationBarsPadding().padding(bottom = 110.dp, start = 20.dp, end = 20.dp), contentAlignment = Alignment.BottomCenter) { Tag(it) } }
    }
    // Releases has no tab bar of its own in the design; back returns home.
    androidx.activity.compose.BackHandler(tab != 0) { tab = 0 }
}

/** First run: sign in with your Rovian ID, or just tell Rovian what to call you (that stays on this phone). */
@Composable
fun NamePrompt(start: String, onSignIn: () -> Unit = {}, message: String? = null, onDone: (String) -> Unit) {
    var n by remember { mutableStateOf(start) }
    Column(Modifier.fillMaxSize().background(Rovian.warmBrush).padding(horizontal = 24.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
        TwoTone("Hey,", "who's this?", mutedColor = Color.White.copy(alpha = 0.6f), strongColor = Color.White)
        Spacer(Modifier.height(10.dp))
        Text("Tell Rovian what to call you. It stays on this phone.", style = Rovian.body.copy(color = Color.White.copy(alpha = 0.85f)))
        Spacer(Modifier.height(24.dp))
        Box(Modifier.fillMaxWidth().height(56.dp).clip(CircleShape).background(Color(0x40FFFFFF)).padding(horizontal = 22.dp), contentAlignment = Alignment.CenterStart) {
            if (n.isEmpty()) Text("Your first name", style = Rovian.label.copy(color = Color.White.copy(alpha = 0.6f)))
            BasicTextField(n, { n = it.take(30) }, singleLine = true, textStyle = Rovian.label.copy(color = Color.White), cursorBrush = SolidColor(Color.White), modifier = Modifier.fillMaxWidth())
        }
        Spacer(Modifier.height(14.dp))
        BlackPill(if (n.isBlank()) "Skip" else "Continue", Modifier.fillMaxWidth()) { onDone(n) }
        Spacer(Modifier.height(10.dp))
        BlackPill("Sign in with Rovian ID", Modifier.fillMaxWidth(), white = true, onClick = onSignIn)
        message?.let { Text(it, style = Rovian.small.copy(color = Color.White), modifier = Modifier.padding(top = 12.dp)) }
    }
}
