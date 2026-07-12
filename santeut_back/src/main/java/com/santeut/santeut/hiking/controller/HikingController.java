package com.santeut.santeut.hiking.controller;

import com.santeut.santeut.hiking.dto.HikingMessage;
import com.santeut.santeut.hiking.service.HikingTrackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessageHeaderAccessor;
import org.springframework.messaging.simp.SimpMessageSendingOperations;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/hiking")
@RequiredArgsConstructor
@Slf4j
public class HikingController {

    private final SimpMessageSendingOperations messagingTemplate;
    private final HikingTrackService hikingTrackService;

    @MessageMapping("/party/enter")
    public void enter(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor){

        // 1. 웹소켓 세션에 유저 정보 저장
        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        hikingMessage.setUserId(Long.valueOf(userId));
        hikingMessage.setNickname(nickname);
        hikingMessage.setPartyId(Long.valueOf(partyId));

        hikingMessage.setMessage(hikingMessage.getNickname() + "님이 등산에 합류하셨습니다!");
        log.info("입장 완료 - User: {}, Party: {}", hikingMessage.getNickname(), hikingMessage.getPartyId());


        // 2. Spring에서 메세지 처리 후, StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party."+ hikingMessage.getPartyId(), hikingMessage);
    }

    @MessageMapping("/party/location")
    public void sendMessage(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor){

        // 1. 위치 데이터 redis 저장
        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");
        Double lat = hikingMessage.getLat();
        Double lng = hikingMessage.getLng();

        if (lat != null && lng != null) {
            hikingTrackService.saveLocation(partyId, userId, lat, lng);
        } else {
            log.warn("위치 데이터 누락! Party: {}, User: {}", partyId, userId);
        }


        // 2. StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party." + hikingMessage.getPartyId(), hikingMessage);
    }


}
