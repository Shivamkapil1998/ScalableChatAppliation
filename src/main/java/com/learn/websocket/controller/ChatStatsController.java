package com.learn.websocket.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ChatStatsController {

    private final ChatMessageController chatMessageController;

    @Autowired
    public ChatStatsController(ChatMessageController chatMessageController) {
        this.chatMessageController = chatMessageController;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("activeConnections", chatMessageController.getActiveConnectionCount());
        stats.put("status", "online");
        stats.put("messageBroker", "RabbitMQ");
        return ResponseEntity.ok(stats);
    }
}

