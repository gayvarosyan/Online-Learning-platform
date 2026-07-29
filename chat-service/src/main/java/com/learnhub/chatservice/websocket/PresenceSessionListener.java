package com.learnhub.chatservice.websocket;

import com.learnhub.chatservice.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

@Component
@RequiredArgsConstructor
public class PresenceSessionListener {

    private final ChatService chatService;

    @EventListener
    public void onSessionDisconnect(SessionDisconnectEvent event) {
        chatService.markOffline(event.getSessionId());
    }
}
