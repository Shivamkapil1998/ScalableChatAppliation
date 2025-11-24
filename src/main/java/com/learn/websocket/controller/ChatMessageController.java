package com.learn.websocket.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * STOMP message controller for handling chat messages.
 * Uses RabbitMQ message broker for scalable message distribution.
 */
@Controller
public class ChatMessageController {

    private static final Logger logger = LoggerFactory.getLogger(ChatMessageController.class);
    
    // Thread-safe collections for managing sessions
    private final ConcurrentHashMap<String, String> sessionUsernames = new ConcurrentHashMap<>();
    private final AtomicInteger activeConnections = new AtomicInteger(0);
    
    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    /**
     * Registers a new user when they connect.
     * Called by WebSocketEventListener when user subscribes to chat topic.
     */
    public String registerUser(String sessionId, String username) {
        if (username == null || username.trim().isEmpty()) {
            logger.info("Username is null or empty, generating new username");
            username = generateUsername(sessionId);
        }
        sessionUsernames.put(sessionId, username);
        activeConnections.incrementAndGet();
        logger.info("New STOMP connection: {} ({})", sessionId, username);
        return username;
    }

    /**
     * Handles incoming chat messages from clients.
     * Clients send to /app/chat, messages are broadcast to /topic/chat
     */
    @MessageMapping("/chat")
    @SendTo("/topic/chat")
    public ChatMessage handleChatMessage(@Payload ChatMessage message, 
                                        SimpMessageHeaderAccessor headerAccessor) {
        String sessionId = headerAccessor.getSessionId();
        String username = sessionUsernames.getOrDefault(sessionId, "Unknown");
        
        // Validate and sanitize message
        if (message.getContent() == null || message.getContent().trim().isEmpty()) {
            logger.warn("Empty message received from session: {}", sessionId);
            return null;
        }
        
        String sanitizedContent = sanitizeMessage(message.getContent());
        message.setContent(sanitizedContent);
        message.setSender(username);
        message.setType("CHAT");
        
        logger.info("Message received from {} ({}): {}", username, sessionId, sanitizedContent);
        logger.info("Sending message to /topic/chat: type={}, sender={}, content={}", 
        message.getType(), message.getSender(), message.getContent());
        return message;
    }

    /**
     * Handles user disconnection.
     * This is called automatically by Spring when a session is closed.
     */
    public void handleDisconnect(String sessionId) {
        String username = sessionUsernames.remove(sessionId);
        if (username != null) {
            activeConnections.decrementAndGet();
            logger.info("STOMP connection closed: {} ({})", sessionId, username);
            
            // Broadcast leave message to all subscribers
            messagingTemplate.convertAndSend("/topic/chat", 
                new ChatMessage("SYSTEM", username + " left the chat"));
        }
    }

    /**
     * Generates a username from session ID
     */
    private String generateUsername(String sessionId) {
        if (sessionId != null && sessionId.length() >= 8) {
            return "User-" + sessionId.substring(0, 8);
        }
        return "User-" + sessionId;
    }

    /**
     * Sanitizes user input to prevent XSS attacks
     */
    private String sanitizeMessage(String message) {
        if (message == null) {
            return "";
        }
        // Basic sanitization - escape HTML special characters
        return message
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#x27;")
                .trim();
    }

    /**
     * Gets the number of active connections
     */
    public int getActiveConnectionCount() {
        return activeConnections.get();
    }

    /**
     * Chat message DTO
     */
    public static class ChatMessage {
        private String type; // CHAT or SYSTEM
        private String sender;
        private String content;

        public ChatMessage() {
        }

        public ChatMessage(String type, String content) {
            this.type = type;
            this.content = content;
        }

        public ChatMessage(String type, String sender, String content) {
            this.type = type;
            this.sender = sender;
            this.content = content;
        }

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getSender() {
            return sender;
        }

        public void setSender(String sender) {
            this.sender = sender;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}

