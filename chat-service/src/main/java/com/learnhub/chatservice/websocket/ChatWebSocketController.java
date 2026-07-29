package com.learnhub.chatservice.websocket;

import com.learnhub.chatservice.dto.PresenceRequest;
import com.learnhub.chatservice.dto.SendMessageRequest;
import com.learnhub.chatservice.service.ChatService;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.stereotype.Controller;

@Controller
@RequiredArgsConstructor
public class ChatWebSocketController {

    private final ChatService chatService;

    @MessageMapping("/chat.send")
    public void send(SendMessageRequest request) {
        chatService.sendMessage(request);
    }

    @MessageMapping("/presence.online")
    public void online(PresenceRequest request, SimpMessageHeaderAccessor headerAccessor) {
        chatService.markOnline(request.userId(), headerAccessor.getSessionId());
    }
}
