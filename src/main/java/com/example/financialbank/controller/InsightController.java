package com.example.financialbank.controller;

import com.example.financialbank.dto.response.InsightView;
import com.example.financialbank.dto.response.MonthSummaryRecordView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.InsightService;
import com.example.financialbank.service.MonthCloseService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Clock;
import java.util.List;

// Observações automáticas sobre o mês e os resumos guardados no fechamento de cada mês.
@RestController
@RequestMapping("/api/finance")
public class InsightController {

    private final InsightService insightService;
    private final MonthCloseService monthCloseService;
    private final Clock clock;

    public InsightController(InsightService insightService, MonthCloseService monthCloseService, Clock clock) {
        this.insightService = insightService;
        this.monthCloseService = monthCloseService;
        this.clock = clock;
    }

    @GetMapping("/insights")
    public List<InsightView> insights(@AuthenticationPrincipal User user, @RequestParam(required = false) String month) {
        return insightService.insights(user, MonthParam.parse(month, clock));
    }

    @GetMapping("/month-summaries")
    public List<MonthSummaryRecordView> summaries(@AuthenticationPrincipal User user) {
        return monthCloseService.list(user);
    }

    @GetMapping("/month-summaries/{month}")
    public MonthSummaryRecordView summary(@AuthenticationPrincipal User user, @PathVariable String month) {
        return monthCloseService.get(user, MonthParam.parse(month, clock));
    }
}
