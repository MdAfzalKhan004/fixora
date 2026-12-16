package com.fixora.fixora.service.impl;

import com.fixora.fixora.dto.response.NotificationListResponse;
import com.fixora.fixora.dto.response.NotificationResponse;
import com.fixora.fixora.entity.Notification;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.exception.ResourceNotFoundException;
import com.fixora.fixora.repository.NotificationRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.NotificationService;
import com.fixora.fixora.util.DtoMapper;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository, UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public void notifyUser(User user, String title, String message) {
        if (user == null) {
            return;
        }
        Notification notification = new Notification();
        notification.setUser(user);
        notification.setTitle(truncate(title, 160));
        notification.setMessage(truncate(message, 500));
        notification.setRead(false);
        notificationRepository.save(notification);
    }

    @Override
    @Transactional
    public void notifyUsers(Collection<User> users, String title, String message) {
        if (users == null || users.isEmpty()) {
            return;
        }
        List<Notification> batch = users.stream().map(user -> {
            Notification n = new Notification();
            n.setUser(user);
            n.setTitle(truncate(title, 160));
            n.setMessage(truncate(message, 500));
            n.setRead(false);
            return n;
        }).toList();
        notificationRepository.saveAll(batch);
    }

    @Override
    @Transactional
    public void notifyAdmins(String title, String message) {
        List<User> admins = userRepository.findByRoleAndActiveTrue(UserRole.ADMIN);
        notifyUsers(admins, title, message);
    }

    @Override
    @Transactional(readOnly = true)
    public NotificationListResponse getMyNotifications(Long userId, int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 50);
        Page<Notification> result = notificationRepository.findByUserIdOrderByCreatedAtDesc(
                userId, PageRequest.of(safePage, safeSize));
        long unreadCount = notificationRepository.countByUserIdAndReadFalse(userId);
        List<NotificationResponse> items = result.getContent().stream()
                .map(DtoMapper::toNotificationResponse)
                .toList();
        return new NotificationListResponse(
                items,
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                unreadCount
        );
    }

    @Override
    @Transactional
    public NotificationResponse markAsRead(Long userId, Long notificationId) {
        Notification notification = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with id: " + notificationId));
        if (!notification.getUser().getId().equals(userId)) {
            throw new ForbiddenOperationException("You cannot modify another user's notification.");
        }
        if (!notification.isRead()) {
            notification.setRead(true);
            notification = notificationRepository.save(notification);
        }
        return DtoMapper.toNotificationResponse(notification);
    }

    @Override
    @Transactional
    public int markAllAsRead(Long userId) {
        return notificationRepository.markAllReadByUserId(userId);
    }

    private String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen - 3) + "...";
    }
}
