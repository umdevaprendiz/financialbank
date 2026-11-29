package com.example.financialbank.controller;

import com.example.financialbank.dto.response.NotificationView;
import com.example.financialbank.dto.response.PageView;
import com.example.financialbank.model.User;
import com.example.financialbank.service.NotificationService;
import com.example.financialbank.service.NotificationStream;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    private final NotificationService notificationService;
    private final NotificationStream stream;

    public NotificationController(NotificationService notificationService, NotificationStream stream) {
        this.notificationService = notificationService;
        this.stream = stream;
    }

    @GetMapping
    public PageView<NotificationView> list(@AuthenticationPrincipal User user,
                                           @RequestParam(defaultValue = "0") int page,
                                           @RequestParam(defaultValue = "15") int size) {
        return notificationService.list(user.getId(), page, size);
    }

    @GetMapping("/unread-count")
    public Map<String, Long> unreadCount(@AuthenticationPrincipal User user) {
        return Map.of("count", notificationService.unreadCount(user.getId()));
    }

    @PatchMapping("/{id}/read")
    public NotificationView markRead(@AuthenticationPrincipal User user, @PathVariable Long id) {
        return notificationService.markRead(user.getId(), id);
    }

    @PostMapping("/read-all")
    public Map<String, Integer> markAllRead(@AuthenticationPrincipal User user) {
        return Map.of("updated", notificationService.markAllRead(user.getId()));
    }

    // Server-Sent Events: o navegador abre com EventSource e recebe cada notificação nova
    // ("event: notification") assim que ela é criada. Leva o cookie de sessão como as outras rotas.
    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter stream(@AuthenticationPrincipal User user) {
        return stream.subscribe(user.getId());
    }
}
