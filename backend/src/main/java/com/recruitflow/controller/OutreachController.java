package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.entity.EmailHistory;
import com.recruitflow.service.OutreachService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/outreach")
public class OutreachController {

    private final OutreachService outreachService;

    public OutreachController(OutreachService outreachService) {
        this.outreachService = outreachService;
    }

    @GetMapping("/history")
    public List<ApiDtos.EmailHistoryResponse> history(
            @RequestParam(required = false) Long candidateId,
            @RequestParam(required = false) EmailHistory.Status status
    ) {
        return outreachService.listHistory(candidateId, status);
    }

    @PostMapping("/prepare")
    public ApiDtos.EmailHistoryResponse prepare(@RequestBody ApiDtos.OutreachPrepareRequest request) {
        return outreachService.prepareDraft(request);
    }

    @PostMapping("/send")
    public List<ApiDtos.EmailHistoryResponse> approveAndSend(@RequestBody ApiDtos.OutreachSendRequest request) {
        return outreachService.approveAndSend(request);
    }
}
