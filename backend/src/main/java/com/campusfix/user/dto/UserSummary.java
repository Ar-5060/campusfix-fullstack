package com.campusfix.user.dto;

import com.campusfix.user.Role;

/** Small version of a user, used inside other responses (e.g. complaint.createdBy). */
public record UserSummary(Long id, String fullName, Role role) {}
