package com.santeut.santeut.hiking.common;

import com.santeut.santeut.hiking.dto.HikingMessage;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final SimpMessageSendingOperations messagingTemplate;

    /**
     * 비정상 퇴장 감지 및 처리
     * 클라이언트가 브라우저를 강제로 끄거나 연결이 끊겼을 때 실행됨
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());

        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        if (nickname != null && partyId != null) {
            log.info("유저 퇴장 감지 - User: {}, Room: {}", nickname, partyId);

            HikingMessage hikingMessage = new HikingMessage();
            hikingMessage.setType(HikingMessage.MessageType.LEAVE);

            hikingMessage.setUserId(Long.valueOf(userId));
            hikingMessage.setNickname(nickname);
            hikingMessage.setPartyId(Long.valueOf(partyId));
            hikingMessage.setMessage(nickname + "님이 등산에서 퇴장하셨습니다.");

            // RabbitMQ 브로커를 통해 남은 구독자들에게 퇴장 알림 발송
            messagingTemplate.convertAndSend("/topic/room." + partyId, hikingMessage);
        }
    }
}

