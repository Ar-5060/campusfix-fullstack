package com.campusfix.user.dto;

import com.campusfix.department.dto.DepartmentResponse;
import com.campusfix.user.Role;

import java.time.Instant;

public record UserResponse(
        Long id,
        String fullName,
        String email,
        String universityId,
        String phone,
        Role role,
        DepartmentResponse department,
        boolean active,
        Instant createdAt
) {}
