package com.example.financialbank.controller;

import com.example.financialbank.dto.request.SaveRecurringDTO;
import com.example.financialbank.dto.response.RecurringView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.RecurringService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/finance/recurring")
public class RecurringController {

    private final RecurringService recurringService;

    public RecurringController(RecurringService recurringService) {
        this.recurringService = recurringService;
    }

    @GetMapping
    public List<RecurringView> list(@AuthenticationPrincipal User user) {
        return recurringService.list(user);
    }

    @PostMapping
    public ResponseEntity<RecurringView> create(@AuthenticationPrincipal User user, @Valid @RequestBody SaveRecurringDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(recurringService.create(user, dto));
    }

    @PutMapping("/{id}")
    public RecurringView update(@AuthenticationPrincipal User user, @PathVariable Long id,
                                @Valid @RequestBody SaveRecurringDTO dto) {
        return recurringService.update(user, id, dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal User user, @PathVariable Long id) {
        recurringService.delete(user, id);
        return ResponseEntity.noContent().build();
    }
}
