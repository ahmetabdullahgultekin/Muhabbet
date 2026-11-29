package com.muhabbet.shared.config

import com.muhabbet.messaging.adapter.`in`.websocket.ChatWebSocketHandler
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.web.socket.config.annotation.EnableWebSocket
import org.springframework.web.socket.config.annotation.WebSocketConfigurer
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry
import org.springframework.web.socket.server.standard.ServletServerContainerFactoryBean

@Configuration
@EnableWebSocket
class WebSocketConfig(
    private val chatWebSocketHandler: ChatWebSocketHandler
) : WebSocketConfigurer {

    override fun registerWebSocketHandlers(registry: WebSocketHandlerRegistry) {
        registry
            .addHandler(chatWebSocketHandler, "/ws")
            .setAllowedOrigins(
                "https://muhabbet.rollingcatsoftware.com"
            )
    }

    /**
     * Raises the servlet container's WebSocket frame buffers above Tomcat's 8 KiB default (#493).
     *
     * A message is buffered whole before `handleTextMessage` is ever called, and the container's
     * limit applies to the decoded frame — characters, not UTF-8 bytes — so a frame the application
     * had declared legal (`ValidationRules.MESSAGE_MAX_LENGTH` = 10,000) was rejected at the
     * transport, arriving as a 1009 close instead of an error the user could read. Both buffers are
     * set: the text one is what messages travel on, and leaving the binary one at the 8,192 nobody
     * chose would reproduce the same class of failure for a future binary frame.
     *
     * 64 KiB rather than unlimited because the whole frame is held in memory before dispatch, so an
     * authenticated client can make the server allocate it. Multiplied by the existing
     * 50-messages-per-10-seconds limiter that is a ceiling, not an invitation; content past
     * `MESSAGE_MAX_LENGTH` is still refused by `MessageService` with `MSG_CONTENT_TOO_LONG`, which
     * the socket now survives long enough to deliver.
     */
    @Bean
    fun webSocketContainer(): ServletServerContainerFactoryBean = ServletServerContainerFactoryBean().apply {
        maxTextMessageBufferSize = MAX_TEXT_MESSAGE_BUFFER_SIZE
        maxBinaryMessageBufferSize = MAX_BINARY_MESSAGE_BUFFER_SIZE
    }

    /**
     * The same container definition under the name the Spring reference documentation uses.
     *
     * Kept separate so a caller (or a test) that reaches for the documented factory method gets the
     * configured bean rather than having to know which name this class registers it under.
     */
    fun createWebSocketContainer(): ServletServerContainerFactoryBean = webSocketContainer()

    companion object {
        /**
         * The largest decoded text frame the transport will buffer. It must stay above anything
         * `ValidationRules.MESSAGE_MAX_LENGTH` allows once the envelope is serialized — a
         * maximum-length body with every optional field populated measures just under 11,000
         * characters — and is deliberately a transport limit, not an application one.
         */
        const val MAX_TEXT_MESSAGE_BUFFER_SIZE = 64 * 1024

        /** The binary frame ceiling; set explicitly so it is not left on Tomcat's default. */
        const val MAX_BINARY_MESSAGE_BUFFER_SIZE = 64 * 1024
    }
}
