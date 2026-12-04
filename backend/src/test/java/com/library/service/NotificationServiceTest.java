package com.library.service;

import com.library.dao.NotificationDao;
import com.library.util.AppException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class NotificationServiceTest {

    @Test
    void memberCannotMarkAnotherMembersNotificationAsRead() {
        NotificationDao stubDao = new NotificationDao() {
            @Override
            public boolean markReadForUser(long notificationId, long userId) {
                return notificationId == 100L && userId == 1L;
            }
        };
        NotificationService service = new NotificationService(stubDao);

        assertDoesNotThrow(() -> service.markReadForMember(100L, 1L));
        AppException ex = assertThrows(AppException.class, () -> service.markReadForMember(100L, 2L));
        assertEquals(404, ex.getStatusCode());
    }
}
