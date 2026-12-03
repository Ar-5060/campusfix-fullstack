package com.campusfix.category;

import com.campusfix.category.dto.CategoryRequest;
import com.campusfix.category.dto.CategoryResponse;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper
public interface CategoryMapper {

    CategoryResponse toResponse(Category category);

    /** active is set by the service (default true), not copied from the request. */
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "active", ignore = true)
    Category toEntity(CategoryRequest request);

    /** Null fields in the request keep the current value (e.g. active not sent = unchanged). */
    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    void updateEntity(CategoryRequest request, @MappingTarget Category category);
}
