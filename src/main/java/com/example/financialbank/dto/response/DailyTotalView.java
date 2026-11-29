package com.example.financialbank.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailyTotalView(LocalDate date, BigDecimal total) {}
