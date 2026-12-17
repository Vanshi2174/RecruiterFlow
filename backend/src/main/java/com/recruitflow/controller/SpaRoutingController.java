package com.recruitflow.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Forwards React Router SPA paths to index.html when served directly by Spring Boot.
 */
@Controller
public class SpaRoutingController {

    @GetMapping({
            "/",
            "/overview",
            "/linkedin",
            "/gmail",
            "/jobs",
            "/recruiters",
            "/candidates",
            "/resumes",
            "/outreach",
            "/followups",
            "/replies",
            "/analytics",
            "/settings"
    })
    public String forwardToIndex() {
        return "forward:/index.html";
    }
}
