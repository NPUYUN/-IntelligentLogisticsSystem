package com.software.logistic.service;

import org.springframework.stereotype.Service;

import java.util.concurrent.ConcurrentHashMap;

@Service
public class ActiveSessionService {
    private final ConcurrentHashMap<Long, String> activeTokensByUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Long> userByToken = new ConcurrentHashMap<>();

    public void setActiveToken(Long userId, String token) {
        String oldToken = activeTokensByUser.put(userId, token);
        if (oldToken != null) {
            userByToken.remove(oldToken);
        }
        userByToken.put(token, userId);
    }

    public boolean isTokenActive(Long userId, String token) {
        String current = activeTokensByUser.get(userId);
        return current != null && current.equals(token);
    }

    public void invalidate(Long userId) {
        String token = activeTokensByUser.remove(userId);
        if (token != null) {
            userByToken.remove(token);
        }
    }

    public void invalidateByToken(String token) {
        Long userId = userByToken.remove(token);
        if (userId != null) {
            activeTokensByUser.remove(userId);
        }
    }
}
