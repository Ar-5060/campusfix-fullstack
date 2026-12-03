package com.campusfix.user;

import com.campusfix.common.exception.BadRequestException;
import com.campusfix.common.exception.DuplicateResourceException;
import com.campusfix.common.exception.ResourceNotFoundException;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.department.Department;
import com.campusfix.department.DepartmentRepository;
import com.campusfix.user.dto.UserRequest;
import com.campusfix.user.dto.UserResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final UserMapper userMapper;

    /** Optional filters: role and active. Users are few, so filtering in Java is fine here. */
    public List<UserResponse> findAll(Role role, Boolean active) {
        return userRepository.findAllByOrderByRoleAscFullNameAsc().stream()
                .filter(u -> role == null || u.getRole() == role)
                .filter(u -> active == null || u.isActive() == active)
                .map(userMapper::toResponse)
                .toList();
    }

    public UserResponse findById(Long id) {
        return userMapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public UserResponse create(UserRequest request, CurrentUser actor) {
        actor.requireAdmin();
        String email = normalizeEmail(request.email());
        String universityId = request.universityId().trim();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Email already in use: " + email);
        }
        if (userRepository.existsByUniversityIdIgnoreCase(universityId)) {
            throw new DuplicateResourceException("University ID already in use: " + universityId);
        }
        User user = new User();
        apply(user, request, email, universityId);
        user.setActive(request.active() == null || request.active());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UserRequest request, CurrentUser actor) {
        actor.requireAdmin();
        User user = getOrThrow(id);
        String email = normalizeEmail(request.email());
        String universityId = request.universityId().trim();
        if (userRepository.existsByEmailIgnoreCaseAndIdNot(email, id)) {
            throw new DuplicateResourceException("Email already in use: " + email);
        }
        if (userRepository.existsByUniversityIdIgnoreCaseAndIdNot(universityId, id)) {
            throw new DuplicateResourceException("University ID already in use: " + universityId);
        }
        if (actor.id().equals(id) && (request.role() != Role.ADMIN || Boolean.FALSE.equals(request.active()))) {
            throw new BadRequestException("You cannot remove your own admin role or deactivate yourself");
        }
        apply(user, request, email, universityId);
        if (request.active() != null) {
            user.setActive(request.active());
        }
        return userMapper.toResponse(user);
    }

    /** Soft delete. */
    @Transactional
    public void deactivate(Long id, CurrentUser actor) {
        actor.requireAdmin();
        if (actor.id().equals(id)) {
            throw new BadRequestException("You cannot deactivate yourself");
        }
        getOrThrow(id).setActive(false);
    }

    private void apply(User user, UserRequest request, String email, String universityId) {
        user.setFullName(request.fullName().trim());
        user.setEmail(email);
        user.setUniversityId(universityId);
        user.setPhone(request.phone() == null || request.phone().isBlank() ? null : request.phone().trim());
        user.setRole(request.role());
        user.setDepartment(findDepartment(request.departmentId()));
    }

    private Department findDepartment(Long departmentId) {
        if (departmentId == null) {
            return null;
        }
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", departmentId));
    }

    private User getOrThrow(Long id) {
        return userRepository.findWithDepartmentById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User", id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
