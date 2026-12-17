package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.integration.gemini.GeminiClientService;
import com.recruitflow.service.SettingsService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/settings")
public class SettingsController {

    private final SettingsService settingsService;
    private final GeminiClientService geminiClientService;

    public SettingsController(SettingsService settingsService, GeminiClientService geminiClientService) {
        this.settingsService = settingsService;
        this.geminiClientService = geminiClientService;
    }

    public record SettingsOverview(
            List<ApiDtos.IntegrationSettingDto> settings,
            boolean geminiConfigured
    ) {}

    @GetMapping
    public SettingsOverview getAll() {
        String geminiKey = settingsService.getRawValue(SettingsService.KEY_GEMINI_API_KEY, "");
        return new SettingsOverview(
                settingsService.getAllMasked(),
                geminiClientService.isConfigured(geminiKey)
        );
    }

    @PutMapping
    public SettingsOverview update(@RequestBody ApiDtos.SettingUpdateRequest request) {
        settingsService.updateSettings(request.settings());
        return getAll();
    }
}
