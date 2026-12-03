package com.campusfix.common.seed;

import com.campusfix.category.Category;
import com.campusfix.category.CategoryRepository;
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

        user("Admin Office", "admin@campusfix.dev", "EMP-0001", Role.ADMIN, dept.get("ADM"));
        user("Rahim Uddin", "rahim.uddin@campusfix.dev", "EMP-1001", Role.STAFF, dept.get("ADM"));
        user("Karim Hossain", "karim.hossain@campusfix.dev", "EMP-1002", Role.STAFF, dept.get("ADM"));
        user("Nusrat Jahan", "nusrat.jahan@campusfix.dev", "221-35-0001", Role.STUDENT, dept.get("SWE"));
        user("Tanvir Ahmed", "tanvir.ahmed@campusfix.dev", "221-15-0002", Role.STUDENT, dept.get("CSE"));

        log.info("Seed done: {} departments, {} categories, {} users",
                departmentRepository.count(), categoryRepository.count(), userRepository.count());
    }

    private void user(String name, String email, String universityId, Role role, Department department) {
        User u = new User();
        u.setFullName(name);
        u.setEmail(email);
        u.setUniversityId(universityId);
        u.setRole(role);
        u.setDepartment(department);
        userRepository.save(u);
    }
}
