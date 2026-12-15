package com.example.airgesture.voice

enum class Direction { LEFT, RIGHT, UP, DOWN }

sealed class Command {
    object Back : Command()
    object Home : Command()
    object Recents : Command()
    object Notifications : Command()
    object ScrollDown : Command()
    object ScrollUp : Command()
    object NextVideo : Command()
    object PreviousVideo : Command()
    object VolumeUp : Command()
    object VolumeDown : Command()
    object PlayPause : Command()
    object Screenshot : Command()
    object StartMessage : Command()
    object Send : Command()
    object Cancel : Command()
    object GameModeOn : Command()
    object GameModeOff : Command()

    /** "swipe left", "swipe up"... works anywhere. */
    data class Swipe(val direction: Direction) : Command()

    /** "left", "right", "jump", "roll". Only runs while game mode is on. */
    data class GameMove(val direction: Direction) : Command()

    data class Click(val labels: List<String>) : Command()
    data class OpenApp(val app: String) : Command()
    object Unknown : Command()
}

object CommandParser {

    /** Names people say, mapped to one standard name. Anything else is searched by name. */
    private val apps = mapOf(
        "youtube" to listOf("youtube", "یوٹیوب"),
        "whatsapp" to listOf("whatsapp", "whats app", "واٹس ایپ", "واٹس اپ"),
        "instagram" to listOf("instagram", "insta", "انسٹاگرام"),
        "tiktok" to listOf("tiktok", "tik tok", "ٹک ٹاک"),
        "subway surfers" to listOf("subway surfers", "subway surfer", "subway", "سب وے"),
        "chrome" to listOf("chrome", "browser", "کروم"),
        "camera" to listOf("camera", "کیمرہ", "کیمرا"),
        "settings" to listOf("settings", "setting", "سیٹنگ", "سیٹنگز"),
        "gallery" to listOf("gallery", "photos", "گیلری"),
        "phone" to listOf("dialer", "phone app", "فون"),
    )

    private val clickRegex = Regex("^(click|tap|press)\\s+(on\\s+)?(.+)$")
    private val openRegex = Regex("^(open|launch|start)\\s+(the\\s+)?(.+)$")

    private val digitWords = mapOf(
        "zero" to "0", "oh" to "0", "one" to "1", "two" to "2", "three" to "3",
        "four" to "4", "five" to "5", "six" to "6", "seven" to "7",
        "eight" to "8", "nine" to "9",
    )

    private fun has(text: String, vararg words: String) = words.any { text.contains(it) }

    private fun standardName(name: String): String {
        val n = name.trim()
        for ((standard, keys) in apps) {
            if (keys.any { n.contains(it) }) return standard
        }
        return n
    }

    fun parse(raw: String): Command {
        val t = raw.lowercase().trim().trimEnd('.', '!', '?')
        if (t.isEmpty()) return Command.Unknown

        if (has(t, "cancel", "never mind", "nevermind", "منسوخ")) return Command.Cancel

        // "click Updates", "tap Home", "press Create"
        clickRegex.matchEntire(t)?.let { match ->
            val label = match.groupValues[3].trim()
            if (label.isNotEmpty()) return Command.Click(listOf(label))
        }

        // Game mode (before "start ..." is read as opening an app)
        if (has(t, "stop game", "exit game", "game mode off", "end game", "game over")) {
            return Command.GameModeOff
        }
        if (has(t, "game mode", "start game", "play game")) return Command.GameModeOn

        // Messaging
        if (has(
                t, "send message", "send a message", "whatsapp message",
                "message on whatsapp", "send whatsapp", "میسج بھیجو", "پیغام بھیجو",
            )
        ) return Command.StartMessage

        if (t in listOf("send", "send it", "send now", "bhejo", "بھیجو", "بھیج دو")) {
            return Command.Send
        }

        // Next and previous video. These come before "back" so that
        // "back video" is not read as "go back".
        if (has(
                t, "next video", "next vid", "next reel", "next short", "next one",
                "agli video", "اگلی ویڈیو",
            ) || t == "next"
        ) return Command.NextVideo

        if (has(
                t, "previous video", "previous vid", "previous reel", "previous short",
                "previous one", "last video", "back video", "video back",
                "pichli video", "پچھلی ویڈیو",
            ) || t == "previous"
        ) return Command.PreviousVideo

        // Volume first, so "volume up" is not read as "scroll up"
        if (has(t, "volume up", "louder", "increase volume", "awaz barhao", "آواز بڑھاؤ", "آواز بڑھا", "آواز زیادہ")) {
            return Command.VolumeUp
        }
        if (has(t, "volume down", "quieter", "decrease volume", "awaz kam", "آواز کم")) {
            return Command.VolumeDown
        }

        if (has(t, "screenshot", "screen shot", "اسکرین شاٹ")) return Command.Screenshot
        if (has(t, "notification", "نوٹیفکیشن")) return Command.Notifications
        if (has(t, "recent", "recents", "ریسنٹ")) return Command.Recents

        // "open <any app>"
        openRegex.matchEntire(t)?.let { match ->
            val name = match.groupValues[3].trim()
            if (name.isNotEmpty()) return Command.OpenApp(standardName(name))
        }
        // Urdu style: "<app> kholo"
        if (has(t, "kholo", "کھولو", "کھول")) {
            val name = t.replace("kholo", "").replace("کھولو", "").replace("کھول", "").trim()
            if (name.isNotEmpty()) return Command.OpenApp(standardName(name))
        }

        // Tabs inside WhatsApp and Instagram
        if (has(t, "home tab", "instagram home")) return Command.Click(listOf("Home"))
        if (has(t, "status", "updates")) return Command.Click(listOf("Updates", "Status"))
        if (has(t, "story", "stories")) {
            return Command.Click(listOf("Your story", "Add to story", "Create"))
        }

        // Swipes that work in any app
        if (has(t, "swipe left")) return Command.Swipe(Direction.LEFT)
        if (has(t, "swipe right")) return Command.Swipe(Direction.RIGHT)
        if (has(t, "swipe up")) return Command.Swipe(Direction.UP)
        if (has(t, "swipe down")) return Command.Swipe(Direction.DOWN)

        if (has(t, "go back", "back", "wapas", "واپس", "پیچھے")) return Command.Back
        if (has(t, "go home", "home screen", "home", "ہوم")) return Command.Home

        if (has(t, "scroll down", "down", "neeche", "نیچے")) return Command.ScrollDown
        if (has(t, "scroll up", "up", "upar", "اوپر")) return Command.ScrollUp

        if (has(t, "pause", "play", "resume", "stop video", "روکو", "چلاؤ", "پاز", "پلے")) {
            return Command.PlayPause
        }

        // Single words for games (only used while game mode is on)
        when (t) {
            "left", "go left" -> return Command.GameMove(Direction.LEFT)
            "right", "go right" -> return Command.GameMove(Direction.RIGHT)
            "jump", "go up" -> return Command.GameMove(Direction.UP)
            "roll", "slide", "duck" -> return Command.GameMove(Direction.DOWN)
        }

        // Allow just the app name too, e.g. "YouTube"
        for ((name, keys) in apps) {
            if (keys.any { t == it }) return Command.OpenApp(name)
        }

        return Command.Unknown
    }

    /** Turns "0300 123 4567" or "zero three zero zero..." into digits only. */
    fun extractNumber(raw: String): String {
        var t = raw.lowercase()
        digitWords.forEach { (word, digit) -> t = t.replace(Regex("\\b$word\\b"), digit) }
        val plus = if (t.trim().startsWith("+")) "+" else ""
        return plus + t.filter { it.isDigit() }
    }

    /** Pakistan default: 0300... becomes 92300... for WhatsApp links. */
    fun toWhatsAppNumber(number: String): String {
        var n = number.removePrefix("+")
        if (n.startsWith("00")) n = n.removePrefix("00")
        if (n.startsWith("0")) n = "92" + n.removePrefix("0")
        return n
    }
}