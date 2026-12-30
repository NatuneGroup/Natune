@file:Suppress("ktlint:standard:no-wildcard-imports")

package com.metrolist.shared.ui.listentogether

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.metrolist.shared.generated.resources.*
import com.metrolist.shared.listentogether.CHAT_TEXT_LIMIT
import com.metrolist.shared.listentogether.ListenTogetherManager
import com.metrolist.shared.listentogether.RoomChatMessage
import com.metrolist.shared.listentogether.RoomChatReply
import com.metrolist.shared.listentogether.key
import com.metrolist.shared.listentogether.network.TrackInfo
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.state.GlobalYouTubeRepository
import com.metrolist.shared.ui.icons.MetrolistIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ListenTogetherChatDialog(
    manager: ListenTogetherManager,
    isHost: Boolean,
    dismiss: () -> Unit,
) {
    val chat = manager.chat
    val messages by chat.messages.collectAsState()
    val typing by chat.typing.collectAsState()
    val userId by manager.userId.collectAsState()
    val connected by manager.roomAuthenticated.collectAsState()
    val list = rememberLazyListState()
    val scope = rememberCoroutineScope()
    var draft by remember { mutableStateOf("") }
    var target by remember { mutableStateOf<RoomChatMessage?>(null) }
    var editing by remember { mutableStateOf(false) }
    var pickedSong by remember { mutableStateOf<TrackInfo?>(null) }
    var picking by remember { mutableStateOf(false) }
    var sending by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val pinned = messages.filter { it.pinnedAt > 0L }.maxByOrNull(RoomChatMessage::pinnedAt)

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val lifecycleState by lifecycle.currentStateAsState()
    DisposableEffect(chat, lifecycleState) {
        chat.setVisible(lifecycleState.isAtLeast(Lifecycle.State.RESUMED))
        onDispose { chat.setVisible(false) }
    }
    LaunchedEffect(messages.lastOrNull()?.key) {
        if (messages.isNotEmpty()) list.scrollToItem(messages.lastIndex)
    }

    fun send() {
        if (!connected || sending || (draft.isBlank() && pickedSong == null)) return
        sending = true
        val text = draft
        val song = pickedSong
        val message = target
        scope.launch {
            try {
                val sent =
                    if (editing && message != null) {
                        chat.edit(message, text)
                    } else {
                        chat.send(text, message?.let { RoomChatReply(it.username, it.text.ifBlank { it.song?.title.orEmpty() }) }, song)
                    }
                failed = !sent
                if (sent) {
                    draft = ""
                    target = null
                    editing = false
                    pickedSong = null
                }
            } finally {
                sending = false
            }
        }
    }

    Dialog(onDismissRequest = dismiss) {
        Surface(
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth().imePadding(),
        ) {
            Column(Modifier.heightIn(max = 640.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Res.string.listen_together_chat), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                    TextButton(onClick = dismiss) { Text(stringResource(Res.string.close)) }
                }
                if (!connected) Text(stringResource(Res.string.listen_together_disconnected), style = MaterialTheme.typography.bodySmall)
                if (pinned != null) {
                    TextButton(
                        onClick = {
                            val index = messages.indexOfFirst { it.key == pinned.key }
                            if (index >= 0) scope.launch { list.scrollToItem(index) }
                        },
                    ) {
                        Text(
                            stringResource(Res.string.listen_together_chat_pinned, pinned.text.ifBlank { pinned.song?.title.orEmpty() }),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (messages.isEmpty()) Text(stringResource(Res.string.listen_together_chat_empty))
                LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = list, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(messages, key = RoomChatMessage::key) { message ->
                        RoomChatRow(
                            message = message,
                            mine = message.userId == userId,
                            isHost = isHost,
                            connected = connected,
                            onReply = {
                                target = message
                                editing = false
                            },
                            onEdit = {
                                target = message
                                editing = true
                                draft = message.text
                                pickedSong = null
                            },
                            onReact = { chat.react(message, it) },
                            onPin = { chat.pin(message) },
                            onDelete = { chat.deleteForEveryone(message) },
                            onHide = { chat.deleteForMe(message) },
                            onSong = manager::queueChatTrack,
                        )
                    }
                }
                if (typing.isNotEmpty()) {
                    Text(
                        stringResource(Res.string.listen_together_chat_typing, typing.joinToString()),
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (target != null || pickedSong != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            pickedSong?.title ?: if (editing) {
                                stringResource(Res.string.edit)
                            } else {
                                stringResource(Res.string.listen_together_chat_reply_to, target?.username.orEmpty())
                            },
                            Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        TextButton(onClick = {
                            if (editing) draft = ""
                            target = null
                            editing = false
                            pickedSong = null
                        }) { Text(stringResource(Res.string.cancel)) }
                    }
                }
                if (failed) Text(stringResource(Res.string.listen_together_chat_send_failed), color = MaterialTheme.colorScheme.error)
                OutlinedTextField(
                    value = draft,
                    onValueChange = {
                        draft = it.take(CHAT_TEXT_LIMIT)
                        if (draft.isNotBlank()) chat.notifyTyping()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(Res.string.listen_together_chat_message)) },
                    enabled = !sending,
                    maxLines = 3,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { send() }),
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = connected && !editing && !sending, onClick = { picking = true }) {
                        Text(stringResource(Res.string.listen_together_chat_share_song))
                    }
                    Button(enabled = connected && !sending && (draft.isNotBlank() || pickedSong != null), onClick = ::send) {
                        Text(stringResource(if (editing) Res.string.save else Res.string.listen_together_chat_send))
                    }
                }
            }
        }
    }
    if (picking) {
        RoomChatSongPicker(dismiss = { picking = false }) { picked ->
            pickedSong =
                TrackInfo(
                    picked.id,
                    picked.title,
                    picked.artists.joinToString { it.name },
                    picked.album?.name,
                    (picked.duration ?: 0L) * 1000L,
                    picked.thumbnail,
                )
            picking = false
        }
    }
}

@Composable
private fun RoomChatRow(
    message: RoomChatMessage,
    mine: Boolean,
    isHost: Boolean,
    connected: Boolean,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onReact: (String) -> Unit,
    onPin: () -> Unit,
    onDelete: () -> Unit,
    onHide: () -> Unit,
    onSong: (TrackInfo) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.Top) {
        Column(Modifier.weight(1f).padding(vertical = 4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(message.username, style = MaterialTheme.typography.labelMedium)
            if (message.deleted) {
                Text(stringResource(Res.string.listen_together_chat_deleted), color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                message.reply?.let {
                    Text(
                        "${it.username}: ${it.message}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (message.text.isNotBlank()) SelectionContainer { Text(message.text) }
                message.song?.let {
                    TextButton(onClick = { onSong(it) }, enabled = connected) {
                        Column {
                            Text(it.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(it.artist, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                stringResource(
                                    if (isHost) Res.string.listen_together_chat_add_song else Res.string.listen_together_chat_suggest_song,
                                ),
                            )
                        }
                    }
                }
                if (message.edited) {
                    Text(
                        stringResource(Res.string.listen_together_chat_edited),
                        style = MaterialTheme.typography.labelSmall,
                    )
                }
                if (message.reactions.isNotEmpty()) {
                    Text(
                        message.reactions.entries.joinToString("  ") { (emoji, members) -> "$emoji ${members.size}" },
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        Box {
            IconButton(onClick = { open = true }) {
                Icon(MetrolistIcons.Outlined.MoreVert, stringResource(Res.string.more_options))
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                if (!message.deleted && connected) {
                    DropdownMenuItem({ Text(stringResource(Res.string.listen_together_chat_reply)) }, {
                        open = false
                        onReply()
                    })
                    if (mine) {
                        DropdownMenuItem({ Text(stringResource(Res.string.edit)) }, {
                            open = false
                            onEdit()
                        })
                    }
                    DropdownMenuItem(
                        {
                            Text(
                                stringResource(
                                    if (message.pinnedAt >
                                        0
                                    ) {
                                        Res.string.listen_together_chat_unpin
                                    } else {
                                        Res.string.listen_together_chat_pin
                                    },
                                ),
                            )
                        },
                        {
                            open = false
                            onPin()
                        },
                    )
                    RoomChatReactions.forEach { emoji ->
                        DropdownMenuItem(
                            { Text(stringResource(Res.string.listen_together_chat_react, emoji)) },
                            {
                                open = false
                                onReact(emoji)
                            },
                        )
                    }
                    if (mine || isHost) {
                        DropdownMenuItem({ Text(stringResource(Res.string.listen_together_chat_delete_room)) }, {
                            open = false
                            onDelete()
                        })
                    }
                }
                DropdownMenuItem({ Text(stringResource(Res.string.listen_together_chat_delete_local)) }, {
                    open = false
                    onHide()
                })
            }
        }
    }
}

private val RoomChatReactions = listOf("❤️", "👍", "🔥", "😂")

@Composable
private fun RoomChatSongPicker(
    dismiss: () -> Unit,
    pick: (SongItem) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var submitted by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<SongItem>?>(null) }
    var error by remember { mutableStateOf(false) }
    LaunchedEffect(submitted) {
        if (submitted.isBlank()) return@LaunchedEffect
        results = null
        error = false
        try {
            results =
                GlobalYouTubeRepository.instance
                    .search(submitted)
                    .filterIsInstance<SongItem>()
                    .take(30)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            error = true
        }
    }
    Dialog(onDismissRequest = dismiss) {
        Surface(shape = MaterialTheme.shapes.large, modifier = Modifier.imePadding()) {
            Column(Modifier.fillMaxWidth().heightIn(max = 480.dp).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(200) },
                    label = { Text(stringResource(Res.string.search_songs)) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { submitted = query.trim() }),
                )
                Row {
                    TextButton(onClick = dismiss) { Text(stringResource(Res.string.cancel)) }
                    TextButton(
                        onClick = { submitted = query.trim() },
                        enabled = query.isNotBlank(),
                    ) { Text(stringResource(Res.string.search)) }
                }
                when {
                    error -> {
                        Text(stringResource(Res.string.listen_together_chat_search_failed), color = MaterialTheme.colorScheme.error)
                    }

                    submitted.isNotBlank() && results == null -> {
                        CircularProgressIndicator()
                    }

                    results?.isEmpty() == true -> {
                        Text(stringResource(Res.string.search_no_results))
                    }

                    else -> {
                        LazyColumn {
                            items(results.orEmpty()) { song ->
                                TextButton(onClick = { pick(song) }, modifier = Modifier.fillMaxWidth()) {
                                    Text(song.title, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
