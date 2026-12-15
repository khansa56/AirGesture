package com.example.airgesture.voice

import android.content.Context

/**
 * Decides what to do with each thing the user says.
 * It handles the multi-step "send a WhatsApp message" conversation,
 * game mode, and passes every other command to CommandExecutor.
 */
class VoiceAssistant(private val context: Context) {

    private enum class State { IDLE, WAIT_RECIPIENT, WAIT_CHOICE, WAIT_MESSAGE, WAIT_SEND }

    private val executor = CommandExecutor(context)
    private var state = State.IDLE
    private var number = ""
    private var options: List<ContactMatch> = emptyList()

    /** True while game mode is on: left, right, jump and roll work. */
    var gameMode = false
        private set

    val isBusy: Boolean
        get() = state != State.IDLE

    fun handle(text: String): String {
        val command = CommandParser.parse(text)

        // Game mode: quick moves only
        if (gameMode && state == State.IDLE) {
            return when (command) {
                Command.GameModeOff -> {
                    gameMode = false
                    "Game mode off"
                }
                is Command.GameMove -> executor.execute(command)
                Command.Home, Command.Back -> executor.execute(command)
                else -> "Game mode is on. Say left, right, jump or roll"
            }
        }

        return when (state) {
            State.WAIT_RECIPIENT -> {
                if (command == Command.Cancel) return cancel()
                resolveRecipient(text)
            }

            State.WAIT_CHOICE -> {
                if (command == Command.Cancel) return cancel()
                val lower = text.lowercase()
                val index = when {
                    lower.contains("first") || lower.contains("one") || lower.contains("1") -> 0
                    lower.contains("second") || lower.contains("two") || lower.contains("2") -> 1
                    lower.contains("third") || lower.contains("three") || lower.contains("3") -> 2
                    else -> options.indexOfFirst { lower.contains(it.name.lowercase()) }
                }
                if (index in options.indices) {
                    number = options[index].number
                    state = State.WAIT_MESSAGE
                    "Messaging ${options[index].name}. What is your message?"
                } else {
                    "Please say first, second, or the name. Or say cancel"
                }
            }

            State.WAIT_MESSAGE -> {
                if (command == Command.Cancel) return cancel()
                val reply = executor.openWhatsAppChat(number, text.trim())
                if (reply.startsWith("Could not")) {
                    reset()
                    reply
                } else {
                    state = State.WAIT_SEND
                    reply
                }
            }

            State.WAIT_SEND -> when (command) {
                Command.Send -> {
                    val result = executor.execute(Command.Send)
                    reset()
                    if (result == "Sent") "Message sent" else result
                }
                Command.Cancel -> cancel()
                Command.Unknown -> "Say send to send the message, or cancel"
                else -> {
                    reset()
                    executor.execute(command)
                }
            }

            State.IDLE -> when (command) {
                Command.StartMessage -> {
                    state = State.WAIT_RECIPIENT
                    "Who do you want to message? Say a name or a number"
                }
                Command.GameModeOn -> {
                    gameMode = true
                    "Game mode on. Open your game, then say left, right, jump or roll"
                }
                Command.GameModeOff -> "Game mode is already off"
                is Command.GameMove -> "Say game mode first, to use left, right, jump or roll"
                else -> executor.execute(command)
            }
        }
    }

    private fun resolveRecipient(text: String): String {
        // 1. Did the user say a phone number?
        val digits = CommandParser.extractNumber(text)
        if (digits.filter { it.isDigit() }.length >= 10) {
            number = digits
            state = State.WAIT_MESSAGE
            return "What is your message?"
        }

        // 2. Otherwise treat it as a contact name
        if (!ContactLookup.hasPermission(context)) {
            return "Contacts permission is needed to message by name. " +
                    "Please allow it in the Voice screen, or say a number"
        }
        val matches = ContactLookup.find(context, text)
        return when {
            matches.isEmpty() ->
                "I could not find a contact named $text. Say the name again, a number, or cancel"
            matches.size == 1 -> {
                number = matches[0].number
                state = State.WAIT_MESSAGE
                "Messaging ${matches[0].name}. What is your message?"
            }
            else -> {
                options = matches
                state = State.WAIT_CHOICE
                "I found " + matches.mapIndexed { i, m -> "${i + 1}, ${m.name}" }.joinToString(". ") +
                        ". Which one?"
            }
        }
    }

    fun cancel(): String {
        reset()
        return "Cancelled"
    }

    private fun reset() {
        state = State.IDLE
        number = ""
        options = emptyList()
    }
}