package com.learnhub.chatservice.repository;

import com.learnhub.chatservice.entity.ChatMessage;

import java.util.List;

public record MessagePage(List<ChatMessage> items, String nextCursor, boolean hasMore) {
}
