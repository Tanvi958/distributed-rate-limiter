package io.github.tanvi958.ratelimiter;

import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

public class RateLimitClient {

    public record Result(boolean allowed, long retryAfterSeconds, boolean degraded) {}

    private final RestClient restClient;
    private final boolean failClosed;

    public RateLimitClient(RateLimitClientProperties properties) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(properties.getConnectTimeoutMs());
        factory.setReadTimeout(properties.getReadTimeoutMs());
        this.restClient = RestClient.builder()
                .baseUrl(properties.getBaseUrl())
                .requestFactory(factory)
                .build();
        this.failClosed = "closed".equalsIgnoreCase(properties.getFailMode());
    }

    public Result check(String tenant, String key) {
        try {
            return restClient.get()
                    .uri("/v1/check/{tenant}/{key}", tenant, key)
                    .exchange((request, response) -> {
                        int code = response.getStatusCode().value();
                        if (code == 200) {
                            return new Result(true, 0, false);
                        }
                        if (code == 429) {
                            return new Result(false, parseSeconds(response.getHeaders().getFirst("Retry-After")), false);
                        }
                        if (code == 503) {
                            return new Result(false, 1, true);
                        }
                        return degraded();
                    });
        } catch (RuntimeException e) {
            return degraded();
        }
    }

    private Result degraded() {
        return new Result(!failClosed, 1, true);
    }

    private long parseSeconds(String value) {
        try {
            return value == null ? 1 : Math.max(1, Long.parseLong(value.trim()));
        } catch (NumberFormatException e) {
            return 1;
        }
    }
}
