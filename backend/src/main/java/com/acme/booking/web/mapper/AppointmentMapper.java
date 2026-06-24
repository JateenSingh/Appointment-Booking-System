package com.acme.booking.web.mapper;

import com.acme.booking.domain.Appointment;
import com.acme.booking.web.dto.AppointmentResponse;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Appointment} entities to their API representation.
 */
@Component
public class AppointmentMapper {

    public AppointmentResponse toResponse(Appointment appointment) {
        AppointmentResponse response = new AppointmentResponse();
        response.setId(appointment.getId());
        response.setReference(appointment.getReference());
        response.setBranchId(appointment.getBranch().getId());
        response.setBranchName(appointment.getBranch().getName());
        response.setCustomerName(appointment.getCustomerName());
        response.setCustomerEmail(appointment.getCustomerEmail());
        response.setCustomerPhone(appointment.getCustomerPhone());
        response.setDate(appointment.getAppointmentDate());
        response.setStartTime(appointment.getStartTime());
        response.setEndTime(appointment.getEndTime());
        response.setNotes(appointment.getNotes());
        response.setStatus(appointment.getStatus());
        response.setVersion(appointment.getVersion());
        response.setCreatedAt(appointment.getCreatedAt());
        response.setUpdatedAt(appointment.getUpdatedAt());
        return response;
    }
}
