package com.acme.booking.service;

import com.acme.booking.domain.Branch;
import com.acme.booking.domain.BranchStatus;
import com.acme.booking.exception.ResourceNotFoundException;
import com.acme.booking.exception.SlotUnavailableException;
import com.acme.booking.repository.AppointmentRepository;
import com.acme.booking.repository.BranchRepository;
import com.acme.booking.web.dto.AvailabilityResponse;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Read-side operations for branches and their derived availability.
 */
@Service
@Transactional(readOnly = true)
public class BranchService {

    private final BranchRepository branchRepository;
    private final AppointmentRepository appointmentRepository;
    private final SlotService slotService;

    public BranchService(BranchRepository branchRepository,
                         AppointmentRepository appointmentRepository,
                         SlotService slotService) {
        this.branchRepository = branchRepository;
        this.appointmentRepository = appointmentRepository;
        this.slotService = slotService;
    }

    public List<Branch> listActiveBranches() {
        return branchRepository.findAllByStatusOrderByName(BranchStatus.ACTIVE);
    }

    public Branch getBranch(UUID id) {
        return branchRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Branch not found: " + id));
    }

    /**
     * Computes the slot grid for a branch on a given date, marking slots booked
     * by active appointments as unavailable.
     */
    public AvailabilityResponse getAvailability(UUID branchId, LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new SlotUnavailableException("Cannot query availability for a past date.");
        }
        Branch branch = getBranch(branchId);
        Set<LocalTime> booked = new HashSet<>(appointmentRepository.findBookedStartTimes(branchId, date));
        return new AvailabilityResponse(
                branchId,
                date,
                branch.getSlotDurationMinutes(),
                slotService.buildSlots(branch, booked));
    }
}
