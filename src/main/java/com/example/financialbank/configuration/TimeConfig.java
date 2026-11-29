package com.example.financialbank.configuration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

// Relógio único da aplicação. "Que mês é agora" e a data de cada gasto saem daqui,
// no fuso de app.time-zone (APP_TIME_ZONE). Sem isso, valia o fuso do servidor: num
// container em UTC, um gasto às 22h do dia 31 em Brasília caía no mês seguinte.
@Configuration
public class TimeConfig {

    @Bean
    public Clock clock(@Value("${app.time-zone}") String zone) {
        return Clock.system(ZoneId.of(zone));
    }
}
