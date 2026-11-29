package com.example.financialbank.controller;

import com.example.financialbank.dto.response.MonthTotalView;
import com.example.financialbank.dto.response.SpendingView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.SpendingService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/finance/spending")
public class SpendingController {

    private final SpendingService spendingService;
    private final Clock clock;

    public SpendingController(SpendingService spendingService, Clock clock) {
        this.spendingService = spendingService;
        this.clock = clock;
    }

    // ?from=2026-11-01&to=2026-11-30 (datas inclusivas)
    @GetMapping
    public SpendingView getSpending(@AuthenticationPrincipal User user,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                    @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return spendingService.getSpending(user, from, to);
    }

    // ?months=6&until=2026-11 (sem until: até o mês atual)
    @GetMapping("/evolution")
    public List<MonthTotalView> getEvolution(@AuthenticationPrincipal User user,
                                             @RequestParam(defaultValue = "6") int months,
                                             @RequestParam(required = false) String until) {
        return spendingService.getEvolution(user, MonthParam.parse(until, clock), months);
    }
}
