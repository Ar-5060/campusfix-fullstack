package com.campusfix.department.dto;

/** What the API sends back. No JPA annotations here, only plain data. */
public record DepartmentResponse(Long id, String name, String code) {}
