package com.rovian.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.rovian.app.account.Account
import com.rovian.app.account.RovianIdError
import com.rovian.app.data.Catalog
import com.rovian.app.data.Release
import com.rovian.app.data.RovianApp
import com.rovian.app.ui.RovianApp
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private var apps by mutableStateOf<List<RovianApp>?>(null)
    private var releases by mutableStateOf<List<Release>>(emptyList())
    private var installed by mutableStateOf<Map<String, String?>>(emptyMap())
    private var error by mutableStateOf<String?>(null)
    private var authMessage by mutableStateOf<String?>(null)
    private var openYou by mutableStateOf(0)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent { RovianApp(apps, releases, installed, error, onRetry = { load() }, onChanged = { scan() }, authMessage = authMessage, openYou = openYou) }
        load()
        handle(intent)
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); handle(intent) }

    /** Rovian ID sends you back to rovian://auth/callback after you sign in. */
    private fun handle(intent: Intent?) {
        val data = intent?.data ?: return
        val id = Account.id(this)
        if (!id.isCallback(data)) return
        setIntent(Intent(intent).setData(null))
        openYou++
        lifecycleScope.launch { authMessage = try { id.complete(data); null } catch (e: RovianIdError) { e.userMessage } }
    }

    override fun onResume() { super.onResume(); scan() }

    private fun load() {
        error = null
        lifecycleScope.launch {
            try {
                val list = Catalog.fetch()
                apps = list; scan()
                releases = Catalog.releases(list)
            } catch (e: Exception) { error = "Couldn't reach the Rovian catalogue. Check your connection." }
        }
    }

    private fun scan() { apps?.let { list -> installed = list.associate { it.id to Catalog.installed(this, it) } } }
}

/** Android's installer reports back here; when it needs you to confirm, we show its screen. */
class InstallReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -999) == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            val confirm = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
            else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
            confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        }
    }
}
