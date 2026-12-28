package com.codepulse.core.integration.geeksforgeeks.client;

import com.codepulse.core.integration.common.ExternalApiException;
import com.codepulse.core.integration.common.ExternalCallExecutor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeeksForGeeksClient {

    private final RestClient restClient;
    private final ExternalCallExecutor executor;

    public GeeksForGeeksClient(
            @Qualifier("gfgRestClient") RestClient restClient,
            @Qualifier("gfgExecutor") ExternalCallExecutor executor
    ) {
        this.restClient = restClient;
        this.executor = executor;
    }

    public String fetchPotdPageHtml() {
        return executor.execute(() -> {
            String html = restClient.get()
                    .accept(MediaType.TEXT_HTML, MediaType.ALL)
                    .retrieve()
                    .body(String.class);
            if (html == null || html.isBlank()) {
                throw new ExternalApiException("INVALID_RESPONSE", "GeeksforGeeks returned empty content", false, null);
            }
            return html;
        });
    }
}
