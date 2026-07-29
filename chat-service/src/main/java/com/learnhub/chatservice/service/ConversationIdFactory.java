package com.learnhub.chatservice.service;

import org.springframework.stereotype.Component;

@Component
public class ConversationIdFactory {

    public String forParticipants(Long userIdA, Long userIdB) {
        long lower = Math.min(userIdA, userIdB);
        long upper = Math.max(userIdA, userIdB);
        return lower + "-" + upper;
    }
}
