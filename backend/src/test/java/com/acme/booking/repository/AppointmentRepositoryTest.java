package com.acme.booking.repository;

import static org.assertj.core.api.Assertions.assertThat;

import com.acme.booking.domain.Appointment;
import com.acme.booking.domain.AppointmentStatus;
import com.acme.booking.config.PersistenceConfig;
import com.acme.booking.domain.Branch;
import com.acme.booking.domain.BranchStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ActiveProfiles("test")
@Import(PersistenceConfig.class)
class AppointmentRepositoryTest {

    @Autowired
    private BranchRepository branchRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    private Branch branch;

    @BeforeEach
    void setUp() {
        branch = branchRepository.save(Branch.builder()
                .name("Downtown Branch")
                .addressLine("100 Market Street")
                .city("Metropolis")
                .postalCode("10001")
                .phone("+1 212 555 0100")
                .openingTime(LocalTime.of(9, 0))
                .closingTime(LocalTime.of(17, 0))
                .slotDurationMinutes(30)
                .status(BranchStatus.ACTIVE)
                .build());
    }

    private Appointment newAppointment(String reference, LocalTime start, AppointmentStatus status) {
        return Appointment.builder()
                .reference(reference)
                .branch(branch)
                .customerName("Ada Lovelace")
                .customerEmail("ada@example.com")
                .customerPhone("+1 212 555 0100")
                .appointmentDate(LocalDate.now().plusDays(1))
                .startTime(start)
                .endTime(start.plusMinutes(30))
                .status(status)
                .build();
    }

    @Test
    void findByReference_returnsSavedAppointment() {
        appointmentRepository.save(newAppointment("ABS-AAA111", LocalTime.of(10, 0), AppointmentStatus.CONFIRMED));

        assertThat(appointmentRepository.findByReference("ABS-AAA111")).isPresent();
        assertThat(appointmentRepository.findByReference("ABS-NONE99")).isEmpty();
    }

    @Test
    void findBookedStartTimes_excludesCancelledAppointments() {
        appointmentRepository.save(newAppointment("ABS-AAA111", LocalTime.of(10, 0), AppointmentStatus.CONFIRMED));
        appointmentRepository.save(newAppointment("ABS-BBB222", LocalTime.of(10, 30), AppointmentStatus.CANCELLED));

        var booked = appointmentRepository.findBookedStartTimes(branch.getId(), LocalDate.now().plusDays(1));

        assertThat(booked).containsExactly(LocalTime.of(10, 0));
    }

    @Test
    void existsByActiveSlot_detectsOnlyNonCancelled() {
        appointmentRepository.save(newAppointment("ABS-AAA111", LocalTime.of(10, 0), AppointmentStatus.CONFIRMED));

        boolean taken = appointmentRepository.existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                branch.getId(), LocalDate.now().plusDays(1), LocalTime.of(10, 0), AppointmentStatus.CANCELLED);
        boolean free = appointmentRepository.existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
                branch.getId(), LocalDate.now().plusDays(1), LocalTime.of(11, 0), AppointmentStatus.CANCELLED);

        assertThat(taken).isTrue();
        assertThat(free).isFalse();
    }

    @Test
    void version_isAssignedAndIncrementedOnUpdate() {
        Appointment saved = appointmentRepository.saveAndFlush(
                newAppointment("ABS-AAA111", LocalTime.of(10, 0), AppointmentStatus.CONFIRMED));
        assertThat(saved.getVersion()).isZero();

        saved.setStatus(AppointmentStatus.CANCELLED);
        Appointment updated = appointmentRepository.saveAndFlush(saved);

        assertThat(updated.getVersion()).isEqualTo(1L);
    }
}
