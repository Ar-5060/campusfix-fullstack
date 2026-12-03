package com.campusfix.user.dto;

import com.campusfix.user.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Create / update body. active is optional (null = active on create, unchanged on update). */
public record UserRequest(

        @NotBlank(message = "Full name is required")
        @Size(min = 2, max = 100, message = "Full name must be between 2 and 100 characters")
        String fullName,

        @NotBlank(message = "Email is required")
        @Email(message = "Email must be valid")
        @Size(max = 150, message = "Email must be at most 150 characters")
        String email,

        @NotBlank(message = "University ID is required")
        @Size(min = 3, max = 30, message = "University ID must be between 3 and 30 characters")
        String universityId,

        @Pattern(regexp = "^[0-9+\\-\\s]{6,20}$", message = "Phone must be 6 to 20 digits")
        String phone,

        @NotNull(message = "Role is required")
        Role role,

        Long departmentId,

        Boolean active
) {}
