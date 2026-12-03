package com.campusfix.category.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Create / update body.
 * active is optional: null on create means "active", null on update means "keep current value".
 */
public record CategoryRequest(

        @NotBlank(message = "Name is required")
        @Size(min = 2, max = 60, message = "Name must be between 2 and 60 characters")
        String name,

        @Size(max = 255, message = "Description must be at most 255 characters")
        String description,

        Boolean active
) {}
