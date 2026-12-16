package com.fixora.fixora.util;

import com.fixora.fixora.repository.ComplaintRepository;
import org.springframework.stereotype.Component;

import java.time.Year;

@Component
public class ComplaintNumberGenerator {

    private final ComplaintRepository complaintRepository;

    public ComplaintNumberGenerator(ComplaintRepository complaintRepository) {
        this.complaintRepository = complaintRepository;
    }

    public synchronized String nextComplaintNumber() {
        int currentYear = Year.now().getValue();
        String prefix = "FX-" + currentYear + "-";
        int nextSeq = complaintRepository
                .findTopByComplaintNumberStartingWithOrderByComplaintNumberDesc(prefix)
                .map(c -> extractSequence(c.getComplaintNumber(), prefix) + 1)
                .orElse(1);
        return String.format("%s%06d", prefix, nextSeq);
    }

    private int extractSequence(String complaintNumber, String prefix) {
        if (complaintNumber == null || !complaintNumber.startsWith(prefix)) {
            return 0;
        }
        try {
            return Integer.parseInt(complaintNumber.substring(prefix.length()));
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
