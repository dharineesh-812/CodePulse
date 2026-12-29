package com.codepulse.core.email.controller;

import com.codepulse.core.email.service.UnsubscribeService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/subscriptions/unsubscribe")
public class UnsubscribeController {

    private final UnsubscribeService unsubscribeService;

    public UnsubscribeController(UnsubscribeService unsubscribeService) {
        this.unsubscribeService = unsubscribeService;
    }

    /**
     * Read-only inspection so automated email link scanners cannot accidentally unsubscribe users.
     */
    @GetMapping
    public ResponseEntity<UnsubscribeService.UnsubscribeInfoDto> inspect(@RequestParam String token) {
        return ResponseEntity.ok(unsubscribeService.inspectToken(token));
    }

    /**
     * Confirms platform-specific unsubscribe (supports JSON body or RFC 8058 one-click query param).
     */
    @PostMapping
    public ResponseEntity<UnsubscribeService.UnsubscribeInfoDto> confirm(
            @RequestParam(required = false) String token,
            @RequestBody(required = false) Map<String, String> body
    ) {
        String effectiveToken = token;
        if ((effectiveToken == null || effectiveToken.isBlank()) && body != null) {
            effectiveToken = body.get("token");
        }
        return ResponseEntity.ok(unsubscribeService.confirmUnsubscribe(effectiveToken));
    }
}
