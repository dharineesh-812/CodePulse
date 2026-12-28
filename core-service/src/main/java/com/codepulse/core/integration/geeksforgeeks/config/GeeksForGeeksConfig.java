package com.codepulse.core.integration.geeksforgeeks.config;

import com.codepulse.core.config.IntegrationProperties;
import com.codepulse.core.integration.common.ExternalCallExecutor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Clock;

@Configuration
public class GeeksForGeeksConfig {

    @Bean
    @Qualifier("gfgRestClient")
    public RestClient gfgRestClient(RestClient.Builder builder, IntegrationProperties properties) {
        IntegrationProperties.PlatformConfig cfg = properties.geeksforgeeks();
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(cfg.effectiveConnectTimeout());
        factory.setReadTimeout(cfg.effectiveReadTimeout());
        return builder
                .baseUrl(cfg.baseUrl())
                .requestFactory(factory)
                .build();
    }

    @Bean
    @Qualifier("gfgExecutor")
    public ExternalCallExecutor gfgExecutor(IntegrationProperties properties, Clock clock) {
        return new ExternalCallExecutor("GeeksforGeeks", properties.geeksforgeeks(), clock);
    }
}
