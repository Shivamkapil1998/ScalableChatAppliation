package com.learn.websocket.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket configuration class with STOMP message broker support.
 * Configures RabbitMQ as the message broker for scalable WebSocket messaging.
 */
@Configuration
@EnableWebSocketMessageBroker
@Profile("!test") // Exclude from test profile - tests use TestWebSocketConfig instead
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Value("${spring.websocket.stomp.relay.host:localhost}")
    private String relayHost;

    @Value("${spring.websocket.stomp.relay.port:61613}")
    private int relayPort;

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable RabbitMQ as external message broker (STOMP relay)
        // This allows horizontal scaling across multiple application instances
        config.enableStompBrokerRelay("/topic", "/queue")
                .setRelayHost(relayHost)
                .setRelayPort(relayPort)
                .setClientLogin("guest")
                .setClientPasscode("guest")
                .setSystemLogin("guest")
                .setSystemPasscode("guest")
                .setVirtualHost("/");
        
        // Set application destination prefix for messages from clients
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // Register STOMP endpoint at /ws
        // Clients will connect to ws://host:port/ws
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*") // In production, replace with specific origins
                .withSockJS(); // Enable SockJS fallback for browsers that don't support WebSocket
    }
}
