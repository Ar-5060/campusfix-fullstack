package com.campusfix.user;

import com.campusfix.department.DepartmentMapper;
import com.campusfix.user.dto.UserResponse;
import com.campusfix.user.dto.UserSummary;
import org.mapstruct.Mapper;

/** uses = DepartmentMapper: MapStruct reuses it to map user.department. */
@Mapper(uses = DepartmentMapper.class)
public interface UserMapper {

    UserResponse toResponse(User user);

    UserSummary toSummary(User user);
}
