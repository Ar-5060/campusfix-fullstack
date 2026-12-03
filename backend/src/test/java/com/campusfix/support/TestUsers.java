package com.campusfix.support;

import com.campusfix.common.security.CurrentUser;
import com.campusfix.user.Role;
import com.campusfix.user.User;
import com.campusfix.user.UserRepository;

/** Small helpers shared by tests. */
public final class TestUsers {

    public static final CurrentUser ADMIN = new CurrentUser(1L, "Admin", Role.ADMIN);
    public static final CurrentUser STUDENT = new CurrentUser(2L, "Student", Role.STUDENT);

    private TestUsers() {
    }

    /** Saves a user and returns its id as a String, ready for the X-User-Id header. */
    public static String save(UserRepository repo, String name, Role role) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(name.toLowerCase().replace(' ', '.') + "@test.dev");
        u.setUniversityId("ID-" + name.replace(' ', '-'));
        u.setRole(role);
        return String.valueOf(repo.save(u).getId());
    }
}
