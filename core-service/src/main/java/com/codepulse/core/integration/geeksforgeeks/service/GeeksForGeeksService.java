package com.codepulse.core.integration.geeksforgeeks.service;

import com.codepulse.core.config.IntegrationProperties;
import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.InMemoryTtlCache;
import com.codepulse.core.integration.common.NormalizedDailyQuestion;
import com.codepulse.core.integration.geeksforgeeks.client.GeeksForGeeksClient;
import com.codepulse.core.integration.geeksforgeeks.mapper.GeeksForGeeksMapper;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class GeeksForGeeksService {

    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");

    private final GeeksForGeeksClient client;
    private final GeeksForGeeksMapper mapper;
    private final IntegrationProperties properties;
    private final Clock clock;
    private final InMemoryTtlCache<NormalizedDailyQuestion> dailyCache;

    public GeeksForGeeksService(
            GeeksForGeeksClient client,
            GeeksForGeeksMapper mapper,
            IntegrationProperties properties,
            Clock clock
    ) {
        this.client = client;
        this.mapper = mapper;
        this.properties = properties;
        this.clock = clock;
        this.dailyCache = new InMemoryTtlCache<>(properties.geeksforgeeks().effectiveCacheTtl(), clock);
    }

    public boolean isEnabled() {
        return properties.geeksforgeeks().enabled();
    }

    public NormalizedDailyQuestion fetchDailyQuestion() {
        if (!isEnabled()) {
            throw new ExternalApiException("INTEGRATION_DISABLED", "GeeksforGeeks integration is disabled", false, null);
        }
        LocalDate todayIst = LocalDate.now(clock.withZone(IST));
        return dailyCache.getOrLoad("potd:" + todayIst, () ->
                mapper.mapPotdHtml(client.fetchPotdPageHtml(), todayIst)
        );
    }
}
