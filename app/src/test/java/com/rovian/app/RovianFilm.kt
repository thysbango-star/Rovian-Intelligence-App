package com.rovian.app

import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.rovian.app.data.Catalog
import com.rovian.app.data.Release
import com.rovian.app.ui.AppsScreen
import com.rovian.app.ui.HomeScreen
import com.rovian.app.ui.ReleasesScreen
import com.rovian.app.ui.Shelf
import com.rovian.app.ui.State
import com.rovian.app.ui.YouScreen
import com.rovian.app.ui.stateOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Records the Rovian app from the real screens, at 30 fps, fed by a copy of the real Rovian catalogue
 * (src/test/resources/rovian-catalog.json, as published on the catalog branch). On the recording stage no
 * Rovian app is installed, except Nebula and Forma, shown as installed so every state appears. Only runs with -Pfilm.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h866dp-xhdpi")
class RovianFilm {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val fps = 30
    private var frame = 0
    private lateinit var out: File
    private var scene by mutableStateOf(0)
    private var caption by mutableStateOf("")
    private var shelf by mutableStateOf(Shelf.ALL)
    private var selected by mutableStateOf(emptySet<String>())
    private var pager: PagerState? = null
    private var scope: CoroutineScope? = null
    private var you by mutableStateOf<com.rovian.app.account.RovianUser?>(null)
    private var storage by mutableStateOf<com.rovian.app.account.ValeMe?>(null)

    @Test
    fun film() {
        assumeTrue(System.getProperty("rovian.film") == "1")
        out = File(System.getProperty("rovian.filmDir") ?: "build/film").apply { mkdirs() }
        val json = javaClass.classLoader!!.getResource("rovian-catalog.json")!!.readText()
        val apps = Catalog.parse(json)
        val installed = mapOf("nebula" to "0.0.1", "forma" to apps.first { it.id == "forma" }.android?.version)
        val states = apps.associate { it.id to stateOf(it, installed[it.id]) }
        val releases = apps.mapNotNull { a -> (a.android ?: a.windows)?.published?.let { Release(a.id, (a.android ?: a.windows)!!.version, a.name + " " + (a.android ?: a.windows)!!.version, it) } }
        rule.mainClock.autoAdvance = false
        rule.setContent {
            scope = rememberCoroutineScope()
            Box(Modifier.fillMaxSize()) {
                when (scene) {
                    0 -> { val p = rememberPagerState { apps.count { states[it.id] != State.WEB } }; pager = p
                        HomeScreen("Thys", apps, states, setOf("nebula"), shelf, {}, {}, {}, {}, {}, emptyMap(), pager = p) }
                    1 -> AppsScreen(apps, states, selected, {}, {}, {}, {}, {})
                    2 -> ReleasesScreen(apps, releases, "Thys") {}
                    3 -> YouScreen("Thys", {}, apps.size, null, user = you, me = storage)
                }
                if (caption.isNotEmpty()) Text(caption, color = Color.White, style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 120.dp).background(Color(0xB3111111), CircleShape).padding(horizontal = 14.dp, vertical = 7.dp))
            }
        }
        try {
            caption = "Rovian, in the Hey, Catherine design"; hold(2.5)
            for (i in 1..4) { scope?.launch { pager?.animateScrollToPage(i) }; hold(1.1) }
            caption = "Shelves: what's installed, what needs an update"; shelf = Shelf.INSTALLED; hold(1.6); shelf = Shelf.UPDATES; hold(1.6); shelf = Shelf.ALL; hold(1.0)
            scene = 1; caption = "Every app in a flower frame; pick several"; hold(1.8)
            for (id in listOf("nude", "wave", "passgate")) { selected = selected + id; hold(0.9) }
            hold(1.4)
            scene = 2; caption = "Release calendar, from each app's real releases"; hold(3.5)
            scene = 3; caption = "You: sign in with your Rovian ID"; hold(2.8)
            // The account and storage below are invented for the film.
            you = com.rovian.app.account.RovianUser("film", "Catherine", "", null); caption = "Signed in: one account for every Rovian app"; hold(1.6)
            storage = com.rovian.app.account.ValeMe("film", "", "Catherine", 18_400_000_000L, 1L shl 40); caption = "Your Vale storage, the same on every device"; hold(3.2)
        } finally { finish() }
    }

    private fun hold(sec: Double) {
        repeat((sec * fps).toInt().coerceAtLeast(1)) { rule.mainClock.advanceTimeBy(1000L / fps, ignoreFrameDuration = true); capture() }
    }

    private var ffmpeg: Process? = null
    private var raw: java.io.OutputStream? = null

    private fun capture() {
        val v = (rule.activity.findViewById<android.view.ViewGroup>(android.R.id.content)).getChildAt(0)
        val w = v.width and 1.inv(); val h = v.height and 1.inv()
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        val tool = System.getProperty("rovian.ffmpeg").orEmpty()
        if (raw == null && tool.isNotEmpty() && File(tool).canExecute()) {
            ffmpeg = ProcessBuilder(tool, "-y", "-loglevel", "error", "-f", "rawvideo", "-pix_fmt", "bgra", "-s", "${w}x$h", "-r", "$fps", "-i", "-",
                "-c:v", "libx264", "-preset", "veryfast", "-crf", "20", "-pix_fmt", "yuv420p", "-movflags", "+faststart", File(out, "rovian-film.mp4").absolutePath)
                .redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.INHERIT).start()
            raw = java.io.BufferedOutputStream(ffmpeg!!.outputStream, 1 shl 22)
        }
        if (frame % 90 == 45) File(out, "still-%05d.png".format(frame)).outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        raw?.let { val buf = java.nio.ByteBuffer.allocate(w * h * 4); bmp.copyPixelsToBuffer(buf); it.write(buf.array()) }
        frame++; bmp.recycle()
    }

    private fun finish() { raw?.close(); ffmpeg?.waitFor(); raw = null; println("Rovian film: $frame frames") }
}
