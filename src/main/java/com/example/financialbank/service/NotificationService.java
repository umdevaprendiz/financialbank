package com.example.financialbank.service;

import com.example.financialbank.dto.response.NotificationView;
import com.example.financialbank.dto.response.PageView;
import com.example.financialbank.exception.BusinessException;
import com.example.financialbank.model.Notification;
import com.example.financialbank.repository.NotificationRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional(readOnly = true)
public class NotificationService {

    // Tipos (texto livre no banco; o front escolhe o ícone por eles).
    public static final String INCOME_ALERT = "INCOME_ALERT";
    public static final String BUDGET_ALERT = "BUDGET_ALERT";
    public static final String RECURRING_REMINDER = "RECURRING_REMINDER";
    public static final String RECURRING_POSTED = "RECURRING_POSTED";
    public static final String MONTH_CLOSED = "MONTH_CLOSED";

    private final NotificationRepository repository;
    private final NotificationStream stream;
    private final Clock clock;

    public NotificationService(NotificationRepository repository, NotificationStream stream, Clock clock) {
        this.repository = repository;
        this.stream = stream;
        this.clock = clock;
    }

    // Cria a notificação (se ainda não existe uma com a mesma dedupeKey) e, quando a
    // transação confirmar, empurra para as abas abertas da pessoa.
    // Chamado por consumidores de eventos e tarefas agendadas, sempre numa transação.
    @Transactional
    public Optional<NotificationView> notify(Long userId, String type, String title, String body,
                                             String link, String dedupeKey) {
        if (dedupeKey != null && repository.existsByUserIdAndDedupeKey(userId, dedupeKey)) {
            return Optional.empty();
        }
        Notification n = new Notification();
        n.setUserId(userId);
        n.setType(type);
        n.setTitle(title);
        n.setBody(body);
        n.setLink(link);
        n.setDedupeKey(dedupeKey);
        n.setCreatedAt(LocalDateTime.now(clock));
        NotificationView view = NotificationView.of(repository.save(n));

        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    stream.push(userId, view);
                }
            });
        } else {
            stream.push(userId, view);
        }
        return Optional.of(view);
    }

    public PageView<NotificationView> list(Long userId, int page, int size) {
        if (page < 0 || size < 1 || size > 50) throw new BusinessException("Paginação inválida.");
        return PageView.of(repository.findByUserIdOrderByIdDesc(userId, PageRequest.of(page, size)).map(NotificationView::of));
    }

    public long unreadCount(Long userId) {
        return repository.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationView markRead(Long userId, Long id) {
        Notification n = repository.findByIdAndUserId(id, userId)
            .orElseThrow(() -> new EntityNotFoundException("Notificação não encontrada."));
        if (n.getReadAt() == null) n.setReadAt(LocalDateTime.now(clock));
        return NotificationView.of(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return repository.markAllRead(userId, LocalDateTime.now(clock));
    }
}
