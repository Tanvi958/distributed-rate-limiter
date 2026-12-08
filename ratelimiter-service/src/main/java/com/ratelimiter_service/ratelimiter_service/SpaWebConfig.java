package com.ratelimiter_service.ratelimiter_service;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;
import org.springframework.web.servlet.resource.PathResourceResolver;

import java.io.IOException;
import java.util.List;

@Configuration
public class SpaWebConfig implements WebMvcConfigurer {

    private static final List<String> API_PREFIXES = List.of(
            "v1/", "actuator/", "fixed-lua/", "token-bucket/",
            "sliding-log/", "sliding-counter/", "naive/",
            "safe/", "skew/", "redis-time/"
    );

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .resourceChain(true)
                .addResolver(new PathResourceResolver() {
                    @Override
                    protected Resource getResource(String resourcePath, Resource location) throws IOException {
                        Resource requested = location.createRelative(resourcePath);
                        if (requested.exists() && requested.isReadable()) {
                            return requested;
                        }
                        if (isApiOrAssetPath(resourcePath)) {
                            return null;
                        }
                        ClassPathResource index = new ClassPathResource("/static/index.html");
                        return index.exists() ? index : null;
                    }
                });
    }

    private boolean isApiOrAssetPath(String resourcePath) {
        if (resourcePath.startsWith("assets/") || resourcePath.contains(".")) {
            return true;
        }
        return API_PREFIXES.stream().anyMatch(resourcePath::startsWith);
    }
}
