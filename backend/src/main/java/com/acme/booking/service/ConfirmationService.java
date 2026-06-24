package com.acme.booking.service;

import com.acme.booking.domain.Appointment;
import java.security.SecureRandom;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/**
 * Simulates the downstream notification channel (email / SMS) that would, in a
 * real deployment, confirm a booking to the customer.
 *
 * <p>This is intentionally a seam: swapping the log statement for a real
 * messaging integration (e.g. an outbox publisher or a transactional email
 * provider) requires no changes to the calling service.</p>
 */
@Service
public class ConfirmationService {

    private static final Logger log = LoggerFactory.getLogger(ConfirmationService.class);

    private static final char[] ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int REFERENCE_LENGTH = 6;
    private static final String PREFIX = "ABS-";

    private final SecureRandom random = new SecureRandom();

    /**
     * Generates a collision-resistant, customer-friendly booking reference,
     * e.g. {@code ABS-7F3K9Q}.
     */
    public String generateReference() {
        StringBuilder sb = new StringBuilder(PREFIX);
        for (int i = 0; i < REFERENCE_LENGTH; i++) {
            sb.append(ALPHABET[random.nextInt(ALPHABET.length)]);
        }
        return sb.toString();
    }

    /**
     * "Sends" the confirmation. Here we simply log a structured message; the
     * appointment already carries its {@code CONFIRMED} status and reference.
     */
    public void sendConfirmation(Appointment appointment) {
        log.info("Simulated confirmation sent: reference={}, to={}, branch={}, date={}, time={}",
                appointment.getReference(),
                appointment.getCustomerEmail(),
                appointment.getBranch().getName(),
                appointment.getAppointmentDate(),
                appointment.getStartTime());
    }

    /**
     * "Sends" a cancellation notice for the given appointment.
     */
    public void sendCancellation(Appointment appointment) {
        log.info("Simulated cancellation sent: reference={}, to={}",
                appointment.getReference(), appointment.getCustomerEmail());
    }
}
