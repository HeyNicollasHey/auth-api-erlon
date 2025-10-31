package com.example.api_erlon_auth.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.Duration;

@Service
public class RateLimitService {

    @Autowired
    private RedisService redisService;

    private static final int MAX_REQUESTS = 5;
    private static final Duration WINDOW = Duration.ofMinutes(1);

    public boolean isAllowed(String ip) {
        String key = "rate_limit:" + ip;
        String value = redisService.get(key);

        if (value == null) {
            redisService.save(key, "1", WINDOW);
            return true;
        }

        int count = Integer.parseInt(value);
        if (count >= MAX_REQUESTS) {
            return false;
        }

        redisService.save(key, String.valueOf(count + 1), WINDOW);
        return true;
    }
}
