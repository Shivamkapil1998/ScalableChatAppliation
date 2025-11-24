package com.learn.websocket.config;

import com.learn.websocket.controller.ChatMessageController;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionSubscribeEvent;

/**
 * WebSocket event listener to handle connection and disconnection events.
 */
@Component
public class WebSocketEventListener {

    private static final Logger logger = LoggerFactory.getLogger(WebSocketEventListener.class);

    @Autowired
    private ChatMessageController chatMessageController;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @EventListener
    public void handleWebSocketConnectListener(SessionConnectedEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        logger.info("Received a new web socket connection: {}", headerAccessor.getSessionId());
    }

    @EventListener
    public void handleWebSocketSubscribeListener(SessionSubscribeEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String destination = headerAccessor.getDestination();
        String sessionId = headerAccessor.getSessionId();
        String username = headerAccessor.getFirstNativeHeader("username");
        
        logger.info("Username from SUBSCRIBE headers: {}", username);
        
        // When user subscribes to /topic/chat, register them and send join message
        if (destination != null && destination.equals("/topic/chat")) {
            username = chatMessageController.registerUser(sessionId, username);
            logger.info("User subscribed to chat: {} ({})", sessionId, username);
            
            // Broadcast join message
            messagingTemplate.convertAndSend("/topic/chat", 
                new ChatMessageController.ChatMessage("SYSTEM", username + " joined the chat"));
        }
    }

    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor headerAccessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = headerAccessor.getSessionId();
        logger.info("User disconnected: {}", sessionId);
        
        // Notify the chat controller about the disconnection
        chatMessageController.handleDisconnect(sessionId);
    }
}

