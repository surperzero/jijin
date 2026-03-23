package com.xianmu.ai.controller;

import com.xianmu.ai.entity.AiChatMessage;
import com.xianmu.ai.entity.AiChatSession;
import com.xianmu.ai.entity.AiQuota;
import com.xianmu.ai.entity.AiReport;
import com.xianmu.ai.service.AiChatService;
import com.xianmu.ai.service.AiReportService;
import com.xianmu.common.result.R;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiChatService aiChatService;
    private final AiReportService aiReportService;

    @PostMapping("/diagnose/portfolio/{id}")
    public R<AiReport> diagnose(@RequestHeader("X-User-Id") Long userId, @PathVariable Long id) {
        return R.ok(aiReportService.diagnosePortfolio(userId, id));
    }

    @GetMapping("/diagnose/report/{id}")
    public R<AiReport> getReport(@PathVariable Long id) {
        AiReport r = aiReportService.getReport(id);
        return r != null ? R.ok(r) : R.fail("报告不存在");
    }

    @PostMapping("/chat")
    public R<AiChatMessage> chat(@RequestHeader("X-User-Id") Long userId, @RequestBody Map<String, Object> body) {
        Long sessionId = body.get("sessionId") != null ? Long.parseLong(body.get("sessionId").toString()) : null;
        return R.ok(aiChatService.chat(userId, sessionId, (String) body.get("message")));
    }

    @GetMapping("/chat/sessions")
    public R<List<AiChatSession>> listSessions(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(aiChatService.listSessions(userId));
    }

    @GetMapping("/chat/history/{sessionId}")
    public R<List<AiChatMessage>> chatHistory(@PathVariable Long sessionId) {
        return R.ok(aiChatService.getHistory(sessionId));
    }

    @GetMapping("/quota")
    public R<AiQuota> getQuota(@RequestHeader("X-User-Id") Long userId) {
        return R.ok(aiChatService.getQuota(userId));
    }
}
