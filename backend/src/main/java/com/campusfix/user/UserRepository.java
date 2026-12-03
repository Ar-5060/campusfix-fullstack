package com.campusfix.user;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByUniversityIdIgnoreCase(String universityId);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    boolean existsByUniversityIdIgnoreCaseAndIdNot(String universityId, Long id);

    boolean existsByDepartmentId(Long departmentId);

    /** @EntityGraph loads the department in the same query (avoids the N+1 problem). */
    @EntityGraph(attributePaths = "department")
    List<User> findAllByOrderByRoleAscFullNameAsc();

    @EntityGraph(attributePaths = "department")
    Optional<User> findWithDepartmentById(Long id);
}
