package at.lukaechen.nplanner

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun JournalLock(onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val store = remember { JournalStore(NPlannerStore.get(context)) }
    val storedPin = remember { store.pin }
    // Leaving the app must drop a passed fingerprint: MainActivity rebuilds this page through journalVisit.
    var resetting by remember { mutableStateOf(false) }
    if (storedPin == null || resetting) PinSetup(store, resetting, onUnlocked)
    else PinEntry(store, storedPin, onUnlocked, onReset = { resetting = true })
}

@Composable
internal fun PinSetup(store: JournalStore, resetting: Boolean, onDone: () -> Unit, onCancel: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    var first by remember { mutableStateOf("") }
    var second by remember { mutableStateOf("") }
    var mismatch by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    Screen(LocalNdot.current, npString(R.string.np_j_title),
        npString(if (resetting) R.string.np_j_lock_forgot_title else R.string.np_j_lock_title),
        npString(R.string.np_j_lock_setup_sub)) {
        PinField(npString(R.string.np_j_lock_pin), first) { first = it; mismatch = false }
        PinField(npString(R.string.np_j_lock_pin_repeat), second) { second = it; mismatch = false }
        if (mismatch) LockMessage(npString(R.string.np_j_lock_mismatch))
        LockButton(npString(R.string.np_70b73bbc118d), enabled = !saving && pinValid(first) && second.isNotEmpty()) {
            if (first != second) mismatch = true
            else {
                saving = true
                val pin = first
                scope.launch {
                    store.pin = withContext(Dispatchers.Default) { pinHash(pin) }
                    store.fails = 0
                    store.lockUntil = 0L
                    onDone()
                }
            }
        }
        if (onCancel != null) LockButton(npString(R.string.np_07af7cb30fca), NpButtonKind.Quiet, onClick = onCancel)
    }
}

@Composable
private fun PinEntry(store: JournalStore, storedPin: String, onUnlocked: () -> Unit, onReset: () -> Unit) {
    val activity = LocalActivity.current
    val scope = rememberCoroutineScope()
    var pin by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var checking by remember { mutableStateOf(false) }
    var remaining by remember { mutableLongStateOf(0L) }
    LaunchedEffect(checking) {
        if (checking) return@LaunchedEffect
        while (true) {
            val now = System.currentTimeMillis()
            val stored = store.lockUntil
            val end = pinLockEnd(stored, now, store.fails)
            // Stored again, otherwise the wait would not count down until the clock has caught up.
            if (end != stored) store.lockUntil = end
            remaining = (end - now).coerceAtLeast(0L)
            if (remaining == 0L) break
            delay(minOf(remaining, 1000L))
        }
    }

    Screen(LocalNdot.current, npString(R.string.np_j_title), npString(R.string.np_j_lock_title), npString(R.string.np_j_lock_open_sub)) {
        PinField(npString(R.string.np_j_lock_pin), pin) { pin = it; wrong = false }
        if (remaining > 0L) {
            val seconds = (remaining + 999L) / 1000L
            LockMessage(npString(R.string.np_j_lock_wait, String.format(npLocale(), "%d:%02d", seconds / 60, seconds % 60)), announce = false)
        } else if (wrong) LockMessage(npString(R.string.np_j_lock_wrong))
        LockButton(npString(R.string.np_j_lock_open), enabled = !checking && remaining == 0L && pinValid(pin)) {
            checking = true
            val typed = pin
            // Counted before the check, so closing the app during it does not give a free try.
            val fails = store.fails + 1
            store.fails = fails
            store.lockUntil = System.currentTimeMillis() + pinWaitMillis(fails)
            scope.launch {
                if (withContext(Dispatchers.Default) { pinMatches(typed, storedPin) }) {
                    store.fails = 0
                    store.lockUntil = 0L
                    onUnlocked()
                } else {
                    pin = ""
                    wrong = true
                }
                checking = false
            }
        }
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (store.fingerprint) LockButton(npString(R.string.np_j_lock_fingerprint), NpButtonKind.Quiet) {
                askFingerprint(activity) {
                    store.fails = 0
                    store.lockUntil = 0L
                    onUnlocked()
                }
            }
            LockButton(npString(R.string.np_j_lock_forgot), NpButtonKind.Quiet) { askFingerprint(activity, onReset) }
        }
    }
}

@Composable
private fun PinField(label: String, value: String, onValue: (String) -> Unit) =
    NpTextField(label, value, { typed -> onValue(typed.filter { it in '0'..'9' }.take(16)) },
        keyboardType = KeyboardType.NumberPassword, visualTransformation = PasswordVisualTransformation())

@Composable
private fun LockMessage(text: String, announce: Boolean = true) =
    Text(text, color = Red, fontSize = NpType.Body, modifier = Modifier.padding(top = 10.dp)
        .then(if (announce) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier))

@Composable
private fun ColumnScope.LockButton(label: String, kind: NpButtonKind = NpButtonKind.Primary, enabled: Boolean = true, onClick: () -> Unit) =
    Box(Modifier.align(Alignment.End).padding(top = 14.dp)) { NpDialogButton(onClick, kind, label, enabled) }

/** Fingerprint only, never the phone's own PIN. Does nothing before Android 9. */
internal fun askFingerprint(activity: Activity, onSuccess: () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val prompt = BiometricPrompt.Builder(activity)
        .setTitle(npString(R.string.np_j_title))
        .setNegativeButton(npString(R.string.np_07af7cb30fca), activity.mainExecutor) { _, _ -> }
        .apply { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG) }
        .build()
    prompt.authenticate(CancellationSignal(), activity.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
        override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult?) = onSuccess()

        override fun onAuthenticationError(errorCode: Int, errString: CharSequence?) {
            // Without this "forgot PIN" would do nothing when no finger is enrolled.
            val message = when (errorCode) {
                BiometricPrompt.BIOMETRIC_ERROR_USER_CANCELED, BiometricPrompt.BIOMETRIC_ERROR_CANCELED -> null
                // The system text can name face unlock instead.
                BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS -> npString(R.string.np_j_lock_no_finger)
                else -> errString
            } ?: return
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
        }
    })
}
