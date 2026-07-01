package com.santeut.santeut.community.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.repository.configuration.EnableRedisRepositories;
import org.springframework.data.redis.serializer.*;

import java.time.Duration;

@Configuration
@EnableRedisRepositories(basePackages = "com.santeut.santeut.community.repository")
public class CommunityRedisConfig {

    @Value("${spring.data.redis.community.port}")
    private int port;

    @Bean
    public RedisConnectionFactory communityRedisConnectionFactory() {
        return new LettuceConnectionFactory("localhost", port);
    }

    @Bean(name = "redisTemplate")
    @Primary
    public RedisTemplate<String, Object> communityRedisTemplate(RedisConnectionFactory communityRedisConnectionFactory) {
        RedisTemplate<String, Object> template = new RedisTemplate<>();
        template.setConnectionFactory(communityRedisConnectionFactory);

        // String 기반 직렬화 설정
        template.setKeySerializer(new StringRedisSerializer());
        template.setValueSerializer(new StringRedisSerializer());
        template.setHashKeySerializer(new StringRedisSerializer());
        template.setHashValueSerializer(new StringRedisSerializer());

        template.afterPropertiesSet();
        return template;
    }

    @Bean(name = "communityCacheManager")
    public CacheManager communityCacheManager(RedisConnectionFactory communityRedisConnectionFactory) {
        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofDays(30))
                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(new StringRedisSerializer()));

        return RedisCacheManager.builder(communityRedisConnectionFactory)
                .cacheDefaults(config)
                .build();
    }
}
