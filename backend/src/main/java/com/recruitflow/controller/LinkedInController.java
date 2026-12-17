package com.recruitflow.controller;

import com.recruitflow.integration.linkedin.LinkedInSessionService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/linkedin")
public class LinkedInController {

    private final LinkedInSessionService sessionService;

    public LinkedInController(LinkedInSessionService sessionService) {
        this.sessionService = sessionService;
    }

    @GetMapping("/status")
    public LinkedInSessionService.SessionStatus status() {
        return sessionService.getStatus();
    }

    @PostMapping("/connect")
    public LinkedInSessionService.SessionStatus connect() {
        return sessionService.startInteractiveSetup();
    }

    @PostMapping("/disconnect")
    public LinkedInSessionService.SessionStatus disconnect() {
        return sessionService.disconnect();
    }
}
