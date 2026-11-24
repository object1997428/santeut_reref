package com.santeut.santeut.hiking.repository;


import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Repository
public class HikingRedisListRepository {

    private final RedisTemplate<String, Object> hikingRedisTemplate;

    public HikingRedisListRepository(@Qualifier("hikingRedisTemplate") RedisTemplate<String, Object> hikingRedisTemplate) {
        this.hikingRedisTemplate = hikingRedisTemplate;
    }

    public void addLocation(Integer partyId, Integer userId, Double lat, Double lng){
        String redisKey = HikingRedisKeyGenerator.locationsKey(partyId, userId);
        String locationData = String.format("{\"lat\":%s, \"lng\":%s}", lat, lng);
        hikingRedisTemplate.opsForList().rightPush(redisKey, locationData);
    }

    /**
     * 퇴장할 때 누적된 좌표들을 모으고 List에서 제거
     * 원자성 관리X: 조회 후- 삭제 전에 추가 데이터가 들어와도 등산기록표에 큰 영향을 주지 않기 때문
     */
    public List<String> getAndClearLocations(Integer partyId, Integer userId){
        String redisKey = HikingRedisKeyGenerator.locationsKey(partyId, userId);
        List<Object> locations = hikingRedisTemplate.opsForList().range(redisKey, 0, -1);

        if (locations == null) return null;
        hikingRedisTemplate.delete(HikingRedisKeyGenerator.locationsKey(partyId, userId));

        return locations.stream().map(Object::toString).collect(Collectors.toList());
    }

//    public List<String> getAllLocations(Integer partyId, Integer userId) {
//        String redisKey = HikingRedisKeyGenerator.locationsKey(partyId, userId);
//        List<Object> rawList = hikingRedisTemplate.opsForList().range(redisKey, 0, -1);
//
//        if (rawList == null) return null;
//        return rawList.stream().map(Object::toString).collect(Collectors.toList());
//    }
//
//    public void clearLocations(Integer partyId, Integer userId) {
//        hikingRedisTemplate.delete(HikingRedisKeyGenerator.locationsKey(partyId, userId));
//    }
}
