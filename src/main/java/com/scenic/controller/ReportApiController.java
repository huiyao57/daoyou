package com.scenic.controller;

import com.scenic.service.InteractionLogService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/report")
public class ReportApiController {

    @Autowired
    private InteractionLogService interactionLogService;

    @GetMapping("/hot-questions")
    public List<Map<String, Object>> getHotQuestions() {
        return interactionLogService.getHotQuestionTop5();
    }

    @GetMapping("/emotion-count")
    public List<Map<String, Object>> getEmotionCount() {
        return interactionLogService.getEmotionCount();
    }

    @GetMapping("/today-count")
    public Map<String, Object> getTodayCount() {
        int count = interactionLogService.getTodayCount();
        return Map.of("count", count, "date", java.time.LocalDate.now().toString());
    }

    @GetMapping("/full-report")
    public Map<String, Object> getFullReport() {
        return interactionLogService.buildReport();
    }
}
