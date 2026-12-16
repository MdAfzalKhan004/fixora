package com.fixora.fixora.validation;

import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.exception.BadRequestException;
import com.fixora.fixora.exception.InvalidStatusTransitionException;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

@Component
public class ComplaintTransitionValidator {

    private static final int REOPEN_WINDOW_DAYS = 7;

    private static final Map<ComplaintStatus, Set<ComplaintStatus>> ADMIN_TRANSITIONS = new EnumMap<>(ComplaintStatus.class);
    private static final Map<ComplaintStatus, Set<ComplaintStatus>> OFFICER_TRANSITIONS = new EnumMap<>(ComplaintStatus.class);

    static {
        ADMIN_TRANSITIONS.put(ComplaintStatus.SUBMITTED, EnumSet.of(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.UNDER_REVIEW, EnumSet.of(ComplaintStatus.ASSIGNED, ComplaintStatus.REJECTED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.ASSIGNED, EnumSet.of(ComplaintStatus.REJECTED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.IN_PROGRESS, EnumSet.of(ComplaintStatus.REJECTED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.RESOLVED, EnumSet.of(ComplaintStatus.CLOSED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.REOPENED, EnumSet.of(ComplaintStatus.UNDER_REVIEW, ComplaintStatus.REJECTED));
        ADMIN_TRANSITIONS.put(ComplaintStatus.CLOSED, EnumSet.noneOf(ComplaintStatus.class));
        ADMIN_TRANSITIONS.put(ComplaintStatus.REJECTED, EnumSet.noneOf(ComplaintStatus.class));

        OFFICER_TRANSITIONS.put(ComplaintStatus.ASSIGNED, EnumSet.of(ComplaintStatus.IN_PROGRESS));
        OFFICER_TRANSITIONS.put(ComplaintStatus.IN_PROGRESS, EnumSet.of(ComplaintStatus.RESOLVED));
    }

    public void validateTransition(ComplaintStatus current, ComplaintStatus target, UserRole actorRole, String remarks) {
        if (current == ComplaintStatus.CLOSED) {
            throw new InvalidStatusTransitionException("Closed complaints are terminal and cannot be modified.");
        }
        if (current == ComplaintStatus.REJECTED) {
            throw new InvalidStatusTransitionException("Rejected complaints cannot transition to another status.");
        }
        if (current == target) {
            throw new InvalidStatusTransitionException("Complaint is already in status " + current + ".");
        }

        Set<ComplaintStatus> allowed = switch (actorRole) {
            case ADMIN -> ADMIN_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(ComplaintStatus.class));
            case OFFICER -> OFFICER_TRANSITIONS.getOrDefault(current, EnumSet.noneOf(ComplaintStatus.class));
            case CITIZEN -> EnumSet.noneOf(ComplaintStatus.class);
        };

        if (!allowed.contains(target)) {
            throw new InvalidStatusTransitionException(
                    "Invalid status transition from " + current + " to " + target + " for role " + actorRole + ".");
        }

        if (target == ComplaintStatus.REJECTED && (remarks == null || remarks.isBlank())) {
            throw new BadRequestException("Rejection remarks are required when rejecting a complaint.");
        }
    }

    public void validateCitizenReopen(ComplaintStatus current, LocalDateTime resolvedAt) {
        if (current != ComplaintStatus.RESOLVED) {
            throw new InvalidStatusTransitionException("Only RESOLVED complaints can be reopened.");
        }
        if (resolvedAt == null) {
            throw new InvalidStatusTransitionException("Complaint does not have a valid resolution timestamp.");
        }
        LocalDateTime deadline = resolvedAt.plusDays(REOPEN_WINDOW_DAYS);
        if (LocalDateTime.now(ZoneOffset.UTC).isAfter(deadline)) {
            throw new InvalidStatusTransitionException(
                    "Reopen window expired. Complaints can only be reopened within 7 days of resolution.");
        }
    }

    public boolean isReopenEligible(ComplaintStatus current, LocalDateTime resolvedAt) {
        if (current != ComplaintStatus.RESOLVED || resolvedAt == null) {
            return false;
        }
        return !LocalDateTime.now(ZoneOffset.UTC).isAfter(resolvedAt.plusDays(REOPEN_WINDOW_DAYS));
    }

    public void validateCitizenClose(ComplaintStatus current) {
        if (current != ComplaintStatus.RESOLVED) {
            throw new InvalidStatusTransitionException("Only RESOLVED complaints can be confirmed and closed.");
        }
    }
}
