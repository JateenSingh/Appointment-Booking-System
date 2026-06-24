package com.acme.booking.web;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.acme.booking.domain.Appointment;
import com.acme.booking.domain.AppointmentStatus;
import com.acme.booking.domain.Branch;
import com.acme.booking.exception.ResourceNotFoundException;
import com.acme.booking.exception.SlotUnavailableException;
import com.acme.booking.service.AppointmentService;
import com.acme.booking.web.mapper.AppointmentMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AppointmentController.class)
@Import(AppointmentMapper.class)
class AppointmentControllerTest {

    private static final UUID APPT_ID = UUID.fromString("aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa");
    private static final UUID BRANCH_ID = UUID.fromString("11111111-1111-1111-1111-111111111111");

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AppointmentService appointmentService;

    @Test
    void book_returns201WithLocationAndBody() throws Exception {
        when(appointmentService.book(any())).thenReturn(sampleAppointment(AppointmentStatus.CONFIRMED));

        Map<String, Object> body = Map.of(
                "branchId", BRANCH_ID.toString(),
                "customerName", "Ada Lovelace",
                "customerEmail", "ada@example.com",
                "customerPhone", "+1 212 555 0100",
                "date", LocalDate.now().plusDays(1).toString(),
                "startTime", "10:00");

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/v1/appointments/")))
                .andExpect(jsonPath("$.reference").value("ABS-TEST01"))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$._links.self.href", containsString("/api/v1/appointments/")));
    }

    @Test
    void book_returns400WhenValidationFails() throws Exception {
        Map<String, Object> body = Map.of(
                "branchId", BRANCH_ID.toString(),
                "customerName", "",
                "customerEmail", "not-an-email",
                "customerPhone", "+1 212 555 0100",
                "date", LocalDate.now().plusDays(1).toString(),
                "startTime", "10:00");

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Failed"))
                .andExpect(jsonPath("$.errors").isArray());
    }

    @Test
    void book_returns409WhenSlotUnavailable() throws Exception {
        when(appointmentService.book(any()))
                .thenThrow(new SlotUnavailableException("That slot has just been taken. Please choose another."));

        Map<String, Object> body = Map.of(
                "branchId", BRANCH_ID.toString(),
                "customerName", "Ada Lovelace",
                "customerEmail", "ada@example.com",
                "customerPhone", "+1 212 555 0100",
                "date", LocalDate.now().plusDays(1).toString(),
                "startTime", "10:00");

        mockMvc.perform(post("/api/v1/appointments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Slot Unavailable"));
    }

    @Test
    void getById_returns404ProblemWhenMissing() throws Exception {
        when(appointmentService.getById(APPT_ID))
                .thenThrow(new ResourceNotFoundException("Appointment not found: " + APPT_ID));

        mockMvc.perform(get("/api/v1/appointments/{id}", APPT_ID))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Resource Not Found"));
    }

    private Appointment sampleAppointment(AppointmentStatus status) {
        Branch branch = Branch.builder().id(BRANCH_ID).name("Downtown Branch").build();
        return Appointment.builder()
                .id(APPT_ID)
                .reference("ABS-TEST01")
                .branch(branch)
                .customerName("Ada Lovelace")
                .customerEmail("ada@example.com")
                .customerPhone("+1 212 555 0100")
                .appointmentDate(LocalDate.now().plusDays(1))
                .startTime(LocalTime.of(10, 0))
                .endTime(LocalTime.of(10, 30))
                .status(status)
                .version(0L)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();
    }
}
