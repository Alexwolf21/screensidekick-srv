package com.screensidekick.core.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.screensidekick.core.catalog.dto.MediaDetailDto;
import com.screensidekick.core.catalog.dto.MediaSummaryDto;
import com.screensidekick.core.catalog.dto.TVSeasonDto;
import org.springframework.boot.autoconfigure.cache.RedisCacheManagerBuilderCustomizer;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.serializer.Jackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.List;

@Configuration
@EnableCaching
public class CacheConfig {

    @Bean
    public RedisCacheManagerBuilderCustomizer redisCacheManagerBuilderCustomizer() {
        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        var searchType = mapper.getTypeFactory().constructCollectionType(List.class, MediaSummaryDto.class);
        var searchSerializer = new Jackson2JsonRedisSerializer<List<MediaSummaryDto>>(mapper, searchType);
        var detailSerializer = new Jackson2JsonRedisSerializer<>(mapper, MediaDetailDto.class);
        var seasonSerializer = new Jackson2JsonRedisSerializer<>(mapper, TVSeasonDto.class);

        RedisCacheConfiguration baseConfig = RedisCacheConfiguration.defaultCacheConfig()
                .disableCachingNullValues()
                .entryTtl(Duration.ofHours(1));

        return builder -> builder
                .withCacheConfiguration("catalog:search",
                        baseConfig.entryTtl(Duration.ofMinutes(15))
                                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(searchSerializer)))
                .withCacheConfiguration("catalog:details",
                        baseConfig.entryTtl(Duration.ofHours(6))
                                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(detailSerializer)))
                .withCacheConfiguration("catalog:season",
                        baseConfig.entryTtl(Duration.ofHours(6))
                                .serializeValuesWith(RedisSerializationContext.SerializationPair.fromSerializer(seasonSerializer)));
    }
}
