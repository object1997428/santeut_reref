package com.santeut.santeut.community.listener;

import com.rabbitmq.client.Channel;
import com.santeut.santeut.community.common.GeometryUtil;
import com.santeut.santeut.community.service.PartyService;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.LineString;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Slf4j
@Component
@RequiredArgsConstructor
public class HikingLocationListener {

    private final PartyService partyService;
    private final GeometryUtil geometryUtil;


    /**
     * 큐에 메세지가 도착하면 자동 실행
     * 1. 받은 json좌표들을 linestring 변환: 서비스의 책임으로 들어가면 트랙잭션 점유 시간이 불필요하게 늘어나기 때문에 여기서 util 사용
     * 2. 서비스 단을 통해 db에 저장
     */
    @RabbitListener(queues = "community.location.save.queue")
    public void receiveLocationData(
            HikingUserLocationsDto dto,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag
    // ACK 통신을 위한 IOException 처리
    ) throws IOException {
        log.info("[RabbitMQ 수신 완료] Party: {}, User: {}, 데이터 건수: {}",
                dto.getPartyId(), dto.getUserId(), dto.getLocations().size());

        try {
            // 1. LineString 변환 및 DB 저장
            LineString lineString = geometryUtil.toLineString(dto.getLocations());
            if (lineString != null) {
                partyService.saveTrackPoints(dto.getPartyId(), dto.getUserId(), lineString);
            }

            // 테스트용 프로세스 강제 종료
//            log.info("🚨서버가 ACK를 보내지 못하고 즉시 사망합니다!");
//            System.exit(1);

            // 2. RabbitMQ에게 ACK 전달해서 큐에서 메세지 지우기
            // false: 일괄처리 하지 않고, 이 메세지만 ACK처리
            channel.basicAck(deliveryTag, false);
            log.info("[ACK 처리 완료] 데이터 안전하게 DB 저장 및 큐에서 제거됨");

        } catch (Exception e) {
            log.error("[메시지 처리 실패] 원인: {}", e.getMessage());
            log.error("[실패 페이로드] Party: {}, User: {}, Locations: {}",
                    dto.getPartyId(), dto.getUserId(), dto.getLocations());

            // 3. 에러 발생 시, RabbitMQ에게 NACK 전달
            // b: 일괄처리 하지 않고, 이 메세지만 NACK 처리
            // 무한 루프 방지를 위해서 b1(다시 큐에 넣을지 여부)를 false
            channel.basicNack(deliveryTag,false,false);
        }
    }

}
