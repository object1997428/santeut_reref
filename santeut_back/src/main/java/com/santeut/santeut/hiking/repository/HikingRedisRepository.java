package com.santeut.santeut.hiking.repository;


import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.stream.Collectors;


@Slf4j
@Repository
public class HikingRedisRepository {

    private final RedisTemplate<String, Object> hikingRedisTemplate;

    public HikingRedisRepository(@Qualifier("hikingRedisTemplate") RedisTemplate<String, Object> hikingRedisTemplate) {
        this.hikingRedisTemplate = hikingRedisTemplate;
    }

    public void addLocation(Integer partyId, Integer userId, Double lat, Double lng){
        String redisKey = generateKey(partyId, userId);
        String locationData = String.format("{\"lat\":%s, \"lng\":%s}", lat, lng);
        hikingRedisTemplate.opsForList().rightPush(redisKey, locationData);
    }

    public List<String> getAllLocations(Integer partyId, Integer userId) {
        String redisKey = generateKey(partyId, userId);
        List<Object> rawList = hikingRedisTemplate.opsForList().range(redisKey, 0, -1);

        if (rawList == null) return null;
        return rawList.stream().map(Object::toString).collect(Collectors.toList());
    }

    public void clearLocations(Integer partyId, Integer userId) {
        hikingRedisTemplate.delete(generateKey(partyId, userId));
    }

    private String generateKey(Integer partyId, Integer userId){
        return "party:" + partyId + ":user:" + userId + ":locations";
    }
}
