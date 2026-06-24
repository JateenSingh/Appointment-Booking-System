package com.acme.booking.web.dto;

import java.time.LocalTime;

/**
 * A single bookable slot within a branch's operating day.
 *
 * @param startTime slot start (inclusive)
 * @param endTime   slot end (exclusive)
 * @param available {@code true} if no active appointment occupies this slot
 */
public record SlotResponse(LocalTime startTime, LocalTime endTime, boolean available) {
}
