package com.jarzeckil.widgets.claude

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.MediaStore

/** Turns a [LaunchTarget] into an Intent and decides which target of a plan to use. */
object ClaudeLauncher {

    /** The Intent for [target], or `null` for targets that need an activity flow ([LaunchTarget.CameraShare]). */
    fun intentFor(context: Context, target: LaunchTarget, info: ClaudeInfo? = null): Intent? = when (target) {
        is LaunchTarget.ChatMode -> Intent()
            .apply {
                // Third-party apps that start voice mode this way send no action at all.
                if (info?.intentNames?.contains(ClaudeLaunchPlan.ACTION_START_CHAT) == true) {
                    action = ClaudeLaunchPlan.ACTION_START_CHAT
                }
            }
            .setComponent(ComponentName(ClaudeLaunchPlan.PACKAGE, ClaudeLaunchPlan.MAIN_ACTIVITY))
            .putExtra(ClaudeLaunchPlan.EXTRA_START_CHAT_MODE, target.mode)
            .apply {
                target.voiceEntrySource?.let { putExtra(ClaudeLaunchPlan.EXTRA_VOICE_ENTRY_SOURCE, it) }
            }
            // CLEAR_TASK: apps that drive Claude this way report it is needed to get a fresh chat.
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        is LaunchTarget.Link -> Intent(Intent.ACTION_VIEW, Uri.parse(target.uri))
            .setPackage(ClaudeLaunchPlan.PACKAGE)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        LaunchTarget.OpenApp -> context.packageManager.getLaunchIntentForPackage(ClaudeLaunchPlan.PACKAGE)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        LaunchTarget.CameraShare -> null
    }

    /** Whether Android can start [target] right now. */
    fun canStart(context: Context, target: LaunchTarget, info: ClaudeInfo? = null): Boolean {
        val pm = context.packageManager
        if (target == LaunchTarget.CameraShare) {
            return isInstalled(context) &&
                pm.resolveActivity(Intent(MediaStore.ACTION_IMAGE_CAPTURE), 0) != null
        }
        val intent = intentFor(context, target, info) ?: return false
        return pm.resolveActivity(intent, 0) != null
    }

    /** First target of [plan] that Android can start, or `null` when Claude is missing. */
    fun choose(context: Context, plan: List<LaunchTarget>, info: ClaudeInfo? = null): LaunchTarget? =
        plan.firstOrNull { canStart(context, it, info) }

    fun isInstalled(context: Context): Boolean = try {
        context.packageManager.getPackageInfo(ClaudeLaunchPlan.PACKAGE, 0)
        true
    } catch (_: PackageManager.NameNotFoundException) {
        false
    }

    fun storeIntent(): Intent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("https://play.google.com/store/apps/details?id=${ClaudeLaunchPlan.PACKAGE}"),
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

    /** Short human-readable description for the diagnostics screen. */
    fun describe(target: LaunchTarget?): String = when (target) {
        is LaunchTarget.ChatMode -> "Claude start mode ${target.mode}"
        is LaunchTarget.Link -> "Link ${target.uri}"
        LaunchTarget.CameraShare -> "System camera, then share photo to Claude"
        LaunchTarget.OpenApp -> "Opens Claude (no specific route found)"
        null -> "Claude is not installed"
    }
}
