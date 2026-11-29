package com.example.financialbank.service;

import com.example.financialbank.dto.request.UpdateIncomeDTO;
import com.example.financialbank.events.EventPublisher;
import com.example.financialbank.events.EventType;
import com.example.financialbank.model.IncomeSetting;
import com.example.financialbank.model.User;
import com.example.financialbank.repository.IncomeSettingRepository;
import com.example.financialbank.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Map;

@Service
@Transactional(readOnly = true)
public class IncomeService {

    private final IncomeSettingRepository incomeSettingRepository;
    private final UserRepository userRepository;
    private final EventPublisher events;
    private final Clock clock;

    public IncomeService(IncomeSettingRepository incomeSettingRepository, UserRepository userRepository,
                         EventPublisher events, Clock clock) {
        this.incomeSettingRepository = incomeSettingRepository;
        this.userRepository = userRepository;
        this.events = events;
        this.clock = clock;
    }

    public BigDecimal getIncome(User user) {
        return incomeSettingRepository.findByUserId(user.getId())
            .map(IncomeSetting::getAverageIncome)
            .orElse(BigDecimal.ZERO);
    }

    @Transactional
    public BigDecimal updateIncome(User user, UpdateIncomeDTO dto) {
        IncomeSetting setting = incomeSettingRepository.findByUserId(user.getId()).orElseGet(() -> {
            IncomeSetting s = new IncomeSetting();
            // Referência pelo id: o User da sessão é uma cópia fora do contexto do JPA.
            s.setUser(userRepository.getReferenceById(user.getId()));
            return s;
        });
        setting.setAverageIncome(dto.averageIncome());
        setting.setDateUpdate(LocalDateTime.now(clock));
        BigDecimal saved = incomeSettingRepository.save(setting).getAverageIncome();
        events.publish(EventType.INCOME_CHANGED, user.getId(), Map.of("averageIncome", saved));
        return saved;
    }
}
