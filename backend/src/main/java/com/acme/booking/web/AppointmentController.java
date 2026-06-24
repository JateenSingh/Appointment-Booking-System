package com.acme.booking.web;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.acme.booking.domain.Appointment;
import com.acme.booking.service.AppointmentService;
import com.acme.booking.web.dto.AppointmentResponse;
import com.acme.booking.web.dto.CancelAppointmentRequest;
import com.acme.booking.web.dto.CreateAppointmentRequest;
import com.acme.booking.web.dto.RescheduleAppointmentRequest;
import com.acme.booking.web.mapper.AppointmentMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for booking, retrieving, rescheduling and cancelling appointments.
 */
@RestController
@RequestMapping(path = "/api/v1/appointments", produces = "application/json")
@Tag(name = "Appointments", description = "Book and manage appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;
    private final AppointmentMapper appointmentMapper;

    public AppointmentController(AppointmentService appointmentService,
                                 AppointmentMapper appointmentMapper) {
        this.appointmentService = appointmentService;
        this.appointmentMapper = appointmentMapper;
    }

    @PostMapping(consumes = "application/json")
    @Operation(summary = "Book a new appointment and receive a simulated confirmation")
    public ResponseEntity<AppointmentResponse> book(@Valid @RequestBody CreateAppointmentRequest request) {
        Appointment appointment = appointmentService.book(request);
        AppointmentResponse body = toModel(appointment);
        URI location = linkTo(methodOn(AppointmentController.class)
                .getById(appointment.getId())).toUri();
        return ResponseEntity.created(location).body(body);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get an appointment by id")
    public AppointmentResponse getById(@PathVariable UUID id) {
        return toModel(appointmentService.getById(id));
    }

    @GetMapping("/reference/{reference}")
    @Operation(summary = "Look up an appointment by its booking reference")
    public AppointmentResponse getByReference(@PathVariable String reference) {
        return toModel(appointmentService.getByReference(reference));
    }

    @PutMapping(path = "/{id}", consumes = "application/json")
    @Operation(summary = "Reschedule an appointment (optimistic-locked)")
    public AppointmentResponse reschedule(@PathVariable UUID id,
                                          @Valid @RequestBody RescheduleAppointmentRequest request) {
        return toModel(appointmentService.reschedule(id, request));
    }

    @PostMapping(path = "/{id}/cancellation", consumes = "application/json")
    @Operation(summary = "Cancel an appointment (optimistic-locked)")
    public AppointmentResponse cancel(@PathVariable UUID id,
                                      @Valid @RequestBody CancelAppointmentRequest request) {
        return toModel(appointmentService.cancel(id, request.expectedVersion()));
    }

    private AppointmentResponse toModel(Appointment appointment) {
        AppointmentResponse response = appointmentMapper.toResponse(appointment);
        UUID id = appointment.getId();
        response.add(linkTo(methodOn(AppointmentController.class).getById(id)).withSelfRel());
        response.add(linkTo(methodOn(BranchController.class)
                .getBranch(appointment.getBranch().getId())).withRel("branch"));
        return response;
    }
}
