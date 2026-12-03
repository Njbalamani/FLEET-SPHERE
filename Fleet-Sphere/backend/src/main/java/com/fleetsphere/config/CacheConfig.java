package com.fleetsphere.config;

import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.Map;

@Configuration
@Profile("!test")
public class CacheConfig {

    @Bean
    @org.springframework.boot.autoconfigure.condition.ConditionalOnProperty(
            name = "fleet.cache.type", havingValue = "redis")
    public RedisCacheManagerBuilderCustomizer fleetCacheCustomizer() {
        RedisCacheConfiguration defaults = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(10))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()));
        return builder -> builder
                .cacheDefaults(defaults)
                .withCacheConfiguration("fleet-analytics", defaults.entryTtl(Duration.ofMinutes(2)))
                .withCacheConfiguration("vehicles", defaults.entryTtl(Duration.ofMinutes(5)))
                .withCacheConfiguration("drivers", defaults.entryTtl(Duration.ofMinutes(5)));
    }
}
