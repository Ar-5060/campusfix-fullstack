package com.campusfix.user;

import com.campusfix.department.DepartmentRepository;
import com.campusfix.support.TestUsers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTest {

    static final String NEW_STUDENT = """
            {"fullName":"Nusrat Jahan","email":"Nusrat@Campusfix.dev","universityId":"221-35-0001",
             "role":"STUDENT"}
            """;

    @Autowired
    MockMvc mockMvc;

    @Autowired
    UserRepository userRepository;

    @Autowired
    DepartmentRepository departmentRepository;

    String adminId;
    String staffId;

    @BeforeEach
    void setUp() {
        userRepository.deleteAll();
        departmentRepository.deleteAll();
        adminId = TestUsers.save(userRepository, "Test Admin", Role.ADMIN);
        staffId = TestUsers.save(userRepository, "Test Staff", Role.STAFF);
    }

    @Test
    void adminCreatesUserAndEmailIsLowercased() throws Exception {
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("nusrat@campusfix.dev"))
                .andExpect(jsonPath("$.role").value("STUDENT"))
                .andExpect(jsonPath("$.active").value(true));
    }

    @Test
    void missingHeaderReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHORIZED"));
    }

    @Test
    void unknownUserIdReturns401() throws Exception {
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", "99999")
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void nonAdminReturns403() throws Exception {
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", staffId)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("FORBIDDEN"));
    }

    @Test
    void duplicateEmailReturns409() throws Exception {
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", adminId)
                .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT));
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(NEW_STUDENT.replace("221-35-0001", "221-35-9999")))
                .andExpect(status().isConflict());
    }

    @Test
    void listFiltersByRoleWithoutHeader() throws Exception {
        mockMvc.perform(get("/api/v1/users").param("role", "STAFF"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].fullName").value("Test Staff"));
    }

    @Test
    void deactivateHidesFromActiveList() throws Exception {
        mockMvc.perform(delete("/api/v1/users/" + staffId).header("X-User-Id", adminId))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/v1/users").param("active", "true"))
                .andExpect(jsonPath("$.length()").value(1));
        // A deactivated user can no longer act
        mockMvc.perform(post("/api/v1/users").header("X-User-Id", staffId)
                        .contentType(MediaType.APPLICATION_JSON).content(NEW_STUDENT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminCannotDeactivateSelf() throws Exception {
        mockMvc.perform(delete("/api/v1/users/" + adminId).header("X-User-Id", adminId))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateWithDepartmentAndDepartmentDeleteIsBlocked() throws Exception {
        String deptLocation = mockMvc.perform(post("/api/v1/departments").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Software Engineering\",\"code\":\"SWE\"}"))
                .andReturn().getResponse().getHeader("Location");
        String deptId = deptLocation.substring(deptLocation.lastIndexOf('/') + 1);

        mockMvc.perform(put("/api/v1/users/" + staffId).header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"fullName":"Test Staff","email":"staff@test.dev","universityId":"EMP-9",
                                 "role":"STAFF","departmentId":%s}
                                """.formatted(deptId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.department.code").value("SWE"));

        mockMvc.perform(delete(deptLocation).header("X-User-Id", adminId))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_IN_USE"));
    }
}
