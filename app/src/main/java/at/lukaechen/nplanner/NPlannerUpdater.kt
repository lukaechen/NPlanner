package at.lukaechen.nplanner

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

// The repository is public, so the releases API and the APK download need no token.
private const val RELEASES_URL = "https://api.github.com/repos/lukaechen/NPlanner/releases/latest"
private const val UPDATE_PREFS = "nplanner-update"
private const val KEY_AUTO = "auto_check"
private const val KEY_LAST_CHECK = "last_check"
private const val KEY_DISMISSED = "dismissed_version"
private const val AUTO_CHECK_INTERVAL_MS = 60 * 60 * 1000L

internal data class NpRelease(val version: String, val apkUrl: String, val size: Long)

internal sealed interface NpUpdateStatus {
    data object Idle : NpUpdateStatus
    data object Checking : NpUpdateStatus
    data object UpToDate : NpUpdateStatus
    data class Available(val release: NpRelease) : NpUpdateStatus
    data class Downloading(val release: NpRelease, val progress: Float) : NpUpdateStatus
    data class Installing(val release: NpRelease) : NpUpdateStatus
    data class Failed(val message: String, val release: NpRelease? = null) : NpUpdateStatus
}

/** Checks GitHub Releases for a newer signed APK and hands it to Android's package installer. */
internal object NPlannerUpdater {
    var status by mutableStateOf<NpUpdateStatus>(NpUpdateStatus.Idle)
        private set

    private fun prefs(context: Context) = context.getSharedPreferences(UPDATE_PREFS, Context.MODE_PRIVATE)
    fun autoCheck(context: Context) = prefs(context).getBoolean(KEY_AUTO, true)
    fun setAutoCheck(context: Context, on: Boolean) = prefs(context).edit().putBoolean(KEY_AUTO, on).apply()
    fun dismissed(context: Context) = prefs(context).getString(KEY_DISMISSED, "").orEmpty()
    fun dismiss(context: Context, version: String) = prefs(context).edit().putString(KEY_DISMISSED, version).apply()

    /** "1.2.10" > "1.2.9"; missing parts count as 0. */
    fun isNewer(candidate: String, current: String): Boolean {
        val a = candidate.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        val b = current.removePrefix("v").split('.').map { it.toIntOrNull() ?: 0 }
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** [force] = user tapped "check"; otherwise at most once per hour and only if auto check is on. */
    suspend fun check(context: Context, force: Boolean) {
        val p = prefs(context)
        if (!force && (!autoCheck(context) || System.currentTimeMillis() - p.getLong(KEY_LAST_CHECK, 0) < AUTO_CHECK_INTERVAL_MS)) return
        if (status is NpUpdateStatus.Checking || status is NpUpdateStatus.Downloading || status is NpUpdateStatus.Installing) return
        status = NpUpdateStatus.Checking
        status = withContext(Dispatchers.IO) {
            runCatching {
                val c = URL(RELEASES_URL).openConnection() as HttpURLConnection
                c.setRequestProperty("Accept", "application/vnd.github+json")
                c.connectTimeout = 15000; c.readTimeout = 20000
                val code = c.responseCode
                // 404 = no release published yet.
                if (code == 404) return@runCatching NpUpdateStatus.UpToDate
                check(code in 200..299) { "GitHub HTTP $code" }
                val json = JSONObject(c.inputStream.use { String(it.readBytes()) })
                val assets = json.optJSONArray("assets")
                val apk = (0 until (assets?.length() ?: 0)).map { assets!!.getJSONObject(it) }
                    .firstOrNull { it.optString("name").endsWith(".apk") }
                val version = json.optString("tag_name").removePrefix("v")
                p.edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
                if (apk == null || !isNewer(version, NPLANNER_VERSION)) NpUpdateStatus.UpToDate
                else NpUpdateStatus.Available(NpRelease(version, apk.getString("browser_download_url"), apk.optLong("size")))
            }.getOrElse { NpUpdateStatus.Failed(it.message ?: it.javaClass.simpleName) }
        }
    }

    /** False when Android still has to allow NPlanner to install apps; the caller then opens that setting. */
    fun canInstall(context: Context) = context.packageManager.canRequestPackageInstalls()

    fun openInstallPermission(context: Context) {
        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    suspend fun downloadAndInstall(context: Context, release: NpRelease) {
        status = NpUpdateStatus.Downloading(release, 0f)
        val result = withContext(Dispatchers.IO) {
            runCatching {
                val file = File(context.cacheDir, "update/NPlanner.apk").apply { parentFile?.mkdirs(); delete() }
                val c = URL(release.apkUrl).openConnection() as HttpURLConnection
                c.connectTimeout = 15000; c.readTimeout = 30000
                check(c.responseCode in 200..299) { "Download HTTP ${c.responseCode}" }
                val total = c.contentLengthLong.takeIf { it > 0 } ?: release.size
                c.inputStream.use { input -> file.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024); var done = 0L; var lastShown = 0f
                    while (true) {
                        val n = input.read(buf); if (n < 0) break
                        out.write(buf, 0, n); done += n
                        val progress = if (total > 0) (done.toFloat() / total).coerceIn(0f, 1f) else 0f
                        if (progress - lastShown >= .01f) { lastShown = progress; status = NpUpdateStatus.Downloading(release, progress) }
                    }
                } }
                // A connection that drops can end the stream early without an error; do not hand half an APK to the installer.
                check(total <= 0 || file.length() == total) { "Download incomplete" }
                install(context, file)
            }
        }
        status = result.fold({ NpUpdateStatus.Installing(release) }, { NpUpdateStatus.Failed(it.message ?: it.javaClass.simpleName, release) })
    }

    private fun install(context: Context, apk: File) {
        val installer = context.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
            setAppPackageName(context.packageName)
            // Android 12+: once NPlanner installed itself, later updates may skip the confirmation; the system decides.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
        val id = installer.createSession(params)
        installer.openSession(id).use { session ->
            session.openWrite("NPlanner.apk", 0, apk.length()).use { out ->
                apk.inputStream().use { it.copyTo(out) }
                session.fsync(out)
            }
            val callback = PendingIntent.getBroadcast(context, id, Intent(context, NPlannerUpdateReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE)
            session.commit(callback.intentSender)
        }
        apk.delete()
    }

    internal fun installFailed(message: String) {
        val release = (status as? NpUpdateStatus.Installing)?.release
        status = NpUpdateStatus.Failed(message, release)
    }

    internal fun installCancelled() {
        (status as? NpUpdateStatus.Installing)?.let { status = NpUpdateStatus.Available(it.release) }
    }
}

/** Result of the install session: shows Android's confirmation screen or reports the failure. */
class NPlannerUpdateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (val code = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                @Suppress("DEPRECATION") val confirm = intent.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)
                runCatching { confirm?.let { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
                    .onFailure { NPlannerUpdater.installFailed(it.message ?: "Installation konnte nicht starten") }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit // The app is replaced and restarted by the system.
            PackageInstaller.STATUS_FAILURE_ABORTED -> NPlannerUpdater.installCancelled()
            else -> NPlannerUpdater.installFailed(intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Code $code")
        }
    }
}

/** Starts the download, or first sends the user to "Install unknown apps" if Android has not allowed it yet. */
@Composable
private fun rememberInstallAction(): (NpRelease) -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    return { release ->
        if (!NPlannerUpdater.canInstall(context)) NPlannerUpdater.openInstallPermission(context)
        else scope.launch { NPlannerUpdater.downloadAndInstall(context, release) }
    }
}

@Composable
private fun updateStatusText(status: NpUpdateStatus): String = when (status) {
    NpUpdateStatus.Idle -> npString(R.string.np_update_idle)
    NpUpdateStatus.Checking -> npString(R.string.np_update_checking)
    NpUpdateStatus.UpToDate -> npString(R.string.np_update_up_to_date)
    is NpUpdateStatus.Available -> npString(R.string.np_update_available, status.release.version)
    is NpUpdateStatus.Downloading -> npString(R.string.np_update_downloading, (status.progress * 100).toInt())
    is NpUpdateStatus.Installing -> npString(R.string.np_update_installing)
    is NpUpdateStatus.Failed -> npString(R.string.np_update_failed, status.message)
}

/** Settings card: auto check switch, status, check / install buttons. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NPlannerUpdateSettings() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val status = NPlannerUpdater.status
    val install = rememberInstallAction()
    var auto by remember { mutableStateOf(NPlannerUpdater.autoCheck(context)) }
    val busy = status is NpUpdateStatus.Checking || status is NpUpdateStatus.Downloading || status is NpUpdateStatus.Installing
    val release = (status as? NpUpdateStatus.Available)?.release ?: (status as? NpUpdateStatus.Failed)?.release
    Surface(color = Panel, shape = NpRadius.Medium, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column {
                Text(npString(R.string.np_update_installed, NPLANNER_VERSION), color = White, fontSize = NpType.Body)
                Text(updateStatusText(status), color = if (status is NpUpdateStatus.Failed) Red else Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                val label = npString(R.string.np_update_auto)
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(label, color = White, fontSize = NpType.Body)
                    Text(npString(R.string.np_update_auto_desc), color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
                }
                Switch(checked = auto, onCheckedChange = { auto = it; NPlannerUpdater.setAutoCheck(context, it) })
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NpDialogButton(onClick = { scope.launch { NPlannerUpdater.check(context, force = true) } },
                    kind = if (release == null) NpButtonKind.Primary else NpButtonKind.Quiet,
                    label = npString(R.string.np_update_check), enabled = !busy)
                if (release != null) NpDialogButton(onClick = { install(release) }, kind = NpButtonKind.Primary,
                    label = npString(R.string.np_update_install), enabled = !busy)
            }
            if (release != null && !NPlannerUpdater.canInstall(context))
                Text(npString(R.string.np_update_permission_hint), color = Muted, fontSize = NpType.Caption, lineHeight = 16.sp)
        }
    }
}

/** Checks on app start (hourly at most) and offers a found update once per version. */
@Composable
internal fun NPlannerUpdatePrompt() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { NPlannerUpdater.check(context, force = false) }
    val status = NPlannerUpdater.status
    var shownFor by remember { mutableStateOf<String?>(null) }
    val install = rememberInstallAction()
    val available = (status as? NpUpdateStatus.Available)?.release
    LaunchedEffect(available?.version) {
        if (available != null && shownFor == null && NPlannerUpdater.dismissed(context) != available.version) shownFor = available.version
    }
    val version = shownFor ?: return
    val release = when (status) {
        is NpUpdateStatus.Available -> status.release
        is NpUpdateStatus.Downloading -> status.release
        is NpUpdateStatus.Installing -> status.release
        is NpUpdateStatus.Failed -> status.release
        else -> null
    }
    if (release == null || release.version != version) return
    val close = { NPlannerUpdater.dismiss(context, version); shownFor = "" }
    val busy = status is NpUpdateStatus.Downloading || status is NpUpdateStatus.Installing
    AlertDialog(
        onDismissRequest = { if (!busy) close() },
        containerColor = Panel, shape = NpRadius.Large,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        title = { NpDialogTitle(npString(R.string.np_update_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(npString(R.string.np_update_dialog_text, release.version, NPLANNER_VERSION), color = Muted)
                if (status !is NpUpdateStatus.Available) Text(updateStatusText(status), color = if (status is NpUpdateStatus.Failed) Red else Muted, fontSize = NpType.Caption)
            }
        },
        confirmButton = { NpDialogButton(onClick = { install(release) }, kind = NpButtonKind.Primary, label = npString(R.string.np_update_install), enabled = !busy) },
        dismissButton = { NpDialogButton(onClick = close, kind = NpButtonKind.Quiet, label = npString(R.string.np_update_later), enabled = !busy) }
    )
}
