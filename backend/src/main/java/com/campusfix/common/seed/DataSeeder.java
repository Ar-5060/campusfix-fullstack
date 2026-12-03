package com.campusfix.common.seed;

import com.campusfix.category.Category;
import com.campusfix.category.CategoryRepository;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.ComplaintService;
import com.campusfix.complaint.ComplaintStatus;
import com.campusfix.complaint.Priority;
import com.campusfix.complaint.dto.AssignRequest;
import com.campusfix.complaint.dto.ComplaintRequest;
import com.campusfix.complaint.dto.StatusChangeRequest;
import com.campusfix.department.Department;
import com.campusfix.department.DepartmentRepository;
import com.campusfix.user.Role;
import com.campusfix.user.User;
import com.campusfix.user.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;

/**
 * Inserts demo data on startup when app.seed.enabled=true AND the users table is empty.
 * Safe to restart: it never inserts twice. Names are fictional.
 */
@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.seed.enabled", havingValue = "true")
public class DataSeeder implements CommandLineRunner {

    private final DepartmentRepository departmentRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ComplaintService complaintService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            log.info("Seed skipped: data already exists");
            return;
        }

        Map<String, Department> dept = new HashMap<>();
        String[][] departments = {
                {"SWE", "Software Engineering"},
                {"CSE", "Computer Science & Engineering"},
                {"EEE", "Electrical & Electronic Engineering"},
                {"BBA", "Business Administration"},
                {"ADM", "Administration & Facilities"},
        };
        for (String[] d : departments) {
            Department department = departmentRepository.findAll().stream()
                    .filter(x -> x.getCode().equals(d[0])).findFirst()
                    .orElseGet(() -> {
                        Department n = new Department();
                        n.setCode(d[0]);
                        n.setName(d[1]);
                        return departmentRepository.save(n);
                    });
            dept.put(d[0], department);
        }

        String[][] categories = {
                {"Electrical", "Lights, fans, sockets, wiring"},
                {"IT & Network", "Computers, projectors, Wi-Fi, LAN"},
                {"Plumbing", "Taps, pipes, washrooms, water supply"},
                {"Furniture", "Chairs, desks, boards, doors"},
                {"Cleaning & Hygiene", "Classrooms, washrooms, waste"},
                {"Air Conditioning", "AC units and ventilation"},
                {"Security", "Locks, CCTV, safety hazards"},
                {"Other", "Anything else"},
        };
        for (String[] c : categories) {
            if (!categoryRepository.existsByNameIgnoreCase(c[0])) {
                Category category = new Category();
                category.setName(c[0]);
                category.setDescription(c[1]);
                categoryRepository.save(category);
            }
        }

        CurrentUser admin = user("Admin Office", "admin@campusfix.dev", "EMP-0001", Role.ADMIN, dept.get("ADM"));
        CurrentUser rahim = user("Rahim Uddin", "rahim.uddin@campusfix.dev", "EMP-1001", Role.STAFF, dept.get("ADM"));
        CurrentUser karim = user("Karim Hossain", "karim.hossain@campusfix.dev", "EMP-1002", Role.STAFF, dept.get("ADM"));
        CurrentUser nusrat = user("Nusrat Jahan", "nusrat.jahan@campusfix.dev", "221-35-0001", Role.STUDENT, dept.get("SWE"));
        CurrentUser tanvir = user("Tanvir Ahmed", "tanvir.ahmed@campusfix.dev", "221-15-0002", Role.STUDENT, dept.get("CSE"));

        seedComplaints(dept, admin, rahim, karim, nusrat, tanvir);

        log.info("Seed done: {} departments, {} categories, {} users and demo complaints",
                departmentRepository.count(), categoryRepository.count(), userRepository.count());
    }

    /**
     * Demo complaints in every status. They go through ComplaintService,
     * so ticket numbers and history rows are created exactly like real ones.
     */
    private void seedComplaints(Map<String, Department> dept, CurrentUser admin, CurrentUser rahim,
                                CurrentUser karim, CurrentUser nusrat, CurrentUser tanvir) {
        Map<String, Long> cat = new HashMap<>();
        categoryRepository.findAll().forEach(c -> cat.put(c.getName(), c.getId()));
        long swe = dept.get("SWE").getId();
        long cse = dept.get("CSE").getId();
        long bba = dept.get("BBA").getId();

        long ac = complaint(nusrat, "AC not working in Room 304",
                "The AC in Room 304 has not been cooling since Monday. A class of 60 students is very uncomfortable.",
                "Room 304, AB-4", Priority.HIGH, cat.get("Air Conditioning"), swe);
        assign(admin, ac, rahim, "Electrical team, please check the AC power line first.");
        status(rahim, ac, ComplaintStatus.IN_PROGRESS, null);

        complaint(nusrat, "Projector shows no signal in Room 501",
                "The projector in Room 501 shows 'No signal' from the HDMI cable. Teachers cannot present slides.",
                "Room 501, AB-4", Priority.HIGH, cat.get("IT & Network"), swe);

        long pc = complaint(tanvir, "Lab PC 12 does not boot",
                "Computer number 12 in Lab 3 gets stuck on the startup screen every time.",
                "Lab 3, AB-1", Priority.MEDIUM, cat.get("IT & Network"), cse);
        assign(admin, pc, karim, null);

        long tap = complaint(tanvir, "Washroom tap leaking on 2nd floor",
                "The tap in the boys' washroom on the 2nd floor keeps leaking and the floor stays wet.",
                "2nd floor washroom, AB-1", Priority.MEDIUM, cat.get("Plumbing"), cse);
        assign(admin, tap, rahim, null);
        status(rahim, tap, ComplaintStatus.IN_PROGRESS, null);
        status(rahim, tap, ComplaintStatus.RESOLVED, "Replaced the tap washer. No more leaking.");
        status(tanvir, tap, ComplaintStatus.CLOSED, null);

        long wire = complaint(nusrat, "Exposed wire near socket in Room 210",
                "There is an exposed electric wire next to the wall socket near the last bench. It looks dangerous.",
                "Room 210, AB-4", Priority.URGENT, cat.get("Electrical"), swe);
        assign(admin, wire, rahim, "Urgent: safety risk.");
        status(rahim, wire, ComplaintStatus.IN_PROGRESS, null);
        status(rahim, wire, ComplaintStatus.RESOLVED, "Covered the wire and replaced the socket box.");

        long chairs = complaint(nusrat, "Broken chairs in Room 304",
                "Three chairs in the back row of Room 304 have broken legs.",
                "Room 304, AB-4", Priority.LOW, cat.get("Furniture"), swe);
        status(admin, chairs, ComplaintStatus.REJECTED, "Duplicate: already reported to the furniture section.");

        complaint(tanvir, "Wi-Fi is very weak in the library",
                "The Wi-Fi signal in the library reading room drops every few minutes.",
                "Central Library, 3rd floor", Priority.MEDIUM, cat.get("IT & Network"), cse);

        long fan = complaint(tanvir, "Ceiling fan making noise",
                "The ceiling fan near the door makes a loud noise during class.",
                "Room 105, AB-1", Priority.LOW, cat.get("Electrical"), cse);
        status(tanvir, fan, ComplaintStatus.REJECTED, "Fixed itself after cleaning, cancelling.");

        long bin = complaint(nusrat, "Dustbins overflowing near cafeteria",
                "The dustbins near the cafeteria are not emptied in the evening and smell bad.",
                "Cafeteria area", Priority.MEDIUM, cat.get("Cleaning & Hygiene"), swe);
        assign(admin, bin, karim, null);
        status(karim, bin, ComplaintStatus.IN_PROGRESS, null);

        complaint(tanvir, "CCTV camera not working at gate 2",
                "The CCTV camera above gate 2 has been off for a week.",
                "Gate 2", Priority.HIGH, cat.get("Security"), bba);
    }

    private long complaint(CurrentUser by, String title, String description, String location,
                           Priority priority, Long categoryId, Long departmentId) {
        return complaintService.create(
                new ComplaintRequest(title, description, location, priority, categoryId, departmentId), by).id();
    }

    private void assign(CurrentUser admin, long complaintId, CurrentUser staff, String note) {
        complaintService.assign(complaintId, new AssignRequest(staff.id(), note), admin);
    }

    private void status(CurrentUser by, long complaintId, ComplaintStatus status, String note) {
        complaintService.changeStatus(complaintId, new StatusChangeRequest(status, note), by);
    }

    private CurrentUser user(String name, String email, String universityId, Role role, Department department) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setUniversityId(universityId);
        u.setRole(role);
        u.setDepartment(department);
        userRepository.save(u);
        return new CurrentUser(u.getId(), u.getFullName(), u.getRole());
    }
}
