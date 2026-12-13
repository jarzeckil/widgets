package com.jarzeckil.widgets.claude

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import androidx.lifecycle.lifecycleScope
import com.jarzeckil.widgets.R
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Invisible trampoline started by widget buttons. Deciding at tap time (instead of baking an
 * Intent into the widget) lets the launch plan follow Claude updates and fall back cleanly.
 */
class ClaudeLaunchActivity : ComponentActivity() {
    private var photoUri: Uri? = null

    private val takePicture = registerForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        val uri = photoUri
        if (saved && uri != null) sharePhoto(uri)
        finish()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        photoUri = savedInstanceState?.getString(STATE_PHOTO)?.let(Uri::parse)
        if (savedInstanceState != null) {
            // Recreated while the camera was open: its result arrives through takePicture.
            if (photoUri == null) finish()
            return
        }

        val action = intent.getStringExtra(EXTRA_ACTION)
            ?.let { name -> ClaudeAction.entries.firstOrNull { it.name == name } }
            ?: ClaudeAction.NEW_CHAT
        if (!ClaudeLauncher.isInstalled(this)) {
            Toast.makeText(this, R.string.claude_not_installed, Toast.LENGTH_LONG).show()
            startSafely(ClaudeLauncher.storeIntent())
            finish()
            return
        }
        lifecycleScope.launch {
            // Scans the Claude APK only on the first tap after Claude changed; cached afterwards.
            val claudeChanged = ClaudeProbe.cached(this@ClaudeLaunchActivity) == null
            val info = ClaudeProbe.get(this@ClaudeLaunchActivity)
            if (claudeChanged) {
                // Claude was updated: redraw widgets so they pick up its current logo.
                val app = applicationContext
                CoroutineScope(Dispatchers.Default).launch { ClaudeWidget.refresh(app) }
            }
            launch(ClaudeLaunchPlan.plan(action, info.modes), info)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        photoUri?.let { outState.putString(STATE_PHOTO, it.toString()) }
    }

    private fun launch(plan: List<LaunchTarget>, info: ClaudeInfo) {
        for (target in plan) {
            if (!ClaudeLauncher.canStart(this, target, info)) continue
            if (target == LaunchTarget.CameraShare) {
                startCamera()
                return // finish() runs after the camera returns.
            }
            val intent = ClaudeLauncher.intentFor(this, target, info) ?: continue
            if (startSafely(intent)) break
        }
        finish()
    }

    private fun startCamera() {
        val dir = File(cacheDir, "camera").apply { mkdirs() }
        dir.listFiles()?.forEach { it.delete() } // Keep only the photo being taken.
        val file = File(dir, "claude-${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(this, "$packageName.files", file)
        photoUri = uri
        try {
            takePicture.launch(uri)
        } catch (_: ActivityNotFoundException) {
            finish()
        }
    }

    private fun sharePhoto(uri: Uri) {
        val share = Intent(Intent.ACTION_SEND)
            .setPackage(ClaudeLaunchPlan.PACKAGE)
            .setType("image/jpeg")
            .putExtra(Intent.EXTRA_STREAM, uri)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        share.clipData = ClipData.newRawUri(null, uri)
        if (!startSafely(share)) {
            ClaudeLauncher.intentFor(this, LaunchTarget.OpenApp)?.let(::startSafely)
        }
    }

    /** Starts [intent]; `false` when Android refuses (missing or non-exported target). */
    private fun startSafely(intent: Intent): Boolean = try {
        startActivity(intent)
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }

    companion object {
        const val EXTRA_ACTION = "com.jarzeckil.widgets.extra.CLAUDE_ACTION"
        private const val STATE_PHOTO = "photo_uri"

        fun intent(context: Context, action: ClaudeAction): Intent =
            Intent(context, ClaudeLaunchActivity::class.java)
                .setAction(Intent.ACTION_VIEW)
                // A distinct data URI per action keeps the widget's PendingIntents apart.
                .setData(Uri.parse("widgets://claude/${action.name.lowercase()}"))
                .putExtra(EXTRA_ACTION, action.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION)
    }
}
