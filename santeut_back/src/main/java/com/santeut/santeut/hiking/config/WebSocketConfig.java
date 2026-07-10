package com.santeut.santeut.hiking.config;


import com.santeut.santeut.hiking.auth.StompInboundInterceptor;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;


@Slf4j
@Configuration
@EnableWebSocketMessageBroker
@RequiredArgsConstructor
// 라우팅을 위한 stomp 엔드포인트 노출
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    private final StompInboundInterceptor inboundInterceptor;

    @Override
    /* 클라이언트가 웹소켓 handshake를 위해 연결할 HTTP URL 엔드포인트 등록 */
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint("/portfolio")
                .setAllowedOriginPatterns("*");
    }

    @Override
    /* 메세지 브로커의 동작 설정 */
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Controller의 @MessageMapping으로 라우팅될 STOMP 메세지의 destination 헤더 접두사 정의
        // 메세지 브로커로 바로 가지않고, Spring로 가서 메세지 관련 처리가 필요할 때
        config.setApplicationDestinationPrefixes("/app");

        // 메세지 브로커로 라우팅될 STOMP 메세지의 destination 헤더 접두사 정의
        // topic: 채널구독자(일대다), queue: 개별 구독자(일대일)
//        config.enableSimpleBroker("/topic", "/queue");

        config.enableStompBrokerRelay("/topic","/queue","/exchange","/amq/queue")
                .setRelayHost("localhost")  // RabbitMQ 서버 주소
                .setRelayPort(33695)        // STOMP 플러그인 기본 포트
                .setClientLogin("admin")    // RabbitMQ 접속 계정
                .setClientPasscode("admin")
                .setSystemLogin("admin")
                .setSystemPasscode("admin")
                .setVirtualHost("/");
    }

    @Override
    /* STOMP 웹소켓 전송 속성들 정의 */
    public void configureWebSocketTransport(WebSocketTransportRegistration registry) {
        //메세지 전송에 15초까지 허용
        registry.setSendTimeLimit(15 * 1000)
                //클라이언트당 버퍼링할 데이터 최대 512KB까지 허용
                .setSendBufferSizeLimit(512 * 1024);
    }

    @Override
    /* STOMP 메세지 들어올 때마다 가로채는 ChannelInterceptor 등록 */
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(inboundInterceptor);
    }


}
