package com.example.sample;

import io.github.tanvi958.ratelimiter.RateLimit;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HelloController {

    @Value("${server.port}")
    private String port;

    @RateLimit(tenant = "free", keyHeader = "X-API-Key")
    @GetMapping("/hello")
    public String hello() {
        return "hello from port " + port;
    }
}
