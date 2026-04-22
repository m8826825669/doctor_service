package com.doctorfinder.doctor.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;

import java.time.Duration;
import java.util.Map;

import com.fasterxml.jackson.annotation.JsonTypeInfo;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.springframework.data.redis.serializer.GenericJackson2JsonRedisSerializer;
import org.springframework.data.redis.serializer.RedisSerializationContext;
import org.springframework.data.redis.cache.RedisCacheConfiguration;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import java.time.Duration;
@Configuration
@EnableCaching
public class CacheConfig {
/*
    @Value("${app.cache.doctor-ttl-minutes:10}")
    private long doctorTtlMinutes;

    @Value("${app.cache.slot-ttl-minutes:5}")
    private long slotTtlMinutes;

    @Bean
    public CacheManager cacheManager(RedisConnectionFactory factory) {
        RedisCacheConfiguration defaultConfig = RedisCacheConfiguration.defaultCacheConfig()
                .entryTtl(Duration.ofMinutes(doctorTtlMinutes))
                .serializeValuesWith(RedisSerializationContext.SerializationPair
                        .fromSerializer(new GenericJackson2JsonRedisSerializer()))
                .disableCachingNullValues();

        return RedisCacheManager.builder(factory)
                .cacheDefaults(defaultConfig)
                .withCacheConfiguration("doctor-profiles",
                        defaultConfig.entryTtl(Duration.ofMinutes(doctorTtlMinutes)))
                .withCacheConfiguration("available-slots",
                        defaultConfig.entryTtl(Duration.ofMinutes(slotTtlMinutes)))
                .build();
    }
    */
	 @Bean
	    public RedisCacheManager cacheManager(RedisConnectionFactory connectionFactory) {
	        ObjectMapper mapper = new ObjectMapper();
	        mapper.registerModule(new JavaTimeModule());
	        mapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
	        mapper.activateDefaultTyping(
	            mapper.getPolymorphicTypeValidator(),
	            ObjectMapper.DefaultTyping.NON_FINAL,
	            JsonTypeInfo.As.PROPERTY
	        );

	        GenericJackson2JsonRedisSerializer serializer =
	            new GenericJackson2JsonRedisSerializer(mapper);

	        RedisCacheConfiguration config = RedisCacheConfiguration.defaultCacheConfig()
	            .entryTtl(Duration.ofMinutes(30))
	            .serializeValuesWith(
	                RedisSerializationContext.SerializationPair.fromSerializer(serializer)
	            );

	        return RedisCacheManager.builder(connectionFactory)
	            .cacheDefaults(config)
	            .build();
	    }
}
