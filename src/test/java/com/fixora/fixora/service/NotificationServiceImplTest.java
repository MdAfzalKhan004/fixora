package com.fixora.fixora.service;

import com.fixora.fixora.dto.response.NotificationResponse;
import com.fixora.fixora.entity.Notification;
import com.fixora.fixora.entity.User;
import com.fixora.fixora.exception.ForbiddenOperationException;
import com.fixora.fixora.repository.NotificationRepository;
import com.fixora.fixora.repository.UserRepository;
import com.fixora.fixora.service.impl.NotificationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceImplTest {

    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private UserRepository userRepository;

    private NotificationServiceImpl notificationService;

    @BeforeEach
    void setUp() {
        notificationService = new NotificationServiceImpl(notificationRepository, userRepository);
    }

    @Test
    void preventsUserFromMarkingAnotherUsersNotificationAsRead() {
        User owner = new User();
        owner.setId(10L);

        Notification notification = new Notification();
        notification.setId(99L);
        notification.setUser(owner);
        notification.setTitle("Status Update");
        notification.setMessage("Updated");
        notification.setRead(false);

        when(notificationRepository.findById(99L)).thenReturn(Optional.of(notification));

        assertThrows(ForbiddenOperationException.class, () -> notificationService.markAsRead(20L, 99L));
    }

    @Test
    void marksOwnNotificationAsRead() {
        User owner = new User();
        owner.setId(10L);

        Notification notification = new Notification();
        notification.setId(99L);
        notification.setUser(owner);
        notification.setTitle("Status Update");
        notification.setMessage("Updated");
        notification.setRead(false);

        when(notificationRepository.findById(99L)).thenReturn(Optional.of(notification));
        when(notificationRepository.save(any(Notification.class))).thenAnswer(inv -> inv.getArgument(0));

        NotificationResponse res = notificationService.markAsRead(10L, 99L);
        assertTrue(res.read());
    }
}
