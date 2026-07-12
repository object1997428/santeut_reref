package com.santeut.santeut.hiking.listener;

import com.santeut.santeut.hiking.dto.HikingMessage;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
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

    /**
     * 비정상 퇴장 감지 및 처리
     * 클라이언트가 브라우저를 강제로 끄거나 연결이 끊겼을 때 실행됨
     */
    @EventListener
    public void handleWebSocketDisconnectListener(SessionDisconnectEvent event) {
        // 1. 세션에서 유저 정보 꺼내기
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());

        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        if (userId != null && nickname != null && partyId != null) {
            log.info("유저 퇴장 감지 - User: {}, Party: {}", nickname, partyId);

            // 2. Redis에서 해당 유저의 전체 위치 데이터 조회해서 community 서버에 DB 저장 요청
            List<String> locations = hikingTrackService.getAndClearLocations(partyId, userId);

            if (locations != null && !locations.isEmpty()) {
                HikingUserLocationsDto locationsDto=HikingUserLocationsDto.builder()
                        .partyId(partyId)
                        .userId(userId)
                        .locations(locations)
                        .build();

                rabbitTemplate.convertAndSend("santeut.hiking.topic", "location.save", locationsDto);
                log.info("[RabbitMQ 전송 완료] Party: {}, User: {}, 큐 적재 완료", partyId, userId);

            }

            // 메세지 보내기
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

