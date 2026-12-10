package dev.minechase.core.rest.config;

import lombok.Getter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@Getter
public class RedisConfig {

    @Value("${app.redis.channel}")
    private String channel;
    @Value("${app.redis.host}")
    private String host;
    @Value("${app.redis.port}")
    private int port;

    @Value("${app.redis.auth.username}")
    private String authUsername;
    @Value("${app.redis.auth.password}")
    private String authPassword;
    @Value("${app.redis.backend-channel-id}")
    private int backendId;
    @Value("${app.redis.channel-id}")
    private int databaseId;

}
