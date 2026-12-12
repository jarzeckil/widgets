package com.jarzeckil.widgets.dex

import java.io.File
import java.util.zip.ZipFile
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test

/**
 * Scans this app's own APK, which d8 built from Kotlin with real libraries, the way
 * ClaudeProbe scans Claude's APK. CI sets SELF_APK after assembleDebug; skipped elsewhere.
 */
class SelfApkScanTest {
    @Test
    fun findsLaunchPlanConstantsNextToBellModeInOwnApk() {
        val path = System.getenv("SELF_APK")
        assumeTrue("SELF_APK not set", !path.isNullOrBlank())
        val found = mutableSetOf<String>()
        var dexFiles = 0
        ZipFile(File(path!!)).use { zip ->
            zip.entries().asSequence().filter { it.name.matches(Regex("classes\\d*\\.dex")) }.forEach { entry ->
                dexFiles++
                val dex = DexScanner(zip.getInputStream(entry).use { it.readBytes() })
                found += dex.constStringsInMethodsUsing("BELL_MODE")
            }
        }
        assertTrue("no dex files in $path", dexFiles > 0)
        // ClaudeLaunchPlan.plan() loads BELL_MODE together with these constants.
        assertTrue(found.toString(), found.containsAll(setOf("BELL_MODE", "APP_INTENT", "DEFAULT")))
    }
}
