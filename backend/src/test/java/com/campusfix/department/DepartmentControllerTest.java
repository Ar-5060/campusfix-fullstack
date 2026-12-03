package com.campusfix.department;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import com.campusfix.support.TestUsers;
import com.campusfix.user.Role;
import com.campusfix.user.UserRepository;

import static org.hamcrest.Matchers.endsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack test: real controller, service, JPA and H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class DepartmentControllerTest {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    DepartmentRepository repository;

    @Autowired
    UserRepository userRepository;

    String adminId;

    @BeforeEach
    void cleanDatabase() {
        userRepository.deleteAll();
        repository.deleteAll();
        adminId = TestUsers.save(userRepository, "Test Admin", Role.ADMIN);
    }

    private String create(String name, String code) throws Exception {
        return mockMvc.perform(post("/api/v1/departments").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"%s\",\"code\":\"%s\"}".formatted(name, code)))
                .andReturn().getResponse().getHeader("Location");
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        mockMvc.perform(post("/api/v1/departments").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Software Engineering\",\"code\":\"swe\"}"))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", endsWith("/api/v1/departments/" +
                        repository.findAll().get(0).getId())))
                .andExpect(jsonPath("$.code").value("SWE"));
    }

    @Test
    void createWithInvalidBodyReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/departments").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"code\":\"S1\"}"))   // name missing, code has a digit
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"))
                .andExpect(jsonPath("$.fieldErrors.length()").value(2));
    }

    @Test
    void duplicateCodeReturns409() throws Exception {
        create("Software Engineering", "SWE");

        mockMvc.perform(post("/api/v1/departments").header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Something Else\",\"code\":\"swe\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DUPLICATE_RESOURCE"));
    }

    @Test
    void fullCrudFlow() throws Exception {
        String location = create("Computer Science", "CSE");

        mockMvc.perform(get("/api/v1/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(put(location).header("X-User-Id", adminId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Computer Science & Engineering\",\"code\":\"CSE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Computer Science & Engineering"));

        mockMvc.perform(delete(location).header("X-User-Id", adminId)).andExpect(status().isNoContent());
        mockMvc.perform(get(location)).andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }
}
