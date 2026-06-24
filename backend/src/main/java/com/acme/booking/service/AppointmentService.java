package com.acme.booking.service;

import com.acme.booking.domain.Appointment;
import com.acme.booking.domain.AppointmentStatus;
import com.acme.booking.domain.Branch;
import com.acme.booking.domain.BranchStatus;
import com.acme.booking.exception.InvalidAppointmentStateException;
import com.acme.booking.exception.ResourceNotFoundException;
import com.acme.booking.exception.SlotUnavailableException;
import com.acme.booking.repository.AppointmentRepository;
import com.acme.booking.web.dto.CreateAppointmentRequest;
import com.acme.booking.web.dto.RescheduleAppointmentRequest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Write-side operations for appointments.
 *
 * <p>Concurrency is guarded at two layers:</p>
 * <ol>
 *   <li><b>Double-booking:</b> a partial unique index on
 *       {@code (branch_id, appointment_date, start_time)} for non-cancelled
 *       rows. Two simultaneous bookings for the same slot cause a
 *       {@link DataIntegrityViolationException}, translated to a 409.</li>
 *   <li><b>Lost updates:</b> JPA optimistic locking via {@code @Version}. The
 *       client must submit the {@code expectedVersion} it last read; a mismatch
 *       raises {@link ObjectOptimisticLockingFailureException} (409).</li>
 * </ol>
 */
@Service
public class AppointmentService {

    private static final Logger log = LoggerFactory.getLogger(AppointmentService.class);
    private static final int MAX_REFERENCE_ATTEMPTS = 5;

    private final AppointmentRepository appointmentRepository;
    private final BranchService branchService;
    private final SlotService slotService;
    private final ConfirmationService confirmationService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              BranchService branchService,
                              SlotService slotService,
                              ConfirmationService confirmationService) {
        this.appointmentRepository = appointmentRepository;
        this.branchService = branchService;
        this.slotService = slotService;
        this.confirmationService = confirmationService;
    }

    @Transactional
    public Appointment book(CreateAppointmentRequest request) {
        Branch branch = branchService.getBranch(request.branchId());
        assertBranchActive(branch);
        assertSlotBookable(branch, request.date(), request.startTime());

        Appointment appointment = Appointment.builder()
                .reference(generateUniqueReference())
                .branch(branch)
                .customerName(request.customerName().trim())
                .customerEmail(request.customerEmail().trim())
                .customerPhone(request.customerPhone().trim())
                .appointmentDate(request.date())
                .startTime(request.startTime())
                .endTime(slotService.slotEnd(branch, request.startTime()))
                .notes(request.notes())
                .status(AppointmentStatus.CONFIRMED)
                .build();

        Appointment saved = persistGuardingAgainstRace(appointment);
        confirmationService.sendConfirmation(saved);
        log.info("Booked appointment {} at branch {}", saved.getReference(), branch.getName());
        return saved;
    }

    @Transactional(readOnly = true)
    public Appointment getById(UUID id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + id));
    }

    @Transactional(readOnly = true)
    public Appointment getByReference(String reference) {
        return appointmentRepository.findByReference(reference)
                .orElseThrow(() -> new ResourceNotFoundException("Appointment not found: " + reference));
    }

    @Transactional
    public Appointment reschedule(UUID id, RescheduleAppointmentRequest request) {
        Appointment appointment = getById(id);
        assertVersionMatches(appointment, request.expectedVersion());

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new InvalidAppointmentStateException("Cannot reschedule a cancelled appointment.");
        }

        Branch branch = appointment.getBranch();
        boolean sameSlot = appointment.getAppointmentDate().equals(request.date())
                && appointment.getStartTime().equals(request.startTime());
        if (!sameSlot) {
            assertSlotBookable(branch, request.date(), request.startTime());
        }

        appointment.setAppointmentDate(request.date());
        appointment.setStartTime(request.startTime());
        appointment.setEndTime(slotService.slotEnd(branch, request.startTime()));

        Appointment saved = persistGuardingAgainstRace(appointment);
        confirmationService.sendConfirmation(saved);
        log.info("Rescheduled appointment {} to {} {}", saved.getReference(),
                saved.getAppointmentDate(), saved.getStartTime());
        return saved;
    }

    @Transactional
    public Appointment cancel(UUID id, Long expectedVersion) {
        Appointment appointment = getById(id);
        assertVersionMatches(appointment, expectedVersion);

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new InvalidAppointmentStateException("Appointment is already cancelled.");
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment saved = appointmentRepository.save(appointment);
        confirmationService.sendCancellation(saved);
        log.info("Cancelled appointment {}", saved.getReference());
        return saved;
    }

    private void assertBranchActive(Branch branch) {
        if (branch.getStatus() != BranchStatus.ACTIVE) {
            throw new SlotUnavailableException("Branch is not currently accepting appointments.");
        }
    }

    private void assertSlotBookable(Branch branch, LocalDate date, LocalTime startTime) {
        if (date.isBefore(LocalDate.now())) {
            throw new SlotUnavailableException("Cannot book a slot in the past.");
        }
        if (!slotService.isValidSlotStart(branch, startTime)) {
            throw new SlotUnavailableException(
                    "Requested time " + startTime + " is not a valid slot for this branch.");
        }
        boolean taken = appointmentRepository
                .existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                        branch.getId(), date, startTime, AppointmentStatus.CANCELLED);
        if (taken) {
            throw new SlotUnavailableException("That slot has just been taken. Please choose another.");
        }
    }

    private void assertVersionMatches(Appointment appointment, Long expectedVersion) {
        if (!appointment.getVersion().equals(expectedVersion)) {
            throw new ObjectOptimisticLockingFailureException(Appointment.class, appointment.getId());
        }
    }

    private Appointment persistGuardingAgainstRace(Appointment appointment) {
        try {
            return appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            // The unique slot index fired: another transaction booked the same
            // slot between our availability check and flush.
            throw new SlotUnavailableException("That slot has just been taken. Please choose another.");
        }
    }

    private String generateUniqueReference() {
        for (int attempt = 0; attempt < MAX_REFERENCE_ATTEMPTS; attempt++) {
            String candidate = confirmationService.generateReference();
            if (appointmentRepository.findByReference(candidate).isEmpty()) {
                return candidate;
            }
        }
        throw new IllegalStateException("Unable to generate a unique booking reference.");
    }
}
