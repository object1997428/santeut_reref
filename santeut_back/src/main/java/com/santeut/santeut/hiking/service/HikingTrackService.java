package com.santeut.santeut.hiking.service;

import com.santeut.santeut.hiking.dto.HikingUserLocationsDto;
import com.santeut.santeut.hiking.repository.HikingRedisListRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HikingTrackService {

    private final HikingRedisListRepository hikingRedisListRepository;
    private final RabbitTemplate rabbitTemplate;

    public void saveLocation(Integer partyId, Integer userId, Double lat, Double lng){
        hikingRedisListRepository.addLocation(partyId,userId,lat,lng);
        log.info("[Redis 저장] Party: {}, User: {}, Lat: {}, Lng: {}", partyId, userId, lat, lng);
    }

    public List<String> getAndClearLocations(Integer partyId, Integer userId) {
        List<String> locationList = hikingRedisListRepository.getAndClearLocations(partyId,userId);
        return locationList;
    }

    public void moveToDb(Integer partyId, Integer userId){
        List<String> locations = getAndClearLocations(partyId, userId);
        if (locations == null || locations.isEmpty()) {
            return;
        }

        HikingUserLocationsDto dto = HikingUserLocationsDto.builder()
                .partyId(partyId)
                .userId(userId)
                .locations(locations)
                .build();

        // RabbitMQ 브로커를 통해 남은 구독자들에게 퇴장 알림 발송
        rabbitTemplate.convertAndSend("santeut.hiking.topic", "location.save", dto);
        log.info("[RabbitMQ 전송 완료] Party: {}, User: {}, 큐 적재 완료", partyId, userId);
    }

}
