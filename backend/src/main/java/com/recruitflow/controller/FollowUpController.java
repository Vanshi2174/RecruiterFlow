package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.service.FollowUpService;
import com.recruitflow.service.OutreachService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/followups")
public class FollowUpController {

    private final FollowUpService followUpService;
    private final OutreachService outreachService;

    public FollowUpController(FollowUpService followUpService, OutreachService outreachService) {
        this.followUpService = followUpService;
        this.outreachService = outreachService;
    }

    @GetMapping
    public List<ApiDtos.FollowUpResponse> listAll() {
        return followUpService.listAll();
    }

    @GetMapping("/due")
    public List<ApiDtos.EmailHistoryResponse> findDue(@RequestParam(required = false) Integer intervalDays) {
        return followUpService.findDueCandidates(intervalDays, outreachService);
    }

    @PostMapping("/prepare")
    public ApiDtos.FollowUpResponse prepare(@RequestBody ApiDtos.FollowUpPrepareRequest request) {
        return followUpService.prepareFollowUp(request);
    }

    @PostMapping("/send")
    public List<ApiDtos.FollowUpResponse> approveAndSend(@RequestBody ApiDtos.FollowUpSendRequest request) {
        return followUpService.approveAndSend(request);
    }
}
