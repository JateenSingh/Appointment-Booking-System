package com.acme.booking.web.mapper;

import com.acme.booking.domain.Branch;
import com.acme.booking.web.dto.BranchResponse;
import org.springframework.stereotype.Component;

/**
 * Maps {@link Branch} entities to their API representation.
 */
@Component
public class BranchMapper {

    public BranchResponse toResponse(Branch branch) {
        BranchResponse response = new BranchResponse();
        response.setId(branch.getId());
        response.setName(branch.getName());
        response.setAddressLine(branch.getAddressLine());
        response.setCity(branch.getCity());
        response.setPostalCode(branch.getPostalCode());
        response.setPhone(branch.getPhone());
        response.setOpeningTime(branch.getOpeningTime());
        response.setClosingTime(branch.getClosingTime());
        response.setSlotDurationMinutes(branch.getSlotDurationMinutes());
        response.setStatus(branch.getStatus());
        return response;
    }
}
