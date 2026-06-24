package com.acme.booking.web.dto;

import com.acme.booking.domain.BranchStatus;
import java.time.LocalTime;
import java.util.UUID;
import org.springframework.hateoas.RepresentationModel;

/**
 * Public representation of a branch. Extends {@link RepresentationModel} so the
 * API can attach hypermedia links (HAL).
 */
public class BranchResponse extends RepresentationModel<BranchResponse> {

    private UUID id;
    private String name;
    private String addressLine;
    private String city;
    private String postalCode;
    private String phone;
    private LocalTime openingTime;
    private LocalTime closingTime;
    private int slotDurationMinutes;
    private BranchStatus status;

    public BranchResponse() {
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getAddressLine() {
        return addressLine;
    }

    public void setAddressLine(String addressLine) {
        this.addressLine = addressLine;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public void setPostalCode(String postalCode) {
        this.postalCode = postalCode;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public LocalTime getOpeningTime() {
        return openingTime;
    }

    public void setOpeningTime(LocalTime openingTime) {
        this.openingTime = openingTime;
    }

    public LocalTime getClosingTime() {
        return closingTime;
    }

    public void setClosingTime(LocalTime closingTime) {
        this.closingTime = closingTime;
    }

    public int getSlotDurationMinutes() {
        return slotDurationMinutes;
    }

    public void setSlotDurationMinutes(int slotDurationMinutes) {
        this.slotDurationMinutes = slotDurationMinutes;
    }

    public BranchStatus getStatus() {
        return status;
    }

    public void setStatus(BranchStatus status) {
        this.status = status;
    }
}
