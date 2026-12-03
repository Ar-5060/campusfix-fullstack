package com.campusfix.complaint;

import com.campusfix.category.Category;
import com.campusfix.category.CategoryRepository;
import com.campusfix.complaint.history.ComplaintHistoryRepository;
import com.campusfix.department.Department;
import com.campusfix.department.DepartmentRepository;
import com.campusfix.support.TestUsers;
import com.campusfix.user.Role;
import com.campusfix.user.UserRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** End-to-end tests of the complaint workflow through the real API and an H2 database. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ComplaintControllerTest {

    @Autowired MockMvc mockMvc;
    @Autowired ComplaintHistoryRepository historyRepository;
    @Autowired ComplaintRepository complaintRepository;
    @Autowired UserRepository userRepository;
    @Autowired CategoryRepository categoryRepository;
    @Autowired DepartmentRepository departmentRepository;

    String admin, staff, otherStaff, student, otherStudent;
    Long categoryId, departmentId;

    @BeforeEach
    void setUp() {
        cleanUp();
        admin = TestUsers.save(userRepository, "Admin One", Role.ADMIN);
        staff = TestUsers.save(userRepository, "Staff One", Role.STAFF);
        otherStaff = TestUsers.save(userRepository, "Staff Two", Role.STAFF);
        student = TestUsers.save(userRepository, "Student One", Role.STUDENT);
        otherStudent = TestUsers.save(userRepository, "Student Two", Role.STUDENT);

        Category c = new Category();
        c.setName("Air Conditioning");
        categoryId = categoryRepository.save(c).getId();
        Department d = new Department();
        d.setName("Software Engineering");
        d.setCode("SWE");
        departmentId = departmentRepository.save(d).getId();
    }

    /** Other test classes delete users/departments, so leave the DB without complaints. */
    @AfterEach
    void cleanUp() {
        historyRepository.deleteAll();
        complaintRepository.deleteAll();
        userRepository.deleteAll();
        categoryRepository.deleteAll();
        departmentRepository.deleteAll();
    }

    // ---------- helpers ----------

    private String body(String title, String priority) {
        return """
                {"title":"%s","description":"The AC in Room 304 has not been cooling since Monday.",
                 "location":"Room 304, AB-4","priority":"%s","categoryId":%d,"departmentId":%d}
                """.formatted(title, priority, categoryId, departmentId);
    }

    private long create(String userId, String title) throws Exception {
        String json = mockMvc.perform(post("/api/v1/complaints").header("X-User-Id", userId)
                        .contentType(MediaType.APPLICATION_JSON).content(body(title, "HIGH")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }

    private ResultActions assign(long id, String by, String staffId) throws Exception {
        return mockMvc.perform(patch("/api/v1/complaints/" + id + "/assign").header("X-User-Id", by)
                .contentType(MediaType.APPLICATION_JSON).content("{\"staffId\":" + staffId + "}"));
    }

    private ResultActions changeStatus(long id, String by, String status, String note) throws Exception {
        String json = note == null ? "{\"status\":\"%s\"}".formatted(status)
                : "{\"status\":\"%s\",\"note\":\"%s\"}".formatted(status, note);
        return mockMvc.perform(patch("/api/v1/complaints/" + id + "/status").header("X-User-Id", by)
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    // ---------- tests ----------

    @Test
    void studentSubmitsComplaint() throws Exception {
        mockMvc.perform(post("/api/v1/complaints").header("X-User-Id", student)
                        .contentType(MediaType.APPLICATION_JSON).content(body("AC not working", "HIGH")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ticketNo").value(matchesPattern("CF-\\d{4}-\\d{5}")))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.category.name").value("Air Conditioning"))
                .andExpect(jsonPath("$.createdBy.fullName").value("Student One"))
                .andExpect(jsonPath("$.allowedActions", containsInAnyOrder("EDIT", "CANCEL")));
    }

    @Test
    void onlyStudentsCanSubmit() throws Exception {
        mockMvc.perform(post("/api/v1/complaints").header("X-User-Id", staff)
                        .contentType(MediaType.APPLICATION_JSON).content(body("AC not working", "HIGH")))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidBodyReturnsFieldErrors() throws Exception {
        mockMvc.perform(post("/api/v1/complaints").header("X-User-Id", student)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"title\":\"AC\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_FAILED"));
    }

    @Test
    void fullHappyPathWritesHistory() throws Exception {
        long id = create(student, "AC not working");

        assign(id, admin, staff).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedTo.fullName").value("Staff One"));

        changeStatus(id, staff, "IN_PROGRESS", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedActions", contains("RESOLVE")));

        changeStatus(id, staff, "RESOLVED", "Replaced capacitor").andExpect(status().isOk())
                .andExpect(jsonPath("$.resolutionNote").value("Replaced capacitor"))
                .andExpect(jsonPath("$.resolvedAt").exists());

        changeStatus(id, student, "CLOSED", null).andExpect(status().isOk())
                .andExpect(jsonPath("$.allowedActions").isEmpty());

        mockMvc.perform(get("/api/v1/complaints/" + id + "/history").header("X-User-Id", student))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5))
                .andExpect(jsonPath("$[*].action",
                        contains("CREATED", "ASSIGNED", "STATUS_CHANGED", "STATUS_CHANGED", "STATUS_CHANGED")))
                .andExpect(jsonPath("$[1].assignee.fullName").value("Staff One"))
                .andExpect(jsonPath("$[4].toStatus").value("CLOSED"));
    }

    @Test
    void invalidTransitionReturns409() throws Exception {
        long id = create(student, "AC not working");
        changeStatus(id, admin, "RESOLVED", "done").andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_STATUS_TRANSITION"));
    }

    @Test
    void resolveWithoutNoteReturns400() throws Exception {
        long id = create(student, "AC not working");
        assign(id, admin, staff);
        changeStatus(id, staff, "IN_PROGRESS", null);
        changeStatus(id, staff, "RESOLVED", null).andExpect(status().isBadRequest());
    }

    @Test
    void staffWhoIsNotAssigneeCannotSeeIt() throws Exception {
        long id = create(student, "AC not working");
        assign(id, admin, staff);
        changeStatus(id, otherStaff, "IN_PROGRESS", null).andExpect(status().isNotFound());
    }

    @Test
    void studentCannotSeeOthersComplaint() throws Exception {
        long id = create(student, "AC not working");
        mockMvc.perform(get("/api/v1/complaints/" + id).header("X-User-Id", otherStudent))
                .andExpect(status().isNotFound());
    }

    @Test
    void studentCannotStartWork() throws Exception {
        long id = create(student, "AC not working");
        assign(id, admin, staff);
        changeStatus(id, student, "IN_PROGRESS", null).andExpect(status().isForbidden());
    }

    @Test
    void assignToNonStaffReturns400() throws Exception {
        long id = create(student, "AC not working");
        assign(id, admin, otherStudent).andExpect(status().isBadRequest());
    }

    @Test
    void reassignKeepsStatusAndWritesHistory() throws Exception {
        long id = create(student, "AC not working");
        assign(id, admin, staff);
        assign(id, admin, otherStaff).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedTo.fullName").value("Staff Two"));
        mockMvc.perform(get("/api/v1/complaints/" + id + "/history").header("X-User-Id", admin))
                .andExpect(jsonPath("$[2].action").value("REASSIGNED"));
    }

    @Test
    void studentCanCancelOpenAndReopenResolved() throws Exception {
        long cancelled = create(student, "Fan noise in class");
        changeStatus(cancelled, student, "REJECTED", null).andExpect(status().isBadRequest());
        changeStatus(cancelled, student, "REJECTED", "Fixed itself").andExpect(status().isOk());

        long id = create(student, "AC not working");
        assign(id, admin, staff);
        changeStatus(id, staff, "IN_PROGRESS", null);
        changeStatus(id, staff, "RESOLVED", "Fixed");
        changeStatus(id, student, "IN_PROGRESS", "Still not cooling").andExpect(status().isOk())
                .andExpect(jsonPath("$.resolvedAt").doesNotExist());
    }

    @Test
    void editOnlyWhileOpen() throws Exception {
        long id = create(student, "AC not working");
        mockMvc.perform(put("/api/v1/complaints/" + id).header("X-User-Id", student)
                        .contentType(MediaType.APPLICATION_JSON).content(body("AC not cooling at all", "URGENT")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.priority").value("URGENT"));
        assign(id, admin, staff);
        mockMvc.perform(put("/api/v1/complaints/" + id).header("X-User-Id", student)
                        .contentType(MediaType.APPLICATION_JSON).content(body("Try to edit again", "LOW")))
                .andExpect(status().isConflict());
    }

    @Test
    void listIsScopedFilteredAndPaged() throws Exception {
        create(student, "AC not working");
        long second = create(student, "Projector broken");
        create(otherStudent, "Wifi is slow");
        assign(second, admin, staff);

        mockMvc.perform(get("/api/v1/complaints").header("X-User-Id", student))
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/complaints").header("X-User-Id", staff))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].assignedToName").value("Staff One"));
        mockMvc.perform(get("/api/v1/complaints").header("X-User-Id", admin)
                        .param("status", "OPEN").param("size", "1"))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content.length()").value(1));
        mockMvc.perform(get("/api/v1/complaints").header("X-User-Id", admin).param("q", "PROJECTOR"))
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/v1/complaints").header("X-User-Id", admin).param("sort", "password,asc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dashboardCountsAreScoped() throws Exception {
        create(student, "AC not working");
        long id = create(student, "Projector broken");
        create(otherStudent, "Wifi is slow");
        assign(id, admin, staff);

        mockMvc.perform(get("/api/v1/dashboard/summary").header("X-User-Id", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.byStatus.OPEN").value(2))
                .andExpect(jsonPath("$.byStatus.ASSIGNED").value(1))
                .andExpect(jsonPath("$.byStatus.CLOSED").value(0))
                .andExpect(jsonPath("$.byPriority.HIGH").value(3))
                .andExpect(jsonPath("$.recent.length()").value(3));
        mockMvc.perform(get("/api/v1/dashboard/summary").header("X-User-Id", student))
                .andExpect(jsonPath("$.total").value(2));
    }

    @Test
    void departmentWithComplaintsCannotBeDeleted() throws Exception {
        create(student, "AC not working");
        userRepository.findAll().forEach(u -> u.setDepartment(null));
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/v1/departments/" + departmentId).header("X-User-Id", admin))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("RESOURCE_IN_USE"));
    }
}
