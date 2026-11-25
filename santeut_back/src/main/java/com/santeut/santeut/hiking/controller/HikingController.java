package com.santeut.santeut.hiking.controller;

import com.santeut.santeut.hiking.dto.HikingMessage;
import com.santeut.santeut.hiking.repository.HikingRedisStringRepository;
import com.santeut.santeut.hiking.repository.HikingRedisZSetRepository;
import com.santeut.santeut.hiking.service.HikingSessionService;
import com.santeut.santeut.hiking.service.HikingTrackService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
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
    private final HikingSessionService hikingSessionService;


    @MessageMapping("/party/enter")
    public void enter(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor) {

        // 1. 웹소켓 세션에 유저 정보 꺼냄
        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        // 2. 세션 관리
        // 재연결이라면 퇴장 대기 취소
        hikingSessionService.enter(partyId,userId,hikingMessage.getLat(),hikingMessage.getLng());

        // 3. 응답 메세지 구성 및 브로드 캐스트
        hikingMessage.setUserId(Long.valueOf(userId));
        hikingMessage.setNickname(nickname);
        hikingMessage.setPartyId(Long.valueOf(partyId));
        hikingMessage.setMessage(hikingMessage.getNickname() + "님이 등산에 합류하셨습니다!");

        // Spring에서 메세지 처리 후, StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party." + hikingMessage.getPartyId(), hikingMessage);

        log.info("입장 완료 - User: {}, Party: {}", hikingMessage.getNickname(), hikingMessage.getPartyId());
    }

    @MessageMapping("/party/location/v1")
    public void sendMessage(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor) {

        // 1. 위치 데이터 redis 저장
        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");
        Double lat = hikingMessage.getLat();
        Double lng = hikingMessage.getLng();


        if (lat != null && lng != null) {
            long now = System.currentTimeMillis();
            hikingTrackService.saveLocation(partyId, userId, lat, lng);
            hikingSessionService.updateLocation(partyId,userId,lat,lng,now);
        } else {
            log.warn("위치 데이터 누락! Party: {}, User: {}", partyId, userId);
        }


        // 2. 파티의 다른 유저들에게 브로드 캐스트
        // StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party." + hikingMessage.getPartyId(), hikingMessage);
    }


    @MessageMapping("/party/location/v2")
    public void sendMessage_v2(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor) {

        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");
        Double lat = hikingMessage.getLat();
        Double lng = hikingMessage.getLng();

        // 1. 파티의 다른 유저들에게 브로드 캐스트: Redis 상태와 상관없이 실시간 위치 공유
        // StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party." + hikingMessage.getPartyId(), hikingMessage);


        // 2. 위치 데이터 redis 저장
        if(lat == null || lng == null){
            log.warn("위치 데이터 누락! Party: {}, User: {}", partyId, userId);
            return;
        }

        try {
            long now = System.currentTimeMillis();
            hikingTrackService.saveLocation(partyId, userId, lat, lng);
            hikingSessionService.updateLocation(partyId,userId,lat,lng,now);
        } catch (DataAccessException e) {
            log.error("[Redis 저장 실패] 위치 공유는 완료, 경로 기록 누락 party={} user={} cause={}",
                    partyId, userId, e.getMostSpecificCause().getMessage());
        }

    }

    @MessageMapping("/party/exit")
    public void exit(@Payload HikingMessage hikingMessage, SimpMessageHeaderAccessor accessor) {

        Integer userId = (Integer) accessor.getSessionAttributes().get("userId");
        String nickname = (String) accessor.getSessionAttributes().get("nickname");
        Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");

        // 1. 세션 관리
        hikingSessionService.exit(partyId, userId);

        // 2. 좌표 관리
        hikingTrackService.moveToDb(partyId,userId);

        // 3. 응답 메세지 구성 및 브로드 캐스트
        hikingMessage.setUserId(Long.valueOf(userId));
        hikingMessage.setNickname(nickname);
        hikingMessage.setPartyId(Long.valueOf(partyId));
        hikingMessage.setMessage(hikingMessage.getNickname() + "님이 등산에 퇴장하셨습니다!");

        // Spring에서 메세지 처리 후, StompBrokerRelay로 전송
        messagingTemplate.convertAndSend("/topic/party." + hikingMessage.getPartyId(), hikingMessage);

        log.info("퇴장 완료 - User: {}, Party: {}", hikingMessage.getNickname(), hikingMessage.getPartyId());
    }


}
