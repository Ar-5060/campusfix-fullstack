package com.campusfix.department.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** What the client sends to create or update a department. */
public record DepartmentRequest(

        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 100, message = "Name must be between 2 and 100 characters")
        String name,

        @NotBlank(message = "Code is required")
        @Pattern(regexp = "^[A-Za-z]{2,10}$", message = "Code must be 2 to 10 letters, e.g. SWE")
        String code
) {}
