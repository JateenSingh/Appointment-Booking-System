package com.acme.booking.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.acme.booking.domain.Appointment;
import com.acme.booking.domain.AppointmentStatus;
import com.acme.booking.domain.Branch;
import com.acme.booking.domain.BranchStatus;
import com.acme.booking.exception.InvalidAppointmentStateException;
import com.acme.booking.exception.SlotUnavailableException;
import com.acme.booking.repository.AppointmentRepository;
import com.acme.booking.web.dto.CancelAppointmentRequest;
import com.acme.booking.web.dto.CreateAppointmentRequest;
import com.acme.booking.web.dto.RescheduleAppointmentRequest;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {

    private static final UUID BRANCH_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");
    private static final UUID APPT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");

    @Mock
    private AppointmentRepository appointmentRepository;

    @Mock
    private BranchService branchService;

    @Mock
    private ConfirmationService confirmationService;

    @Spy
    private SlotService slotService = new SlotService();

    @InjectMocks
    private AppointmentService appointmentService;

    private Branch branch;

    @BeforeEach
    void setUp() {
        branch = Branch.builder()
                .id(BRANCH_ID)
                .name("Downtown Branch")
                .openingTime(LocalTime.of(9, 0))
                .closingTime(LocalTime.of(17, 0))
                .slotDurationMinutes(30)
                .status(BranchStatus.ACTIVE)
                .version(0L)
                .build();
    }

    private CreateAppointmentRequest createRequest(LocalDate date, LocalTime start) {
        return new CreateAppointmentRequest(BRANCH_ID, "Ada Lovelace",
                "ada@example.com", "+1 212 555 0100", date, start, "First visit");
    }

    @Test
    void book_persistsConfirmedAppointmentAndSendsConfirmation() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(branchService.getBranch(BRANCH_ID)).thenReturn(branch);
        when(appointmentRepository.existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                eq(BRANCH_ID), eq(date), eq(LocalTime.of(10, 0)), eq(AppointmentStatus.CANCELLED)))
                .thenReturn(false);
        when(confirmationService.generateReference()).thenReturn("ABS-TEST01");
        when(appointmentRepository.findByReference("ABS-TEST01")).thenReturn(Optional.empty());
        when(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.book(createRequest(date, LocalTime.of(10, 0)));

        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CONFIRMED);
        assertThat(result.getReference()).isEqualTo("ABS-TEST01");
        assertThat(result.getEndTime()).isEqualTo(LocalTime.of(10, 30));
        verify(confirmationService).sendConfirmation(result);
    }

    @Test
    void book_rejectsAlreadyTakenSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(branchService.getBranch(BRANCH_ID)).thenReturn(branch);
        when(appointmentRepository.existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                eq(BRANCH_ID), eq(date), eq(LocalTime.of(10, 0)), eq(AppointmentStatus.CANCELLED)))
                .thenReturn(true);

        assertThatThrownBy(() -> appointmentService.book(createRequest(date, LocalTime.of(10, 0))))
                .isInstanceOf(SlotUnavailableException.class);
        verify(appointmentRepository, never()).saveAndFlush(any());
    }

    @Test
    void book_rejectsMisalignedSlot() {
        LocalDate date = LocalDate.now().plusDays(1);
        when(branchService.getBranch(BRANCH_ID)).thenReturn(branch);

        assertThatThrownBy(() -> appointmentService.book(createRequest(date, LocalTime.of(10, 15))))
                .isInstanceOf(SlotUnavailableException.class)
                .hasMessageContaining("not a valid slot");
    }

    @Test
    void book_rejectsInactiveBranch() {
        branch.setStatus(BranchStatus.INACTIVE);
        when(branchService.getBranch(BRANCH_ID)).thenReturn(branch);

        assertThatThrownBy(() -> appointmentService.book(
                createRequest(LocalDate.now().plusDays(1), LocalTime.of(10, 0))))
                .isInstanceOf(SlotUnavailableException.class)
                .hasMessageContaining("not currently accepting");
    }

    @Test
    void cancel_setsStatusCancelledWhenVersionMatches() {
        Appointment appointment = existingAppointment(AppointmentStatus.CONFIRMED, 3L);
        when(appointmentRepository.findById(APPT_ID)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.save(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.cancel(APPT_ID, 3L);

        assertThat(result.getStatus()).isEqualTo(AppointmentStatus.CANCELLED);
        verify(confirmationService).sendCancellation(result);
    }

    @Test
    void cancel_rejectsStaleVersion() {
        Appointment appointment = existingAppointment(AppointmentStatus.CONFIRMED, 5L);
        when(appointmentRepository.findById(APPT_ID)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> appointmentService.cancel(APPT_ID, 2L))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
        verify(appointmentRepository, never()).save(any());
    }

    @Test
    void cancel_rejectsAlreadyCancelled() {
        Appointment appointment = existingAppointment(AppointmentStatus.CANCELLED, 1L);
        when(appointmentRepository.findById(APPT_ID)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> appointmentService.cancel(APPT_ID, 1L))
                .isInstanceOf(InvalidAppointmentStateException.class);
    }

    @Test
    void reschedule_movesAppointmentToNewSlot() {
        Appointment appointment = existingAppointment(AppointmentStatus.CONFIRMED, 0L);
        LocalDate newDate = LocalDate.now().plusDays(2);
        when(appointmentRepository.findById(APPT_ID)).thenReturn(Optional.of(appointment));
        when(appointmentRepository.existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                eq(BRANCH_ID), eq(newDate), eq(LocalTime.of(11, 0)), eq(AppointmentStatus.CANCELLED)))
                .thenReturn(false);
        when(appointmentRepository.saveAndFlush(any(Appointment.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Appointment result = appointmentService.reschedule(APPT_ID,
                new RescheduleAppointmentRequest(newDate, LocalTime.of(11, 0), 0L));

        assertThat(result.getAppointmentDate()).isEqualTo(newDate);
        assertThat(result.getStartTime()).isEqualTo(LocalTime.of(11, 0));
        assertThat(result.getEndTime()).isEqualTo(LocalTime.of(11, 30));
    }

    @Test
    void reschedule_rejectsStaleVersion() {
        Appointment appointment = existingAppointment(AppointmentStatus.CONFIRMED, 7L);
        when(appointmentRepository.findById(APPT_ID)).thenReturn(Optional.of(appointment));

        assertThatThrownBy(() -> appointmentService.reschedule(APPT_ID,
                new RescheduleAppointmentRequest(LocalDate.now().plusDays(1), LocalTime.of(11, 0), 1L)))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    @Test
    void cancelRequestRecord_carriesExpectedVersion() {
        assertThat(new CancelAppointmentRequest(4L).expectedVersion()).isEqualTo(4L);
    }

    private Appointment existingAppointment(AppointmentStatus status, long version) {
        return Appointment.builder()
                .id(APPT_ID)
                .reference("ABS-EXIST1")
                .branch(branch)
                .customerName("Ada Lovelace")
                .customerEmail("ada@example.com")
                .customerPhone("+1 212 555 0100")
                .appointmentDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(10, 30))
                .status(status)
                .version(version)
                .build();
    }
}
