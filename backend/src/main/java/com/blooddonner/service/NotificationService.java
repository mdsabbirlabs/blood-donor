package com.blooddonner.service;

import com.blooddonner.model.Notification;
import com.blooddonner.repo.NotificationRepository;
import java.util.*;
import org.springframework.stereotype.Service;

@Service
public class NotificationService implements Notifier {
    private final NotificationRepository repo;
    public NotificationService(NotificationRepository repo) { this.repo = repo; }

    @Override public void notifyUser(String userId, String message) { repo.save(new Notification(userId, message)); }

    public List<Notification> forUser(String userId) {
        List<Notification> list = new ArrayList<>();
        for (Notification n : repo.findAll()) if (n.getUserId().equals(userId)) list.add(n);
        list.sort(Comparator.comparing(Notification::getCreatedAt).reversed());
        return list;
    }
    public void markAllRead(String userId) {
        forUser(userId).forEach(n -> { n.setRead(true); repo.save(n); });
    }
}
