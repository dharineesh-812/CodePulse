package com.codepulse.core.integration.auth;

import com.codepulse.core.config.CoreProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

@Configuration
public class AuthRestClientConfig {

    @Bean
    public RestClient authRestClient(RestClient.Builder builder, CoreProperties properties) {
        CoreProperties.AuthServiceClientProperties cfg = properties.authService();
        Duration connectTimeout = cfg.connectTimeout() == null ? Duration.ofSeconds(3) : cfg.connectTimeout();
        Duration readTimeout = cfg.readTimeout() == null ? Duration.ofSeconds(5) : cfg.readTimeout();

        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);

        return builder
                .baseUrl(cfg.baseUrl())
                .requestFactory(factory)
                .build();
    }
}
