package com.santeut.santeut.hiking.auth;

import com.santeut.santeut.community.common.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.stereotype.Component;

@Component
@Slf4j
@RequiredArgsConstructor
// Spring이 제공하는, STOMP 메세지가 들어올 때 가로채는 ChannelInterceptor
public class StompInboundInterceptor implements ChannelInterceptor {

    private final JwtUtil jwtUtil;
    private final String TOKEN_PREFIX_LENGTH = "Bearer ";


    @Override
    public Message<?> preSend(Message<?> message, MessageChannel channel) {
        StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);

        //CONNECT 인증 헤더(클라이언트가 서버가 연결을 시도할 때)를 가져와서 처리
        if (StompCommand.CONNECT.equals(accessor.getCommand())) {
            //jwt 검증 및 유저 정보 추출

            // 헤더에서 jwt 토큰 조회
            String authorization = accessor.getFirstNativeHeader("Authorization");
            if (authorization != null && authorization.startsWith("Bearer ")) {
                String jwtToken = authorization.substring(7);

                try {
                    // jwt 토큰 파싱해서 Claims(페이로드) 가져오기
                    Claims claims = jwtUtil.validateToken(jwtToken);

                    Integer userId = claims.get("user_id", Integer.class);
                    String nickname = claims.get("user_nickname", String.class);
                    Integer partyId = claims.get("party_id", Integer.class);

                    //stomp 프로토콜 헤더에 user정보 저장 -> handler에서 유저정보 사용하기위해
                    accessor.getSessionAttributes().put("userId", userId);
                    accessor.getSessionAttributes().put("nickname", nickname);
                    accessor.getSessionAttributes().put("partyId", partyId);

                    log.info("하이킹 파티 웹소켓 연결 성공! User: {}", nickname);
                } catch (Exception e) {
                    // 토큰 파싱 중 오류 생기면(만료, 위조 등)가 발생하면 차단
                    throw new IllegalArgumentException("인증 토큰이 유효하지 않거나 만료되었습니다. 다시 등산 방에 입장해주세요");
                }
            } else {
                // 토큰 헤더가 없는 경우 차단
                throw new IllegalArgumentException("인증 헤더(Authorization)가 누락되었습니다.");
            }
        }
        /*
            1. 허락된 topic이 아니면 차단
            2. user의 partyId와 일치하는 partyId가 아니면 차단
            사용자에게 ERROR 응답을 주고 로깅을 위해 return null 대신 throw 오류
        */
        else if (StompCommand.SUBSCRIBE.equals(accessor.getCommand())) {
            // 세션에 저장해놓은 partyId 꺼내기
            Integer partyId = (Integer) accessor.getSessionAttributes().get("partyId");
            if (partyId == null) throw new IllegalArgumentException("로그인 정보가 없습니다.");

            String destination = accessor.getDestination();
            if (destination != null && destination.startsWith("/topic/party.")) {
                Integer requestedPartyId = Integer.valueOf(destination.substring("/topic/party.".length()));

                // 요청한 파티 번호와 속한 파티 번호가 다르면 차단
                if (!partyId.equals(requestedPartyId)){
                    throw new IllegalArgumentException("해당 파티에 입장할 권한이 없습니다.");
                }
            }
        }

        return message;
    }

}
