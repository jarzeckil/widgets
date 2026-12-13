package com.jarzeckil.widgets.claude

import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.content.edit
import com.jarzeckil.widgets.dex.DexScanner
import java.util.zip.ZipFile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** What [ClaudeProbe] learned from the installed Claude app. */
data class ClaudeInfo(
    val installed: Boolean,
    val versionName: String?,
    /** `START_CHAT_MODE` values found in Claude's code, e.g. `DEFAULT`, `BELL_MODE`. */
    val modes: Set<String>,
    /** Intent action and extra names Claude defines (`com.anthropic.claude.intent.*`), for diagnostics. */
    val intentNames: Set<String>,
) {
    companion object {
        val NOT_INSTALLED = ClaudeInfo(false, null, emptySet(), emptySet())
    }
}

/**
 * Reads the installed Claude APK (any app may read another app's APK file) and extracts the
 * chat start modes its code knows about. The scan takes a few seconds on a large APK, so the
 * result is cached per Claude version.
 */
object ClaudeProbe {
    private const val TAG = "ClaudeProbe"
    private const val PREFS = "claude_probe"
    private const val KEY_STAMP = "stamp"
    private const val KEY_VERSION = "version"
    private const val KEY_MODES = "modes"
    private const val KEY_INTENT_NAMES = "intent_names"
    private val mutex = Mutex()

    /** Cached result, or `null` when Claude changed (or was never scanned) since the last scan. */
    fun cached(context: Context): ClaudeInfo? {
        val stamp = installStamp(context) ?: return ClaudeInfo.NOT_INSTALLED
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (prefs.getString(KEY_STAMP, null) != stamp) return null
        return ClaudeInfo(
            installed = true,
            versionName = prefs.getString(KEY_VERSION, null),
            modes = prefs.getStringSet(KEY_MODES, emptySet()).orEmpty(),
            intentNames = prefs.getStringSet(KEY_INTENT_NAMES, emptySet()).orEmpty(),
        )
    }

    /** Cached result, scanning the APK first when needed. */
    suspend fun get(context: Context): ClaudeInfo = cached(context) ?: mutex.withLock {
        cached(context) ?: withContext(Dispatchers.IO) { scan(context) }
    }

    private fun installStamp(context: Context): String? = try {
        val info = context.packageManager.getPackageInfo(ClaudeLaunchPlan.PACKAGE, 0)
        "${info.longVersionCode}:${info.lastUpdateTime}"
    } catch (_: PackageManager.NameNotFoundException) {
        null
    }

    private fun scan(context: Context): ClaudeInfo {
        val packageInfo = try {
            context.packageManager.getPackageInfo(ClaudeLaunchPlan.PACKAGE, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            return ClaudeInfo.NOT_INSTALLED
        }
        val appInfo = packageInfo.applicationInfo ?: return ClaudeInfo.NOT_INSTALLED
        val modes = mutableSetOf<String>()
        val intentNames = mutableSetOf<String>()
        val apks = listOfNotNull(appInfo.sourceDir) + appInfo.splitSourceDirs.orEmpty()
        try {
            for (apk in apks) {
                ZipFile(apk).use { zip ->
                    zip.entries().asSequence()
                        .filter { it.name.matches(DEX_ENTRY) }
                        .forEach { entry ->
                            val bytes = zip.getInputStream(entry).use { it.readBytes() }
                            val dex = DexScanner(bytes)
                            modes += dex.constStringsInMethodsUsing(ClaudeLaunchPlan.MODE_VOICE)
                            modes += dex.constStringsInMethodsUsing(ClaudeLaunchPlan.EXTRA_START_CHAT_MODE)
                            intentNames += dex.stringsWithPrefix("com.anthropic.claude.intent.")
                        }
                }
            }
        } catch (e: Exception) {
            // A failed scan must never break the widget: the launch plans have fallbacks.
            Log.w(TAG, "Could not scan Claude APK", e)
        }
        val info = ClaudeInfo(
            installed = true,
            versionName = packageInfo.versionName,
            modes = ClaudeLaunchPlan.modeLikeConstants(modes),
            intentNames = intentNames,
        )
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit {
            putString(KEY_STAMP, "${packageInfo.longVersionCode}:${packageInfo.lastUpdateTime}")
            putString(KEY_VERSION, info.versionName)
            putStringSet(KEY_MODES, info.modes)
            putStringSet(KEY_INTENT_NAMES, info.intentNames)
        }
        return info
    }

    private val DEX_ENTRY = Regex("classes\\d*\\.dex")
}
