package com.santeut.santeut.hiking.service;

import com.santeut.santeut.hiking.repository.HikingRedisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class HikingTrackService {

    private final HikingRedisRepository hikingRedisRepository;

    public void saveLocation(Integer partyId, Integer userId, Double lat, Double lng){
        hikingRedisRepository.addLocation(partyId,userId,lat,lng);
        log.info("[Redis 저장] Party: {}, User: {}, Lat: {}, Lng: {}", partyId, userId, lat, lng);
    }

    public List<String> getAndClearLocations(Integer partyId, Integer userId) {
        List<String> locationList = hikingRedisRepository.getAllLocations(partyId, userId);
        hikingRedisRepository.clearLocations(partyId, userId);
        return locationList;
    }
}
