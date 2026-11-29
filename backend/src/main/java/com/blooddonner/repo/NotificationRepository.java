package com.blooddonner.repo;

import com.blooddonner.model.Notification;
import org.springframework.stereotype.Component;

@Component
public class NotificationRepository extends JsonFileRepository<Notification> {
    public NotificationRepository() { super("notifications", Notification.class); }
}
