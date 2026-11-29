package com.example.financialbank.dto.response;

import com.example.financialbank.model.Notification;

import java.time.LocalDateTime;

public record NotificationView(Long id, String type, String title, String body, String link,
                               LocalDateTime createdAt, boolean read) {

    public static NotificationView of(Notification n) {
        return new NotificationView(n.getId(), n.getType(), n.getTitle(), n.getBody(), n.getLink(),
            n.getCreatedAt(), n.getReadAt() != null);
    }
}
