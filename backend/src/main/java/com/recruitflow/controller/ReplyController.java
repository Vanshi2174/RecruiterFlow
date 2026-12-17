package com.recruitflow.controller;

import com.recruitflow.dto.ApiDtos;
import com.recruitflow.service.ReplyTrackingService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/replies")
public class ReplyController {

    private final ReplyTrackingService replyService;

    public ReplyController(ReplyTrackingService replyService) {
        this.replyService = replyService;
    }

    public record SimulateReplyRequest(Long emailHistoryId, String subject, String bodyPreview) {}

    @GetMapping
    public List<ApiDtos.ReplyResponse> listAll() {
        return replyService.listAll();
    }

    @PostMapping("/sync")
    public ReplyTrackingService.SyncSummary syncImap() {
        return replyService.syncFromGmailImap();
    }

    @PostMapping("/simulate")
    public ApiDtos.ReplyResponse simulate(@RequestBody SimulateReplyRequest req) {
        return replyService.recordManualReply(req.emailHistoryId(), req.subject(), req.bodyPreview());
    }
}
