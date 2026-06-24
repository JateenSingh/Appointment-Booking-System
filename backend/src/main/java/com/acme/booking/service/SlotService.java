package com.acme.booking.service;

import com.acme.booking.domain.Branch;
import com.acme.booking.web.dto.SlotResponse;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * Pure (stateless) slot-grid arithmetic for a branch's operating day.
 *
 * <p>Kept free of persistence concerns so it is trivial to unit test and reuse
 * from both the availability query and the booking validation paths.</p>
 */
@Service
public class SlotService {

    /**
     * Generates every slot in the branch's operating window, marking each as
     * available unless its start time appears in {@code bookedStartTimes}.
     */
    public List<SlotResponse> buildSlots(Branch branch, Set<LocalTime> bookedStartTimes) {
        List<SlotResponse> slots = new ArrayList<>();
        int duration = branch.getSlotDurationMinutes();
        LocalTime cursor = branch.getOpeningTime();
        LocalTime closing = branch.getClosingTime();

        while (!cursor.plusMinutes(duration).isAfter(closing)) {
            LocalTime end = cursor.plusMinutes(duration);
            boolean available = !bookedStartTimes.contains(cursor);
            slots.add(new SlotResponse(cursor, end, available));
            cursor = end;
        }
        return slots;
    }

    /**
     * Validates that {@code startTime} is a legal slot boundary fully contained
     * within the branch's operating window.
     */
    public boolean isValidSlotStart(Branch branch, LocalTime startTime) {
        int duration = branch.getSlotDurationMinutes();
        LocalTime cursor = branch.getOpeningTime();
        LocalTime closing = branch.getClosingTime();

        while (!cursor.plusMinutes(duration).isAfter(closing)) {
            if (cursor.equals(startTime)) {
                return true;
            }
            cursor = cursor.plusMinutes(duration);
        }
        return false;
    }

    /**
     * Computes the slot end time for a valid slot start.
     */
    public LocalTime slotEnd(Branch branch, LocalTime startTime) {
        return startTime.plusMinutes(branch.getSlotDurationMinutes());
    }
}
