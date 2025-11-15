package com.chat.model;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Set;

public class ChatMessage {
    private String id;
    private String sender;
    private String content;
    private String type; // "TEXT" or "IMAGE"
    private LocalDateTime timestamp;
    private Set<String> seenBy;
    private String encryptedContent;

    public ChatMessage() {
        this.seenBy = new HashSet<>();
        this.timestamp = LocalDateTime.now();
    }

    public ChatMessage(String sender, String content, String type) {
        this();
        this.sender = sender;
        this.content = content;
        this.type = type;
        this.id = java.util.UUID.randomUUID().toString();
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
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

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(LocalDateTime timestamp) {
        this.timestamp = timestamp;
    }

    public Set<String> getSeenBy() {
        return seenBy;
    }

    public void setSeenBy(Set<String> seenBy) {
        this.seenBy = seenBy;
    }

    public void markAsSeen(String username) {
        this.seenBy.add(username);
    }

    public boolean isSeenBy(String username) {
        return this.seenBy.contains(username);
    }

    public String getEncryptedContent() {
        return encryptedContent;
    }

    public void setEncryptedContent(String encryptedContent) {
        this.encryptedContent = encryptedContent;
    }
}
