package com.campusfix.complaint;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.Optional;

public interface ComplaintRepository extends JpaRepository<Complaint, Long>, JpaSpecificationExecutor<Complaint> {

    /** List with filters; @EntityGraph loads names of category/department/users in the same query. */
    @Override
    @EntityGraph(attributePaths = {"category", "department", "createdBy", "assignedTo"})
    Page<Complaint> findAll(Specification<Complaint> spec, Pageable pageable);

    @EntityGraph(attributePaths = {"category", "department", "createdBy", "assignedTo"})
    Optional<Complaint> findWithDetailsById(Long id);

    boolean existsByDepartmentId(Long departmentId);
}
