package com.chat.controller;

import com.chat.model.ChatMessage;
import com.chat.model.User;
import com.chat.service.MessageService;
import com.chat.service.UserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.handler.annotation.SendTo;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.annotation.SubscribeMapping;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class ChatController {

    @Autowired
    private MessageService messageService;

    @Autowired
    private UserService userService;

    @Autowired
    private SimpMessagingTemplate messagingTemplate;

    @GetMapping("/")
    public String index() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String login() {
        return "login";
    }

    @GetMapping("/chat")
    public String chat(Authentication authentication, org.springframework.ui.Model model) {
        if (authentication != null && authentication.isAuthenticated()) {
            model.addAttribute("username", authentication.getName());
        }
        return "chat";
    }

    @PostMapping("/api/register")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> register(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String username = request.get("username");
            String password = request.get("password");

            if (username == null || username.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Username is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (password == null || password.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Password is required");
                return ResponseEntity.badRequest().body(response);
            }

            userService.registerUser(username, password);
            response.put("success", true);
            response.put("message", "Registration successful");
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    @GetMapping("/api/current-user")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getCurrentUser(Authentication authentication) {
        Map<String, Object> response = new HashMap<>();
        if (authentication != null && authentication.isAuthenticated()) {
            String username = authentication.getName();
            response.put("username", username);
            response.put("authenticated", true);
            return ResponseEntity.ok(response);
        }
        response.put("authenticated", false);
        return ResponseEntity.status(401).body(response);
    }

    @GetMapping("/api/csrf-token")
    @ResponseBody
    public ResponseEntity<Map<String, String>> getCsrfToken(jakarta.servlet.http.HttpServletRequest request) {
        Map<String, String> response = new HashMap<>();
        org.springframework.security.web.csrf.CsrfToken csrfToken = (org.springframework.security.web.csrf.CsrfToken) request.getAttribute("_csrf");
        if (csrfToken != null) {
            response.put("token", csrfToken.getToken());
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/api/users/online")
    @ResponseBody
    public ResponseEntity<List<User>> getOnlineUsers() {
        return ResponseEntity.ok(userService.getOnlineUsers());
    }

    @GetMapping("/api/messages")
    @ResponseBody
    public ResponseEntity<List<ChatMessage>> getMessages() {
        return ResponseEntity.ok(messageService.getAllMessages());
    }

    @MessageMapping("/chat.sendMessage")
    @SendTo("/topic/public")
    public ChatMessage sendMessage(@Payload ChatMessage chatMessage, Principal principal) {
        if (principal != null) {
            chatMessage.setSender(principal.getName());
        }
        chatMessage.setTimestamp(java.time.LocalDateTime.now());
        messageService.saveMessage(chatMessage);
        return chatMessage;
    }

    @MessageMapping("/chat.addUser")
    @SendTo("/topic/public")
    public ChatMessage addUser(@Payload ChatMessage chatMessage, Principal principal) {
        if (principal != null) {
            String username = principal.getName();
            userService.setUserOnline(username, "session-" + System.currentTimeMillis());
            
            // Broadcast user joined
            ChatMessage joinMessage = new ChatMessage();
            joinMessage.setType("JOIN");
            joinMessage.setSender(username);
            joinMessage.setContent(username + " joined the chat");
            joinMessage.setTimestamp(java.time.LocalDateTime.now());
            
            // Broadcast online users update
            messagingTemplate.convertAndSend("/topic/users", userService.getOnlineUsers());
            
            return joinMessage;
        }
        return chatMessage;
    }

    @MessageMapping("/chat.typing")
    public void typing(@Payload Map<String, String> payload, Principal principal) {
        if (principal != null) {
            String username = principal.getName();
            Map<String, Object> typingInfo = new HashMap<>();
            typingInfo.put("username", username);
            typingInfo.put("typing", Boolean.parseBoolean(payload.get("typing")));
            messagingTemplate.convertAndSend("/topic/typing", typingInfo);
        }
    }

    @MessageMapping("/chat.markSeen")
    public void markMessageAsSeen(@Payload Map<String, String> payload, Principal principal) {
        if (principal != null) {
            String messageId = payload.get("messageId");
            String username = principal.getName();
            messageService.markMessageAsSeen(messageId, username);
            
            // Broadcast updated message
            ChatMessage message = messageService.getMessageById(messageId);
            if (message != null) {
                messagingTemplate.convertAndSend("/topic/messageSeen", message);
            }
        }
    }

    @SubscribeMapping("/topic/public")
    public List<ChatMessage> subscribeToPublicChat() {
        return messageService.getAllMessages();
    }
}
