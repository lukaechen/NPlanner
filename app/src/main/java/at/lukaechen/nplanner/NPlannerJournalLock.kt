package at.lukaechen.nplanner

import android.app.Activity
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.withResumed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun JournalLock(settled: Boolean, onUnlocked: () -> Unit) {
    val context = LocalContext.current
    val store = remember { JournalStore(NPlannerStore.get(context)) }
    val storedPin = remember { store.pin }
    // Leaving the app must drop a passed fingerprint: MainActivity rebuilds this page through journalVisit.
    var resetting by remember { mutableStateOf(false) }
    if (storedPin == null || resetting) PinSetup(store, resetting, onUnlocked)
    else PinEntry(store, storedPin, settled, onUnlocked, onReset = { resetting = true })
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
private fun PinEntry(store: JournalStore, storedPin: String, settled: Boolean, onUnlocked: () -> Unit, onReset: () -> Unit) {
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

    val unlockByFinger = {
        store.fails = 0
        store.lockUntil = 0L
        onUnlocked()
    }
    // Asked once per arrival on the page, not while the pager only builds it next to Today. After "Cancel" the
    // button below stays. withResumed: this page is also rebuilt while the app is being left.
    LaunchedEffect(settled) {
        val owner = activity as? ComponentActivity ?: return@LaunchedEffect
        if (settled && store.fingerprint && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            owner.lifecycle.withResumed { askFingerprint(owner, unlockByFinger, automatic = true) }
    }
    val submit = {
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
        Unit
    }

    Screen(LocalNdot.current, npString(R.string.np_j_title), npString(R.string.np_j_lock_title), npString(R.string.np_j_lock_open_sub)) {
        PinPad(pin, canSubmit = !checking && remaining == 0L && pinValid(pin), onPin = { pin = it; wrong = false }, onSubmit = submit)
        if (remaining > 0L) {
            val seconds = (remaining + 999L) / 1000L
            LockMessage(npString(R.string.np_j_lock_wait, String.format(npLocale(), "%d:%02d", seconds / 60, seconds % 60)), announce = false)
        } else if (wrong) LockMessage(npString(R.string.np_j_lock_wrong))
        if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            if (store.fingerprint) LockButton(npString(R.string.np_j_lock_fingerprint), NpButtonKind.Quiet) {
                askFingerprint(activity, unlockByFinger)
            }
            LockButton(npString(R.string.np_j_lock_forgot), NpButtonKind.Quiet) { askFingerprint(activity, onReset) }
        }
    }
}

/** Own keys instead of the phone's keyboard, so the PIN can be typed as soon as the page is there. */
@Composable
private fun PinPad(pin: String, canSubmit: Boolean, onPin: (String) -> Unit, onSubmit: () -> Unit) {
    val entered = npString(R.string.np_j_lock_entered, pin.length)
    Text("\u25CF ".repeat(pin.length).trim(), color = White, fontSize = NpType.Body, textAlign = TextAlign.Center, maxLines = 1,
        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp).semantics { contentDescription = entered })
    Column(Modifier.fillMaxWidth(), Arrangement.spacedBy(12.dp), Alignment.CenterHorizontally) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { digit -> PinKey(digit.toString()) { if (pin.length < 16) onPin(pin + digit) } }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            PinKey("\u232B", npString(R.string.np_j_lock_erase), pin.isNotEmpty()) { onPin(pin.dropLast(1)) }
            PinKey("0") { if (pin.length < 16) onPin(pin + "0") }
            PinKey("\u2713", npString(R.string.np_j_lock_open), canSubmit, onSubmit)
        }
    }
}

@Composable
private fun PinKey(text: String, description: String = text, enabled: Boolean = true, onClick: () -> Unit) =
    Surface(onClick = npHapticClick(onClick), enabled = enabled, color = Panel, shape = CircleShape,
        modifier = Modifier.size(72.dp).semantics { contentDescription = description }) {
        Box(contentAlignment = Alignment.Center) { Text(text, color = if (enabled) White else Muted, fontSize = 24.sp) }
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
internal fun askFingerprint(activity: Activity, onSuccess: () -> Unit, automatic: Boolean = false) {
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
                // Not on every arrival, e.g. after a restore on a phone without an enrolled finger.
                BiometricPrompt.BIOMETRIC_ERROR_NO_BIOMETRICS -> if (automatic) null else npString(R.string.np_j_lock_no_finger)
                else -> errString
            } ?: return
            Toast.makeText(activity, message, Toast.LENGTH_LONG).show()
        }
    })
}
