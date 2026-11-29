package com.muhabbet.shared.config

import com.muhabbet.messaging.adapter.`in`.websocket.ChatWebSocketHandler
import com.muhabbet.shared.protocol.WsMessage
import com.muhabbet.shared.protocol.wsJson
import com.muhabbet.shared.validation.ValidationRules
import io.mockk.mockk
import kotlinx.serialization.encodeToString
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * Pins the relationship between the largest frame the application can produce and the buffer the
 * transport will hold, rather than either number on its own (#493).
 *
 * The failure this guards against is not "someone changed the constant". It is "someone raised
 * `ValidationRules.MESSAGE_MAX_LENGTH` and the transport limit stayed where it was", which is
 * invisible until a user types a long message and the chat drops with a 1009 close. A test that
 * only asserted `MAX_TEXT_MESSAGE_BUFFER_SIZE == 65536` would not notice.
 */
class WebSocketTransportBufferTest {

    private val container = WebSocketConfig(mockk<ChatWebSocketHandler>(relaxed = true)).webSocketContainer()

    /**
     * A body as long as the application allows, with every optional field populated, so the
     * envelope's own bytes are counted too. This is the frame the server must be able to receive.
     */
    private fun worstCaseFrame(): String = wsJson.encodeToString<WsMessage>(
        WsMessage.SendMessage(
            requestId = "request-0000-0000-0000-000000000000",
            messageId = "00000000-0000-0000-0000-000000000000",
            conversationId = "00000000-0000-0000-0000-000000000000",
            content = "a".repeat(ValidationRules.MESSAGE_MAX_LENGTH),
            replyToId = "00000000-0000-0000-0000-000000000000",
            mediaUrl = "https://cdn.example.com/${"p".repeat(200)}",
            thumbnailUrl = "https://cdn.example.com/${"t".repeat(200)}",
            forwardedFrom = "00000000-0000-0000-0000-000000000000",
            viewOnce = true,
            scheduledAt = Long.MAX_VALUE
        )
    )

    @Test
    fun `the largest frame the app can produce fits in the text buffer`() {
        val frame = worstCaseFrame()
        val bufferSize = requireNotNull(container.maxTextMessageBufferSize) {
            "the text buffer was left on the container default"
        }

        assertTrue(
            frame.length <= bufferSize,
            "a ${frame.length}-character frame does not fit in " +
                "$bufferSize: the transport would close the socket " +
                "before the handler could answer MSG_CONTENT_TOO_LONG"
        )
    }

    @Test
    fun `the binary buffer is raised too rather than left on the container default`() {
        val frame = worstCaseFrame()
        val binarySize = requireNotNull(container.maxBinaryMessageBufferSize) {
            "binary frames were left on Tomcat's 8,192 default"
        }

        assertTrue(
            frame.length <= binarySize,
            "a ${frame.length}-character frame does not fit in the $binarySize binary buffer"
        )
        assertEquals(container.maxTextMessageBufferSize, container.maxBinaryMessageBufferSize)
    }
}
