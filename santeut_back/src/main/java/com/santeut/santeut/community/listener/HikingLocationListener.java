package com.santeut.santeut.community.listener;

import com.santeut.santeut.community.common.GeometryUtil;
import com.santeut.santeut.community.service.PartyService;
import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.locationtech.jts.geom.LineString;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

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
    public void receiveLocationData(HikingUserLocationsDto dto) {
        log.info("[RabbitMQ 수신 완료] Party: {}, User: {}, 데이터 건수: {}",
                dto.getPartyId(), dto.getUserId(), dto.getLocations().size());


        LineString lineString = geometryUtil.toLineString(dto.getLocations());
        if (lineString != null) {
            partyService.saveTrackPoints(dto.getPartyId(), dto.getUserId(), lineString);
        }
    }

}
