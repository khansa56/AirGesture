package com.example.airgesture.voice

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import com.example.airgesture.service.AirAccessibilityService

class CommandExecutor(private val context: Context) {

    private val handler = Handler(Looper.getMainLooper())

    private val packages = mapOf(
        "youtube" to "com.google.android.youtube",
        "whatsapp" to "com.whatsapp",
        "instagram" to "com.instagram.android",
        "chrome" to "com.android.chrome",
    )

    /** Runs the command, shows a short message on the screen, and returns that message. */
    fun execute(command: Command): String {
        val result = run(command)
        show(result)
        return result
    }

    private fun show(text: String) {
        handler.post {
            Toast.makeText(context.applicationContext, text, Toast.LENGTH_SHORT).show()
        }
    }

    private fun run(command: Command): String {
        val svc = AirAccessibilityService.instance
        val dm = context.resources.displayMetrics
        val w = dm.widthPixels.toFloat()
        val h = dm.heightPixels.toFloat()

        return when (command) {
            Command.VolumeUp -> adjustVolume(AudioManager.ADJUST_RAISE, "Volume up")
            Command.VolumeDown -> adjustVolume(AudioManager.ADJUST_LOWER, "Volume down")
            Command.PlayPause -> playPause()

            is Command.OpenApp -> openApp(command.app, svc)
            Command.Unknown -> "Sorry, I did not understand that"

            else -> {
                if (svc == null) {
                    "Please enable Accessibility first"
                } else when (command) {
                    Command.Back -> { svc.goBack(); "Going back" }
                    Command.Home -> { svc.goHome(); "Going home" }
                    Command.Recents -> { svc.openRecents(); "Recent apps" }
                    Command.Notifications -> { svc.openNotifications(); "Notifications" }

                    // A long swipe, so TikTok, Reels and Shorts change video
                    Command.NextVideo -> {
                        svc.swipe(w * 0.5f, h * 0.82f, w * 0.5f, h * 0.18f, 320)
                        "Next video"
                    }
                    Command.PreviousVideo -> {
                        svc.swipe(w * 0.5f, h * 0.18f, w * 0.5f, h * 0.82f, 320)
                        "Previous video"
                    }

                    // A long scroll for feeds and pages
                    Command.ScrollDown -> {
                        svc.swipe(w * 0.5f, h * 0.80f, w * 0.5f, h * 0.25f, 300)
                        "Scrolling down"
                    }
                    Command.ScrollUp -> {
                        svc.swipe(w * 0.5f, h * 0.25f, w * 0.5f, h * 0.80f, 300)
                        "Scrolling up"
                    }

                    is Command.Swipe -> {
                        swipeDirection(svc, command.direction, w, h, fast = false)
                        "Swipe ${command.direction.name.lowercase()}"
                    }
                    is Command.GameMove -> {
                        swipeDirection(svc, command.direction, w, h, fast = true)
                        command.direction.name.lowercase()
                    }
                    Command.Screenshot -> {
                        if (Build.VERSION.SDK_INT >= 28) {
                            svc.performGlobalAction(AccessibilityService.GLOBAL_ACTION_TAKE_SCREENSHOT)
                            "Taking screenshot"
                        } else {
                            "Screenshot needs Android 9 or newer"
                        }
                    }
                    is Command.Click -> {
                        val name = command.labels.first()
                        if (svc.clickByLabel(command.labels)) "Clicked $name"
                        else "Could not find $name on the screen"
                    }
                    Command.Send -> {
                        if (svc.clickByLabel(listOf("Send"))) "Sent"
                        else "Could not find the Send button"
                    }
                    else -> "Not supported"
                }
            }
        }
    }

    /**
     * Finger moves in the given direction. "fast" is used for games:
     * a short, quick swipe so the game reacts at once.
     */
    private fun swipeDirection(
        svc: AirAccessibilityService,
        direction: Direction,
        w: Float,
        h: Float,
        fast: Boolean,
    ) {
        val duration = if (fast) 120L else 250L
        when (direction) {
            Direction.LEFT -> svc.swipe(w * 0.8f, h * 0.5f, w * 0.2f, h * 0.5f, duration)
            Direction.RIGHT -> svc.swipe(w * 0.2f, h * 0.5f, w * 0.8f, h * 0.5f, duration)
            Direction.UP -> svc.swipe(w * 0.5f, h * 0.70f, w * 0.5f, h * 0.30f, duration)
            Direction.DOWN -> svc.swipe(w * 0.5f, h * 0.30f, w * 0.5f, h * 0.70f, duration)
        }
    }

    /** Opens a WhatsApp chat with the message already typed. It does not send it. */
    fun openWhatsAppChat(number: String, message: String): String {
        val digits = CommandParser.toWhatsAppNumber(number)
        val uri = Uri.parse("https://wa.me/$digits?text=" + Uri.encode(message))
        val intent = Intent(Intent.ACTION_VIEW, uri)
            .setPackage("com.whatsapp")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        val ctx: Context = AirAccessibilityService.instance ?: context
        return try {
            ctx.startActivity(intent)
            "Chat is ready. Say send to confirm"
        } catch (e: Exception) {
            "Could not open WhatsApp"
        }
    }

    private fun adjustVolume(direction: Int, message: String): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
        return message
    }

    private fun playPause(): String {
        val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE))
        return "Play or pause"
    }

    private fun openApp(app: String, svc: AirAccessibilityService?): String {
        val ctx: Context = svc ?: context
        val display = app.split(" ").joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } }

        val intent: Intent? = when (app) {
            "camera" -> Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA)
            "settings" -> Intent(Settings.ACTION_SETTINGS)
            "phone" -> Intent(Intent.ACTION_DIAL)
            "gallery" -> Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)
            else -> {
                val known = packages[app]?.let { ctx.packageManager.getLaunchIntentForPackage(it) }
                known ?: findAppByName(ctx, app)
            }
        }
        if (intent == null) return "I could not find an app named $display"
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            ctx.startActivity(intent)
            "Opening $display"
        } catch (e: Exception) {
            "Could not open $display"
        }
    }

    private fun simplify(text: String) = text.lowercase().filter { it.isLetterOrDigit() }

    /** Looks through the installed apps for one whose name matches what was said. */
    private fun findAppByName(ctx: Context, spoken: String): Intent? {
        val wanted = simplify(spoken)
        if (wanted.isEmpty()) return null

        val pm = ctx.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(launcher, 0)

        var best: Pair<Int, String>? = null
        for (info in apps) {
            val label = simplify(info.loadLabel(pm).toString())
            if (label.isEmpty()) continue
            val score = when {
                label == wanted -> 4
                label.startsWith(wanted) || wanted.startsWith(label) -> 3
                label.contains(wanted) || (label.length >= 4 && wanted.contains(label)) -> 2
                else -> {
                    // Fall back to the first word, e.g. "subway" from "subway surfers"
                    val first = simplify(spoken.trim().split(" ").first())
                    if (first.length >= 4 && label.contains(first)) 1 else 0
                }
            }
            if (score > 0 && (best == null || score > best.first)) {
                best = score to info.activityInfo.packageName
            }
        }
        return best?.let { pm.getLaunchIntentForPackage(it.second) }
    }
}