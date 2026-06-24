package com.acme.booking.service;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.booking.domain.Branch;
import com.acme.booking.web.dto.SlotResponse;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SlotServiceTest {

    private final SlotService slotService = new SlotService();

    private Branch branch(LocalTime open, LocalTime close, int duration) {
        return Branch.builder()
                .openingTime(open)
                .closingTime(close)
                .slotDurationMinutes(duration)
                .build();
    }

    @Test
    void buildSlots_generatesContiguousGridWithinOperatingHours() {
        Branch branch = branch(LocalTime.of(9, 0), LocalTime.of(11, 0), 30);

        List<SlotResponse> slots = slotService.buildSlots(branch, Set.of());

        assertThat(slots).hasSize(4);
        assertThat(slots.get(0).startTime()).isEqualTo(LocalTime.of(9, 0));
        assertThat(slots.get(0).endTime()).isEqualTo(LocalTime.of(9, 30));
        assertThat(slots.get(3).startTime()).isEqualTo(LocalTime.of(10, 30));
        assertThat(slots.get(3).endTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(slots).allMatch(SlotResponse::available);
    }

    @Test
    void buildSlots_marksBookedStartTimesUnavailable() {
        Branch branch = branch(LocalTime.of(9, 0), LocalTime.of(10, 0), 30);

        List<SlotResponse> slots = slotService.buildSlots(branch, Set.of(LocalTime.of(9, 30)));

        assertThat(slots).hasSize(2);
        assertThat(slots.get(0).available()).isTrue();
        assertThat(slots.get(1).available()).isFalse();
    }

    @Test
    void buildSlots_doesNotEmitSlotThatOverflowsClosingTime() {
        // 09:00-10:10 with 30-min slots => only 09:00 and 09:30 fully fit.
        Branch branch = branch(LocalTime.of(9, 0), LocalTime.of(10, 10), 30);

        List<SlotResponse> slots = slotService.buildSlots(branch, Set.of());

        assertThat(slots).hasSize(2);
        assertThat(slots.get(1).endTime()).isEqualTo(LocalTime.of(10, 0));
    }

    @Test
    void isValidSlotStart_acceptsGridAlignedAndRejectsMisaligned() {
        Branch branch = branch(LocalTime.of(9, 0), LocalTime.of(17, 0), 30);

        assertThat(slotService.isValidSlotStart(branch, LocalTime.of(9, 0))).isTrue();
        assertThat(slotService.isValidSlotStart(branch, LocalTime.of(16, 30))).isTrue();
        assertThat(slotService.isValidSlotStart(branch, LocalTime.of(9, 15))).isFalse();
        assertThat(slotService.isValidSlotStart(branch, LocalTime.of(17, 0))).isFalse();
        assertThat(slotService.isValidSlotStart(branch, LocalTime.of(8, 30))).isFalse();
    }

    @Test
    void slotEnd_addsBranchSlotDuration() {
        Branch branch = branch(LocalTime.of(9, 0), LocalTime.of(17, 0), 45);

        assertThat(slotService.slotEnd(branch, LocalTime.of(9, 0))).isEqualTo(LocalTime.of(9, 45));
    }
}
