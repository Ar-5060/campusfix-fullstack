package com.campusfix.department;

import com.campusfix.common.exception.DuplicateResourceException;
import com.campusfix.common.exception.ResourceInUseException;
import com.campusfix.common.exception.ResourceNotFoundException;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.ComplaintRepository;
import com.campusfix.department.dto.DepartmentRequest;
import com.campusfix.department.dto.DepartmentResponse;
import com.campusfix.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Business rules for departments. Controllers call this; this calls the repository.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final DepartmentMapper departmentMapper;
    private final UserRepository userRepository;
    private final ComplaintRepository complaintRepository;

    public List<DepartmentResponse> findAll() {
        return departmentRepository.findAll(Sort.by("name")).stream()
                .map(departmentMapper::toResponse)
                .toList();
    }

    public DepartmentResponse findById(Long id) {
        return departmentMapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public DepartmentResponse create(DepartmentRequest request, CurrentUser actor) {
        actor.requireAdmin();
        DepartmentRequest clean = normalize(request);
        if (departmentRepository.existsByNameIgnoreCase(clean.name())) {
            throw new DuplicateResourceException("Department name already exists: " + clean.name());
        }
        if (departmentRepository.existsByCodeIgnoreCase(clean.code())) {
            throw new DuplicateResourceException("Department code already exists: " + clean.code());
        }
        Department saved = departmentRepository.save(departmentMapper.toEntity(clean));
        return departmentMapper.toResponse(saved);
    }

    @Transactional
    public DepartmentResponse update(Long id, DepartmentRequest request, CurrentUser actor) {
        actor.requireAdmin();
        Department department = getOrThrow(id);
        DepartmentRequest clean = normalize(request);
        if (departmentRepository.existsByNameIgnoreCaseAndIdNot(clean.name(), id)) {
            throw new DuplicateResourceException("Department name already exists: " + clean.name());
        }
        if (departmentRepository.existsByCodeIgnoreCaseAndIdNot(clean.code(), id)) {
            throw new DuplicateResourceException("Department code already exists: " + clean.code());
        }
        departmentMapper.updateEntity(clean, department);
        // No save() needed: the entity is managed, so JPA writes the change when the transaction commits.
        return departmentMapper.toResponse(department);
    }

    @Transactional
    public void delete(Long id, CurrentUser actor) {
        actor.requireAdmin();
        Department department = getOrThrow(id);
        if (userRepository.existsByDepartmentId(id)) {
            throw new ResourceInUseException("Department is used by one or more users and cannot be deleted");
        }
        if (complaintRepository.existsByDepartmentId(id)) {
            throw new ResourceInUseException("Department has complaints and cannot be deleted");
        }
        departmentRepository.delete(department);
    }

    private Department getOrThrow(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department", id));
    }

    /** Trim spaces and store codes in uppercase, so "swe " and "SWE" are the same. */
    private DepartmentRequest normalize(DepartmentRequest request) {
        return new DepartmentRequest(request.name().trim(), request.code().trim().toUpperCase());
    }
}
