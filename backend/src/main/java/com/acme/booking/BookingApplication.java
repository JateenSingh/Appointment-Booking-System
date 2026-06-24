package com.acme.booking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point for the Appointment Booking System backend service.
 *
 * <p>JPA auditing is enabled in {@link com.acme.booking.config.PersistenceConfig}
 * rather than here, so web-layer slice tests ({@code @WebMvcTest}) are not forced
 * to bootstrap JPA infrastructure.</p>
 */
@SpringBootApplication
public class BookingApplication {

    public static void main(String[] args) {
        SpringApplication.run(BookingApplication.class, args);
    }
}
