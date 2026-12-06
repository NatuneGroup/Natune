/*
 * Room chat and wire markers adapted from Natune and ArchiveTune, GPL-3.0.
 */

package com.metrolist.shared.listentogether

import com.metrolist.shared.listentogether.network.IncomingChatPayload
import com.metrolist.shared.listentogether.network.MAX_CHAT_WIRE_LENGTH
import com.metrolist.shared.listentogether.network.RoomState
import com.metrolist.shared.listentogether.network.TrackInfo
import com.metrolist.shared.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okio.ByteString.Companion.encodeUtf8
import kotlin.io.encoding.Base64

internal const val CHAT_TEXT_LIMIT = 2_000

@Serializable
data class RoomChatReply(
    val username: String,
    val message: String,
)

@Serializable
data class RoomChatMessage(
    val userId: String,
    val username: String,
    val timestamp: Long,
    val text: String,
    val reply: RoomChatReply? = null,
    val song: TrackInfo? = null,
    val reactions: Map<String, Set<String>> = emptyMap(),
    val pinnedAt: Long = 0,
    val edited: Boolean = false,
    val deleted: Boolean = false,
    val hidden: Boolean = false,
)

internal val RoomChatMessage.key: String get() = "$userId:$timestamp"

@Serializable
internal data class RoomChatControl(
    val action: String,
    @SerialName("target_timestamp") val targetTimestamp: Long? = null,
    @SerialName("target_user_id") val targetUserId: String? = null,
    val emoji: String? = null,
    val text: String? = null,
)

internal object RoomChatWire {
    private const val CONTROL = "\u200B[LTC:"
    private const val REPLY = "\u200B[RPLY:"
    private const val SONG = "\u200B[LTS:"
    private const val AVATAR = "\u200B[LTA:"
    private const val SUFFIX = "]\u200B"
    private val json = Json { ignoreUnknownKeys = true }

    fun encodeControl(control: RoomChatControl): String = wrap(CONTROL, json.encodeToString(control))

    fun decodeControl(message: String): RoomChatControl? =
        open(message, CONTROL)?.let { (body, rest) ->
            if (rest.isEmpty()) runCatching { json.decodeFromString<RoomChatControl>(body) }.getOrNull() else null
        }

    fun encodeMessage(
        text: String,
        reply: RoomChatReply?,
        song: TrackInfo?,
    ): String =
        (reply?.let { wrap(REPLY, "${it.username.replace('|', ' ')}|${it.message}") } ?: "") +
            (song?.let { wrap(SONG, json.encodeToString(it)) } ?: "") + clean(text)

    fun decodeMessage(
        incoming: IncomingChatPayload,
        username: String,
    ): RoomChatMessage? {
        val wire = incoming.message
        if (wire.startsWith(CONTROL) || wire.startsWith(AVATAR)) return null
        val reply = open(wire, REPLY)
        val song = open(reply?.second ?: wire, SONG)
        val quote =
            reply?.first?.split('|', limit = 2)?.takeIf { it.size == 2 }?.let {
                RoomChatReply(clean(it[0], 100), clean(it[1]))
            }
        val track =
            song?.first?.let { runCatching { json.decodeFromString<TrackInfo>(it) }.getOrNull() }?.takeIf {
                it.id.isNotBlank() && it.id.length <= 128 && it.duration >= 0
            }
        val text = clean(song?.second ?: reply?.second ?: wire)
        if (text.isBlank() && track == null) return null
        return RoomChatMessage(incoming.userId, username, incoming.timestamp, text, quote, track)
    }

    fun clean(
        text: String,
        limit: Int = CHAT_TEXT_LIMIT,
    ): String = text.filter { (!it.isISOControl() || it == '\n') && it != '\u200B' }.trim().take(limit)

    private fun wrap(
        prefix: String,
        body: String,
    ): String = prefix + Base64.encode(body.encodeToByteArray()) + SUFFIX

    private fun open(
        message: String,
        prefix: String,
    ): Pair<String, String>? {
        if (!message.startsWith(prefix) || message.length > MAX_CHAT_WIRE_LENGTH) return null
        val end = message.indexOf(SUFFIX, prefix.length).takeIf { it > prefix.length } ?: return null
        val bytes = runCatching { Base64.decode(message.substring(prefix.length, end)) }.getOrNull() ?: return null
        return bytes.decodeToString() to message.substring(end + SUFFIX.length)
    }
}

class ListenTogetherChat internal constructor(
    private val scope: CoroutineScope,
    private val context: () -> Context?,
    private val sendWire: suspend (String) -> Boolean,
    private val nowMs: () -> Long,
) {
    internal data class Context(
        val server: String,
        val room: RoomState,
        val username: String,
        val userId: String,
    ) {
        val historyId: String get() = "$server\u0000${room.roomCode}\u0000$username".encodeUtf8().sha256().hex()
    }

    private val json = Json { ignoreUnknownKeys = true }
    private val stored = MutableStateFlow<List<RoomChatMessage>>(emptyList())
    private val _messages = MutableStateFlow<List<RoomChatMessage>>(emptyList())
    val messages = _messages.asStateFlow()
    private val _typing = MutableStateFlow<List<String>>(emptyList())
    val typing = _typing.asStateFlow()
    private val _unread = MutableStateFlow(0)
    val unread = _unread.asStateFlow()
    private val typingJobs = mutableMapOf<String, Job>()
    private val typingNames = mutableMapOf<String, String>()
    private var lastTypingMs = 0L
    private var historyId: String? = null
    private var visible = false

    fun setVisible(value: Boolean) {
        visible = value
        if (value) _unread.value = 0
    }

    suspend fun send(
        text: String,
        reply: RoomChatReply?,
        song: TrackInfo? = null,
    ): Boolean {
        if (context() == null || (RoomChatWire.clean(text).isBlank() && song == null)) return false
        return sendWire(RoomChatWire.encodeMessage(text, reply, song))
    }

    fun notifyTyping() {
        val now = nowMs()
        if (context() == null || now - lastTypingMs < 2_500L) return
        lastTypingMs = now
        scope.launch { control(RoomChatControl("typing")) }
    }

    fun react(
        message: RoomChatMessage,
        emoji: String,
    ) {
        val id = context()?.userId ?: return
        val live = stored.value.firstOrNull { it.key == message.key && !it.deleted && !it.hidden } ?: return
        val action = if (id in live.reactions[emoji].orEmpty()) "unreact" else "react"
        scope.launch { control(RoomChatControl(action, live.timestamp, live.userId, emoji = emoji)) }
    }

    fun pin(message: RoomChatMessage) {
        val live = stored.value.firstOrNull { it.key == message.key && !it.deleted && !it.hidden } ?: return
        val action = if (live.pinnedAt > 0L) "unpin" else "pin"
        scope.launch { control(RoomChatControl(action, live.timestamp, live.userId)) }
    }

    suspend fun edit(
        message: RoomChatMessage,
        text: String,
    ): Boolean {
        val cleaned = RoomChatWire.clean(text)
        if (message.userId != context()?.userId || cleaned.isBlank()) return false
        return control(RoomChatControl("edit", message.timestamp, message.userId, text = cleaned))
    }

    fun deleteForEveryone(message: RoomChatMessage) {
        val room = context() ?: return
        if (room.userId != message.userId && room.userId != room.room.hostId) return
        scope.launch { control(RoomChatControl("delete", message.timestamp, message.userId)) }
    }

    fun deleteForMe(message: RoomChatMessage) {
        if (syncRoom() == null) return
        publish(stored.value.map { if (it.key == message.key) it.copy(hidden = true) else it })
    }

    internal fun syncRoom(): Context? {
        val room = context()
        val nextId = room?.historyId
        if (nextId != historyId) {
            historyId = nextId
            typingJobs.values.forEach { it.cancel() }
            typingJobs.clear()
            typingNames.clear()
            _typing.value = emptyList()
            _unread.value = 0
            lastTypingMs = 0L
            publish(nextId?.let { history()[it] }.orEmpty(), persist = false)
        }
        return room
    }

    internal fun receive(incoming: IncomingChatPayload) {
        val room = syncRoom() ?: return
        val sender = room.room.users.firstOrNull { it.userId == incoming.userId } ?: return
        val name = RoomChatWire.clean(sender.username, 100)
        val control = RoomChatWire.decodeControl(incoming.message)
        if (control != null) {
            applyControl(control, incoming, room, name)
            return
        }
        val message = RoomChatWire.decodeMessage(incoming, name) ?: return
        if (stored.value.any { it.key == message.key }) return
        publish((stored.value + message).sortedBy(RoomChatMessage::timestamp).takeLast(MAX_ROOM_MESSAGES))
        if (message.userId != room.userId && !visible) _unread.value++
    }

    private fun applyControl(
        control: RoomChatControl,
        incoming: IncomingChatPayload,
        room: Context,
        name: String,
    ) {
        val sender = incoming.userId
        if (control.action == "typing") {
            if (sender == room.userId) return
            typingNames[sender] = name
            _typing.value = typingNames.values.toList()
            typingJobs.remove(sender)?.cancel()
            typingJobs[sender] =
                scope.launch {
                    delay(4_500L)
                    typingNames.remove(sender)
                    typingJobs.remove(sender)
                    _typing.value = typingNames.values.toList()
                }
            return
        }
        val next =
            stored.value.map { item ->
                if (item.deleted || item.userId != control.targetUserId || item.timestamp != control.targetTimestamp) return@map item
                when (control.action) {
                    "pin" -> {
                        item.copy(pinnedAt = incoming.timestamp)
                    }

                    "unpin" -> {
                        item.copy(pinnedAt = 0L)
                    }

                    "edit" -> {
                        val text = RoomChatWire.clean(control.text.orEmpty())
                        if (sender == item.userId && text.isNotBlank()) item.copy(text = text, edited = true) else item
                    }

                    "delete" -> {
                        if (sender == item.userId || sender == room.room.hostId) {
                            item.copy(text = "", reply = null, song = null, pinnedAt = 0L, deleted = true, reactions = emptyMap())
                        } else {
                            item
                        }
                    }

                    "react", "unreact" -> {
                        val emoji = control.emoji?.let { RoomChatWire.clean(it, 12) }?.takeUnless(String::isBlank) ?: return@map item
                        val members = item.reactions[emoji].orEmpty()
                        val updated = if (control.action == "react") members + sender else members - sender
                        if (item.reactions.size >= 24 && emoji !in item.reactions) return@map item
                        item.copy(reactions = if (updated.isEmpty()) item.reactions - emoji else item.reactions + (emoji to updated))
                    }

                    else -> {
                        item
                    }
                }
            }
        if (next != stored.value) publish(next)
    }

    private suspend fun control(control: RoomChatControl): Boolean = context() != null && sendWire(RoomChatWire.encodeControl(control))

    private fun history(): Map<String, List<RoomChatMessage>> =
        runCatching { json.decodeFromString<Map<String, List<RoomChatMessage>>>(Settings.shared.listenTogetherChatHistory) }
            .getOrDefault(emptyMap())

    private fun publish(
        messages: List<RoomChatMessage>,
        persist: Boolean = true,
    ) {
        stored.value = messages
        _messages.value = messages.filterNot(RoomChatMessage::hidden)
        val id = historyId ?: return
        if (persist) {
            val archived = (history() - id).toList().takeLast(MAX_SAVED_ROOMS - 1).toMap() + (id to messages)
            Settings.shared.listenTogetherChatHistory = json.encodeToString(archived)
        }
    }

    private companion object {
        const val MAX_ROOM_MESSAGES = 150
        const val MAX_SAVED_ROOMS = 12
    }
}
