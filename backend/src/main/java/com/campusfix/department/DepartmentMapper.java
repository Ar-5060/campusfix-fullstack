package com.campusfix.department;

import com.campusfix.department.dto.DepartmentRequest;
import com.campusfix.department.dto.DepartmentResponse;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * MapStruct generates the implementation at compile time
 * (look in target/generated-sources/annotations after a build).
 */
@Mapper
public interface DepartmentMapper {

    DepartmentResponse toResponse(Department department);

    @Mapping(target = "id", ignore = true)
    Department toEntity(DepartmentRequest request);

    /** Copies request fields onto an existing entity (used by update). */
    @Mapping(target = "id", ignore = true)
    void updateEntity(DepartmentRequest request, @MappingTarget Department department);
}
