package com.acme.booking.web.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Availability for a branch on a specific date.
 *
 * @param branchId            the branch
 * @param date                the requested date
 * @param slotDurationMinutes slot granularity for the branch
 * @param slots               the full slot grid (booked and free)
 */
public record AvailabilityResponse(
        UUID branchId,
        LocalDate date,
        int slotDurationMinutes,
        List<SlotResponse> slots) {
}
