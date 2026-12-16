package com.fixora.fixora.validation;

import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.InvalidStatusTransitionException;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ComplaintTransitionValidatorTest {

    private final ComplaintTransitionValidator validator = new ComplaintTransitionValidator();

    @Test
    void allowsValidAdminAndOfficerLifecycleTransitions() {
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.SUBMITTED, ComplaintStatus.UNDER_REVIEW, UserRole.ADMIN, "Reviewed"));
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.UNDER_REVIEW, ComplaintStatus.ASSIGNED, UserRole.ADMIN, "Assigned"));
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.ASSIGNED, ComplaintStatus.IN_PROGRESS, UserRole.OFFICER, "Started field work"));
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.IN_PROGRESS, ComplaintStatus.RESOLVED, UserRole.OFFICER, "Fixed issue"));
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.RESOLVED, ComplaintStatus.CLOSED, UserRole.ADMIN, "Closed"));
    }

    @Test
    void rejectsInvalidAndTerminalTransitions() {
        assertThrows(InvalidStatusTransitionException.class, () -> validator.validateTransition(
                ComplaintStatus.SUBMITTED, ComplaintStatus.RESOLVED, UserRole.ADMIN, "Skip steps"));
        assertThrows(InvalidStatusTransitionException.class, () -> validator.validateTransition(
                ComplaintStatus.CLOSED, ComplaintStatus.REOPENED, UserRole.ADMIN, "Closed is terminal"));
        assertThrows(InvalidStatusTransitionException.class, () -> validator.validateTransition(
                ComplaintStatus.SUBMITTED, ComplaintStatus.IN_PROGRESS, UserRole.OFFICER, "Officer cannot skip"));
    }

    @Test
    void requiresRemarksWhenRejectingComplaint() {
        assertThrows(BadRequestException.class, () -> validator.validateTransition(
                ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED, UserRole.ADMIN, "   "));
        assertDoesNotThrow(() -> validator.validateTransition(
                ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED, UserRole.ADMIN, "Duplicate report."));
    }

    @Test
    void enforcesSevenDayReopenWindow() {
        LocalDateTime threeDaysAgo = LocalDateTime.now(ZoneOffset.UTC).minusDays(3);
        LocalDateTime tenDaysAgo = LocalDateTime.now(ZoneOffset.UTC).minusDays(10);

        assertTrue(validator.isReopenEligible(ComplaintStatus.RESOLVED, threeDaysAgo));
        assertDoesNotThrow(() -> validator.validateCitizenReopen(ComplaintStatus.RESOLVED, threeDaysAgo));

        assertFalse(validator.isReopenEligible(ComplaintStatus.RESOLVED, tenDaysAgo));
        assertThrows(InvalidStatusTransitionException.class,
                () -> validator.validateCitizenReopen(ComplaintStatus.RESOLVED, tenDaysAgo));

        assertThrows(InvalidStatusTransitionException.class,
                () -> validator.validateCitizenReopen(ComplaintStatus.IN_PROGRESS, threeDaysAgo));
    }
}
