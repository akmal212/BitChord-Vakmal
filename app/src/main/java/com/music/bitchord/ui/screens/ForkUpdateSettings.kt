package com.music.bitchord.ui.screens

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.music.bitchord.BuildConfig
import com.music.bitchord.data.AppUpdateChecker
import com.music.bitchord.ui.components.IosSwitch
import com.music.bitchord.ui.icons.SfIcons
import kotlinx.coroutines.launch

/**
 * The fork's update switch. In its own preference file rather than
 * `AppSettings`, so upstream's changes there never collide with it.
 */
object ForkUpdatePrefs {
    private const val FILE = "fork_update"
    private const val KEY_AUTO_CHECK = "auto_check"

    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun autoCheck(context: Context): Boolean = prefs(context).getBoolean(KEY_AUTO_CHECK, false)

    fun setAutoCheck(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_AUTO_CHECK, value).apply()
    }
}

/** Settings card: whether to look for updates on launch, and a button to look now. */
@Composable
internal fun ForkUpdateSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var autoCheck by remember { mutableStateOf(ForkUpdatePrefs.autoCheck(context)) }
    var checking by remember { mutableStateOf(false) }
    var checked by remember { mutableStateOf(false) }
    val update by AppUpdateChecker.available.collectAsStateWithLifecycle()

    fun toggle(value: Boolean) {
        autoCheck = value
        ForkUpdatePrefs.setAutoCheck(context, value)
    }

    SettingsGroup(header = "Update") {
        SettingsRow(
            icon = SfIcons.Cached,
            title = "Cek update otomatis",
            subtitle = if (autoCheck) "Dicek setiap aplikasi dibuka" else "Mati",
            trailing = { IosSwitch(checked = autoCheck, onCheckedChange = ::toggle) },
            onClick = { toggle(!autoCheck) },
        )
        SettingsRow(
            icon = SfIcons.Download,
            title = "Cek update sekarang",
            // The checker does not say why it found nothing, so neither does this.
            subtitle = when {
                BuildConfig.UPDATE_REPO.isBlank() -> "Build ini tidak punya sumber update"
                checking -> "Memeriksa…"
                update != null -> "Versi ${update?.version} tersedia, lihat juga ikon di Beranda"
                checked -> "Tidak ada versi baru, atau GitHub tidak bisa dihubungi"
                else -> "Versi terpasang: ${BuildConfig.VERSION_NAME}"
            },
            enabled = !checking && BuildConfig.UPDATE_REPO.isNotBlank(),
            onClick = {
                checking = true
                scope.launch {
                    AppUpdateChecker.check()
                    checking = false
                    checked = true
                }
            },
        )
    }
}
