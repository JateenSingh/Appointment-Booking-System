package com.acme.booking.repository;

import com.acme.booking.domain.Appointment;
import com.acme.booking.domain.AppointmentStatus;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {

    // The branch association is fetched eagerly here (open-in-view is disabled)
    // so responses can be mapped safely after the transaction closes.
    @Override
    @EntityGraph(attributePaths = "branch")
    Optional<Appointment> findById(UUID id);

    @EntityGraph(attributePaths = "branch")
    Optional<Appointment> findByReference(String reference);

    /**
     * Returns the start times already taken (non-cancelled) for a branch on a date.
     * Used to derive availability without loading full entities.
     */
    @Query("""
            select a.startTime from Appointment a
            where a.branch.id = :branchId
              and a.appointmentDate = :date
              and a.status <> com.acme.booking.domain.AppointmentStatus.CANCELLED
            """)
    List<LocalTime> findBookedStartTimes(@Param("branchId") UUID branchId,
                                         @Param("date") LocalDate date);

    boolean existsByBranchIdAndAppointmentDateAndStartTimeAndStatusNot(
            UUID branchId, LocalDate appointmentDate, LocalTime startTime, AppointmentStatus status);
}
