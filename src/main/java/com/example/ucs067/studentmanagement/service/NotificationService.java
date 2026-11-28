package com.example.ucs067.studentmanagement.service;

import java.util.List;

import com.example.ucs067.studentmanagement.entity.Notification;
import com.example.ucs067.studentmanagement.entity.User;
import com.example.ucs067.studentmanagement.exception.ForbiddenException;
import com.example.ucs067.studentmanagement.exception.ResourceNotFoundException;
import com.example.ucs067.studentmanagement.repository.NotificationRepository;
import com.example.ucs067.studentmanagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public void notifyUser(User user, String title, String message, String type, String link) {
        if (user == null || !user.isActive()) {
            return;
        }
        Notification n = new Notification();
        n.setUser(user);
        n.setTitle(title);
        n.setMessage(message);
        n.setType(type);
        n.setLink(link);
        n.setRead(false);
        notificationRepository.save(n);
    }

    @Transactional
    public void notifyUserById(Integer userId, String title, String message, String type, String link) {
        if (userId == null) {
            return;
        }
        userRepository.findById(userId).ifPresent(user -> notifyUser(user, title, message, type, link));
    }

    @Transactional(readOnly = true)
    public List<Notification> getForUser(Integer userId) {
        if (userId == null) {
            return List.of();
        }
        return notificationRepository.findTop30ByUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional(readOnly = true)
    public long getUnreadCount(Integer userId) {
        if (userId == null) {
            return 0;
        }
        return notificationRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public void markAsRead(Integer notificationId, Integer currentUserId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        if (!notification.getUser().getId().equals(currentUserId)) {
            throw new ForbiddenException("Cannot modify another user's notification");
        }
        notification.setRead(true);
        notificationRepository.save(notification);
    }

    @Transactional
    public void markAllAsRead(Integer currentUserId) {
        if (currentUserId != null) {
            notificationRepository.markAllAsReadByUserId(currentUserId);
        }
    }
}
