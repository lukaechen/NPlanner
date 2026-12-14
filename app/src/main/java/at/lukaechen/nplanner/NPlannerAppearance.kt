package at.lukaechen.nplanner

import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import android.content.Context
import android.content.res.Configuration
import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

internal data class NPlannerPalette(
    val dark: Boolean, val background: Color, val panel: Color, val panel2: Color,
    val foreground: Color, val muted: Color, val accent: Color
)

/** Fixed type scale: every text size in the app is one of these steps. */
internal object NpType {
    val Caption: TextUnit = 11.sp
    val Body: TextUnit = 13.sp
    val BodyLarge: TextUnit = 15.sp
    val Title: TextUnit = 17.sp
    val Headline: TextUnit = 24.sp
    val Display: TextUnit = 38.sp
    /** Only for the large progress count on the Today screen. */
    val Hero: TextUnit = 84.sp
}

/** Three corner radii: small controls, cards, dialogs and sheets. Fully round pills/dots stay round. */
internal object NpRadius {
    val Small: RoundedCornerShape = RoundedCornerShape(12.dp)
    val Medium: RoundedCornerShape = RoundedCornerShape(20.dp)
    val Large: RoundedCornerShape = RoundedCornerShape(28.dp)
}

/** Shared heading row: red dot plus a small uppercase label. */
@Composable
internal fun NpEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    dotColor: Color = NPlannerAppearance.palette.accent,
    color: Color = NPlannerAppearance.palette.muted
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(6.dp).background(dotColor, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(text.uppercase(npLocale()), color = color, fontFamily = FontFamily.Default,
            fontSize = NpType.Caption, letterSpacing = 1.6.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

internal object NPlannerAppearance {
    private lateinit var context: Context
    private val resourceCache = ConcurrentHashMap<String, Resources>()
    private val darkPalette = NPlannerPalette(true, Color(0xFF080808), Color(0xFF191919), Color(0xFF252525),
        Color(0xFFE8E7E2), Color(0xFF929292), Color(0xFFF2554B)) // red ≥4.5:1 on panel and panel2 for small text
    private val lightPalette = NPlannerPalette(false, Color(0xFFF8F8F5), Color(0xFFFFFFFF), Color(0xFFECECE8),
        Color(0xFF171717), Color(0xFF626262), Color(0xFFC42C24))
    var palette by mutableStateOf(darkPalette)
        private set
    var mode by mutableStateOf("auto")
        private set
    var language by mutableStateOf("de")
        private set

    fun initialize(base: Context) {
        context = base.applicationContext
        resourceCache.clear()
        val prefs = context.getSharedPreferences("nplanner-v2", Context.MODE_PRIVATE)
        val dark = (base.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES
        // First launch snapshots the current system appearance. Auto is an explicit live-follow option.
        if (!prefs.contains("appearance_mode_v43")) prefs.edit().putString("appearance_mode_v43", if (dark) "dark" else "light").apply()
        mode = prefs.getString("appearance_mode_v43", "auto").takeIf { it in listOf("auto", "light", "dark") } ?: "auto"
        language = prefs.getString("app_language_v43", null).takeIf { it in listOf("de", "en") }
            ?: if (base.resources.configuration.locales[0].language == "de") "de" else "en"
        applyPalette(if (mode == "auto") dark else mode == "dark")
    }
    /** Widgets can run before the app was opened in this process. */
    fun ensureInitialized(base: Context) { if (!::context.isInitialized) initialize(base) }
    fun applyPalette(dark: Boolean) {
        val next = if (dark) darkPalette else lightPalette
        if (palette != next) palette = next
    }
    suspend fun animatePalette(dark: Boolean) {
        val from = palette
        val to = if (dark) darkPalette else lightPalette
        if (from == to) return
        androidx.compose.animation.core.Animatable(0f).animateTo(
            1f, androidx.compose.animation.core.tween(320)
        ) {
            fun blend(a: Color, b: Color) = androidx.compose.ui.graphics.lerp(a, b, value)
            palette = NPlannerPalette(dark,
                blend(from.background, to.background), blend(from.panel, to.panel),
                blend(from.panel2, to.panel2), blend(from.foreground, to.foreground),
                blend(from.muted, to.muted), blend(from.accent, to.accent))
        }
        palette = to
    }
    fun updateMode(value: String) {
        if (value !in listOf("auto", "light", "dark")) return
        context.getSharedPreferences("nplanner-v2", Context.MODE_PRIVATE).edit().putString("appearance_mode_v43", value).apply()
        mode = value
    }
    fun updateLanguage(value: String) {
        if (value !in listOf("de", "en")) return
        context.getSharedPreferences("nplanner-v2", Context.MODE_PRIVATE).edit().putString("app_language_v43", value).apply()
        language = value
    }
    fun resources(): Resources {
        val tag = language
        return resourceCache.getOrPut(tag) {
            context.createConfigurationContext(Configuration(context.resources.configuration).apply {
                setLocale(Locale.forLanguageTag(tag))
            }).resources
        }
    }
}

// Snapshot-backed language is intentionally readable outside composables (Toast, exports and summaries).
internal fun npString(@StringRes id: Int, vararg args: Any?): String =
    if (args.isEmpty()) NPlannerAppearance.resources().getString(id)
    else NPlannerAppearance.resources().getString(id, *args)

internal fun npLocale(): Locale = Locale.forLanguageTag(NPlannerAppearance.language)

internal fun npNeutral(argb: Long): Color {
    if (NPlannerAppearance.palette.dark) return Color(argb)
    val a = argb and 0xFF000000L
    val shade = (argb and 0xFFL).toInt()
    val inverted = (255 - shade).coerceIn(20, 244).toLong()
    return Color(a or (inverted shl 16) or (inverted shl 8) or inverted)
}

/** Same neutral, rounded selection surfaces as the existing heading/progress settings. */
@Composable
private fun AppearanceChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = NPlannerAppearance.palette
    Surface(
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick),
        color = if (selected) palette.foreground else palette.panel2,
        contentColor = if (selected) palette.background else palette.foreground,
        shape = NpRadius.Small,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp
    ) {
        Box(
            Modifier.heightIn(min = 48.dp).padding(horizontal = 8.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = if (selected) palette.background else palette.foreground,
                fontFamily = FontFamily.Default,
                fontSize = NpType.Body,
                fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun NPlannerColorModeSettings() {
    val palette = NPlannerAppearance.palette
    Surface(
        color = palette.panel,
        shape = NpRadius.Medium,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(npString(R.string.np_bb7394e2373e), color = palette.foreground,
                fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = NpType.BodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(npString(R.string.np_dfd8aad6150a), color = palette.muted,
                fontFamily = FontFamily.Default, fontSize = NpType.Caption, lineHeight = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "light" to npString(R.string.np_ed10fe113de1),
                    "dark" to npString(R.string.np_ec4616f89869),
                    "auto" to npString(R.string.np_c614ba7c453c)
                ).forEach { (value, label) ->
                    val selected = NPlannerAppearance.mode == value
                    AppearanceChoice(label, selected, Modifier.weight(1f),
                        onClick = if (selected) { {} } else npHapticClick { NPlannerAppearance.updateMode(value) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun NPlannerLanguageSettings() {
    val palette = NPlannerAppearance.palette
    Surface(
        color = palette.panel,
        shape = NpRadius.Medium,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text(npString(R.string.np_b28f6f150a0f), color = palette.foreground,
                fontFamily = FontFamily.Default, fontWeight = FontWeight.Medium, fontSize = NpType.BodyLarge)
            Spacer(Modifier.height(4.dp))
            Text(npString(R.string.np_834bc9df07a7), color = palette.muted,
                fontFamily = FontFamily.Default, fontSize = NpType.Caption, lineHeight = 16.sp)
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth().selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "de" to npString(R.string.np_a6a7709266d3),
                    "en" to npString(R.string.np_649df08a448e)
                ).forEach { (value, label) ->
                    val selected = NPlannerAppearance.language == value
                    AppearanceChoice(label, selected, Modifier.weight(1f),
                        onClick = if (selected) { {} } else npHapticClick { NPlannerAppearance.updateLanguage(value) }
                    )
                }
            }
        }
    }
}
