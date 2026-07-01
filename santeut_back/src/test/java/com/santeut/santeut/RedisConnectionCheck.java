package com.santeut.santeut;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.RedisTemplate;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
public class RedisConnectionCheck {

    @Autowired
    @Qualifier("redisTemplate") // Community Redis
    private RedisTemplate<String, Object> communityTemplate;

    @Autowired
    @Qualifier("hikingRedisTemplate") // Hiking Redis
    private RedisTemplate<String, Object> hikingTemplate;

    @Test
    void checkConnections() {
        // 1. Community Redis에 값 넣고 빼보기
        communityTemplate.opsForValue().set("hello", "community");
        String commResult = (String) communityTemplate.opsForValue().get("hello");
        System.out.println(">>> Community Redis 연결 성공: " + commResult);
        assertThat(commResult).isEqualTo("community");

        // 2. Hiking Redis에 값 넣고 빼보기
        hikingTemplate.opsForValue().set("hello", "hiking");
        String hikeResult = (String) hikingTemplate.opsForValue().get("hello");
        System.out.println(">>> Hiking Redis 연결 성공: " + hikeResult);
        assertThat(hikeResult).isEqualTo("hiking");
    }
}
