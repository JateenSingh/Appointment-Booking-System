package com.acme.booking.web;

import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.linkTo;
import static org.springframework.hateoas.server.mvc.WebMvcLinkBuilder.methodOn;

import com.acme.booking.service.BranchService;
import com.acme.booking.web.dto.AvailabilityResponse;
import com.acme.booking.web.dto.BranchResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.hateoas.CollectionModel;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import com.acme.booking.web.mapper.BranchMapper;

/**
 * REST API for branches and their availability.
 */
@RestController
@RequestMapping(path = "/api/v1/branches", produces = "application/json")
@Tag(name = "Branches", description = "Browse branches and their slot availability")
public class BranchController {

    private final BranchService branchService;
    private final BranchMapper branchMapper;

    public BranchController(BranchService branchService, BranchMapper branchMapper) {
        this.branchService = branchService;
        this.branchMapper = branchMapper;
    }

    @GetMapping
    @Operation(summary = "List active branches")
    public CollectionModel<BranchResponse> listBranches() {
        List<BranchResponse> branches = branchService.listActiveBranches().stream()
                .map(this::toModel)
                .toList();
        return CollectionModel.of(branches,
                linkTo(methodOn(BranchController.class).listBranches()).withSelfRel());
    }

    @GetMapping("/{branchId}")
    @Operation(summary = "Get a branch by id")
    public BranchResponse getBranch(@PathVariable UUID branchId) {
        return toModel(branchMapper.toResponse(branchService.getBranch(branchId)));
    }

    @GetMapping("/{branchId}/availability")
    @Operation(summary = "Get slot availability for a branch on a date")
    public ResponseEntity<AvailabilityResponse> getAvailability(
            @PathVariable UUID branchId,
            @RequestParam("date") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        return ResponseEntity.ok(branchService.getAvailability(branchId, date));
    }

    private BranchResponse toModel(com.acme.booking.domain.Branch branch) {
        return toModel(branchMapper.toResponse(branch));
    }

    private BranchResponse toModel(BranchResponse response) {
        UUID id = response.getId();
        response.add(linkTo(methodOn(BranchController.class).getBranch(id)).withSelfRel());
        response.add(linkTo(methodOn(BranchController.class)
                .getAvailability(id, LocalDate.now())).withRel("availability"));
        return response;
    }
}
