package com.campusfix.common.security;

import com.campusfix.common.exception.ForbiddenException;
import com.campusfix.user.Role;

import java.util.Arrays;

/**
 * Who is making this request. Built from the X-User-Id header for now;
 * in Project 2 it will be built from a JWT instead, and nothing else has to change.
 */
public record CurrentUser(Long id, String fullName, Role role) {

    public boolean is(Role r) {
        return role == r;
    }

    public boolean isAdmin() {
        return role == Role.ADMIN;
    }

    /** Throws 403 unless the user has one of the given roles. */
    public void requireRole(Role... allowed) {
        if (Arrays.stream(allowed).noneMatch(r -> r == role)) {
            throw new ForbiddenException("This action requires role " + Arrays.toString(allowed));
        }
    }

    public void requireAdmin() {
        requireRole(Role.ADMIN);
    }
}
