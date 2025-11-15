package com.chat.service;

import com.chat.model.User;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {
    private final Map<String, User> users = new ConcurrentHashMap<>();
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    public UserService() {
        // Create a default user for testing
        registerUser("admin", "admin123");
    }

    public User registerUser(String username, String password) {
        if (users.containsKey(username)) {
            throw new RuntimeException("Username already exists");
        }
        User user = new User(username, passwordEncoder.encode(password));
        users.put(username, user);
        return user;
    }

    public User authenticate(String username, String password) {
        User user = users.get(username);
        if (user != null && passwordEncoder.matches(password, user.getPassword())) {
            return user;
        }
        return null;
    }

    public User getUser(String username) {
        return users.get(username);
    }

    public void setUserOnline(String username, String sessionId) {
        User user = users.get(username);
        if (user != null) {
            user.setOnline(true);
            user.setSessionId(sessionId);
            user.setLastSeen(java.time.LocalDateTime.now());
        }
    }

    public void setUserOffline(String username) {
        User user = users.get(username);
        if (user != null) {
            user.setOnline(false);
            user.setLastSeen(java.time.LocalDateTime.now());
        }
    }

    public List<User> getOnlineUsers() {
        return users.values().stream()
                .filter(User::isOnline)
                .collect(Collectors.toList());
    }

    public List<User> getAllUsers() {
        return users.values().stream().collect(Collectors.toList());
    }

    public boolean userExists(String username) {
        return users.containsKey(username);
    }
}


