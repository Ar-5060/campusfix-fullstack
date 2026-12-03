package com.campusfix.department;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data writes the SQL for these methods from their names.
 */
public interface DepartmentRepository extends JpaRepository<Department, Long> {

    boolean existsByNameIgnoreCase(String name);

    boolean existsByCodeIgnoreCase(String code);

    /** Used on update: is the name taken by a *different* department? */
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
