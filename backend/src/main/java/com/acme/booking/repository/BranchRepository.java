package com.acme.booking.repository;

import com.acme.booking.domain.Branch;
import com.acme.booking.domain.BranchStatus;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BranchRepository extends JpaRepository<Branch, UUID> {

    List<Branch> findAllByStatusOrderByName(BranchStatus status);
}
