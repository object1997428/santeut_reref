package com.santeut.santeut.hiking.listener;

import com.santeut.santeut.hiking.dto.HikingMessage;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import com.santeut.santeut.hiking.service.HikingSessionService;
import com.santeut.santeut.hiking.service.HikingTrackService;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import lombok.extern.slf4j.Slf4j;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Slf4j
@Component
@RequiredArgsConstructor
public class WebSocketEventListener {

    private final SimpMessageSendingOperations messagingTemplate;
    private final RabbitTemplate rabbitTemplate;
    private final HikingTrackService hikingTrackService;
    private final HikingSessionService hikingSessionService;

    /**
     * 비정상 퇴장 감지 및 처리
     * 정상 퇴장이 아니라서 session이 남아있다면
     * TTL 10초를 유예로 주고
     * zset
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        // 1. 세션에서 유저 정보 꺼내기
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());

        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        if (userId == null || partyId == null) return;

        log.info("유저 퇴장 감지 - User: {}, Party: {}", nickname, partyId);

        // 2. 정상 퇴장 유무 확인(세션 삭제되었다면 정상퇴장)
        if (!hikingSessionService.exists(partyId, userId)) {
            log.debug("이미 정상 퇴장 처리된 세션, disconnect 무시 - Party: {}, User: {}", partyId, userId);
            return;
        }

        // 3. 비정상 퇴장이면 유예 시간 주기
        log.info("비정상 종료 감지 - User: {}, Party: {}", nickname, partyId);
        hikingSessionService.handleDisconnect(partyId, userId);

        // 4. 퇴장 메세지 브로드캐스트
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

