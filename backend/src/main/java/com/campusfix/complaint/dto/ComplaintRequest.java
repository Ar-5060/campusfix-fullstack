package com.campusfix.complaint.dto;

import com.campusfix.complaint.Priority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body for creating (POST) and editing (PUT) a complaint. */
public record ComplaintRequest(

        @NotBlank(message = "Title is required")
        @Size(min = 5, max = 120, message = "Title must be between 5 and 120 characters")
        String title,

        @NotBlank(message = "Description is required")
        @Size(min = 10, max = 2000, message = "Description must be between 10 and 2000 characters")
        String description,

        @NotBlank(message = "Location is required")
        @Size(min = 2, max = 120, message = "Location must be between 2 and 120 characters")
        String location,

        @NotNull(message = "Priority is required")
        Priority priority,

        @NotNull(message = "Category is required")
        Long categoryId,

        @NotNull(message = "Department is required")
        Long departmentId
) {}
