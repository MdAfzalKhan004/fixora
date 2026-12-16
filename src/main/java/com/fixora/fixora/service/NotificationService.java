package com.fixora.fixora.service;

import com.fixora.fixora.dto.response.NotificationListResponse;
import com.fixora.fixora.dto.response.NotificationResponse;
import com.fixora.fixora.entity.User;

import java.util.Collection;

public interface NotificationService {

    void notifyUser(User user, String title, String message);

    void notifyUsers(Collection<User> users, String title, String message);

    void notifyAdmins(String title, String message);

    NotificationListResponse getMyNotifications(Long userId, int page, int size);

    NotificationResponse markAsRead(Long userId, Long notificationId);

    int markAllAsRead(Long userId);
}
