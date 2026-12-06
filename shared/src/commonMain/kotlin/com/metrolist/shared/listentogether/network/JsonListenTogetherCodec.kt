/*
 * JSON room transport adapted from Natune's ListenTogetherMessageCodec, GPL-3.0.
 */

package com.metrolist.shared.listentogether.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.encodeToJsonElement

internal const val NATUNE_CHAT_SERVER_URL = "wss://devilmi-vivi-music-listen-together.hf.space"
internal const val CHAT_MESSAGE_TYPE = "chat"
internal const val MAX_CHAT_WIRE_LENGTH = 16_384

internal fun isNatuneChatServer(url: String): Boolean = url.trimEnd('/') == NATUNE_CHAT_SERVER_URL

@Serializable
internal data class SendChatPayload(
    val message: String,
)

@Serializable
internal data class IncomingChatPayload(
    @SerialName("user_id") val userId: String,
    val username: String,
    val message: String,
    val timestamp: Long,
)

@Serializable
internal data class JsonSuggestionApproved(
    @SerialName("suggestion_id") val suggestionId: String,
)

internal class JsonListenTogetherCodec : ListenTogetherMessageCodec {
    override var compressionEnabled: Boolean
        get() = false
        set(value) = require(!value)

    override fun encode(
        msgType: String,
        payload: Any?,
        requestId: Long,
    ): ByteArray {
        require(requestId == 0L)
        val body =
            when (payload) {
                null -> {
                    JsonObject(emptyMap())
                }

                is CreateRoomPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is JoinRoomPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is ApproveJoinPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is RejectJoinPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is PlaybackActionPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is KickUserPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is TransferHostPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is PingPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is BufferReadyPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is ReconnectPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is SuggestTrackPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is ApproveSuggestionPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is RejectSuggestionPayload -> {
                    json.encodeToJsonElement(payload)
                }

                is SendChatPayload -> {
                    require(msgType == CHAT_MESSAGE_TYPE && payload.message.length in 1..MAX_CHAT_WIRE_LENGTH)
                    json.encodeToJsonElement(payload)
                }

                else -> {
                    error("Unsupported JSON room message")
                }
            }
        return json.encodeToString(WireMessage(msgType, body)).encodeToByteArray().also {
            require(it.size <= MAX_JSON_FRAME_BYTES)
        }
    }

    override fun decodeEnvelope(data: ByteArray): ListenTogetherEnvelope {
        require(data.size <= MAX_JSON_FRAME_BYTES)
        val wire = json.decodeFromString<WireMessage>(data.decodeToString(throwOnInvalidSequence = true))
        return ListenTogetherEnvelope(wire.type, wire.payload?.toString()?.encodeToByteArray() ?: byteArrayOf())
    }

    override fun decodePayload(
        msgType: String,
        payloadBytes: ByteArray,
    ): Any? {
        val payload = payloadBytes.decodeToString()
        return when (msgType) {
            CHAT_MESSAGE_TYPE -> {
                json.decodeFromString<IncomingChatPayload>(payload).also {
                    require(it.userId.isNotBlank() && it.timestamp > 0 && it.message.length in 1..MAX_CHAT_WIRE_LENGTH)
                }
            }

            MessageTypes.ROOM_CREATED -> {
                json.decodeFromString<RoomCreatedPayload>(payload).also {
                    require(it.roomCode.isNotBlank() && it.userId.isNotBlank() && it.sessionToken.isNotBlank())
                }
            }

            MessageTypes.JOIN_REQUEST -> {
                json.decodeFromString<JoinRequestPayload>(payload)
            }

            MessageTypes.JOIN_APPROVED -> {
                json.decodeFromString<JoinApprovedPayload>(payload).also {
                    require(it.sessionToken.isNotBlank())
                    validateRoomResponse(it.roomCode, it.userId, it.state)
                }
            }

            MessageTypes.JOIN_REJECTED -> {
                json.decodeFromString<JoinRejectedPayload>(payload)
            }

            MessageTypes.USER_JOINED -> {
                json.decodeFromString<UserJoinedPayload>(payload)
            }

            MessageTypes.USER_LEFT -> {
                json.decodeFromString<UserLeftPayload>(payload)
            }

            MessageTypes.USER_RECONNECTED -> {
                json.decodeFromString<UserReconnectedPayload>(payload)
            }

            MessageTypes.USER_DISCONNECTED -> {
                json.decodeFromString<UserDisconnectedPayload>(payload)
            }

            MessageTypes.RECONNECTED -> {
                json.decodeFromString<ReconnectedPayload>(payload).also {
                    validateRoomResponse(it.roomCode, it.userId, it.state)
                }
            }

            MessageTypes.SYNC_PLAYBACK -> {
                json.decodeFromString<PlaybackActionPayload>(payload)
            }

            MessageTypes.SYNC_STATE -> {
                json.decodeFromString<SyncStatePayload>(payload)
            }

            MessageTypes.BUFFER_WAIT -> {
                json.decodeFromString<BufferWaitPayload>(payload)
            }

            MessageTypes.BUFFER_COMPLETE -> {
                json.decodeFromString<BufferCompletePayload>(payload)
            }

            MessageTypes.SUGGESTION_RECEIVED -> {
                json.decodeFromString<SuggestionReceivedPayload>(payload)
            }

            MessageTypes.SUGGESTION_APPROVED -> {
                json.decodeFromString<JsonSuggestionApproved>(payload)
            }

            MessageTypes.SUGGESTION_REJECTED -> {
                json.decodeFromString<SuggestionRejectedPayload>(payload)
            }

            MessageTypes.HOST_CHANGED -> {
                json.decodeFromString<HostChangedPayload>(payload)
            }

            MessageTypes.KICKED -> {
                json.decodeFromString<KickedPayload>(payload)
            }

            MessageTypes.ERROR -> {
                json.decodeFromString<ErrorPayload>(payload)
            }

            // The JSON relay answers with an empty pong.
            else -> {
                null
            }
        }
    }

    @Serializable
    private data class WireMessage(
        val type: String,
        val payload: JsonElement? = null,
    )

    private companion object {
        const val MAX_JSON_FRAME_BYTES = 256 * 1024
        val json =
            Json {
                ignoreUnknownKeys = true
                explicitNulls = false
            }
    }
}
