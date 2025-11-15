package com.chat.service;

import com.chat.model.ChatMessage;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class MessageService {
    private final List<ChatMessage> messages = new CopyOnWriteArrayList<>();
    private static final String ALGORITHM = "AES";
    private static final String TRANSFORMATION = "AES";
    private SecretKey secretKey;

    public MessageService() {
        try {
            KeyGenerator keyGenerator = KeyGenerator.getInstance(ALGORITHM);
            keyGenerator.init(128);
            this.secretKey = keyGenerator.generateKey();
        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize encryption", e);
        }
    }

    public ChatMessage saveMessage(ChatMessage message) {
        // Encrypt message content
        try {
            String encrypted = encrypt(message.getContent());
            message.setEncryptedContent(encrypted);
        } catch (Exception e) {
            // If encryption fails, store as plain text (fallback)
            message.setEncryptedContent(message.getContent());
        }
        messages.add(message);
        return message;
    }

    public List<ChatMessage> getAllMessages() {
        return new ArrayList<>(messages);
    }

    public ChatMessage getMessageById(String id) {
        return messages.stream()
                .filter(m -> m.getId().equals(id))
                .findFirst()
                .orElse(null);
    }

    public void markMessageAsSeen(String messageId, String username) {
        ChatMessage message = getMessageById(messageId);
        if (message != null) {
            message.markAsSeen(username);
        }
    }

    public String encrypt(String plainText) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encryptedBytes = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
        return Base64.getEncoder().encodeToString(encryptedBytes);
    }

    public String decrypt(String encryptedText) throws Exception {
        Cipher cipher = Cipher.getInstance(TRANSFORMATION);
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        byte[] decryptedBytes = cipher.doFinal(Base64.getDecoder().decode(encryptedText));
        return new String(decryptedBytes, StandardCharsets.UTF_8);
    }

    public String getEncryptionKey() {
        return Base64.getEncoder().encodeToString(secretKey.getEncoded());
    }
}
