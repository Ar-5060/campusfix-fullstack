package com.campusfix.complaint;

import com.campusfix.complaint.dto.ComplaintListItem;
import com.campusfix.complaint.dto.ComplaintResponse;
import com.campusfix.complaint.dto.HistoryResponse;
import com.campusfix.complaint.history.ComplaintHistory;
import com.campusfix.department.DepartmentMapper;
import com.campusfix.user.UserMapper;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(uses = {DepartmentMapper.class, UserMapper.class})
public interface ComplaintMapper {

    /** allowedActions is a second source parameter: MapStruct copies it by name. */
    ComplaintResponse toResponse(Complaint complaint, List<ComplaintAction> allowedActions);

    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "departmentCode", source = "department.code")
    @Mapping(target = "createdByName", source = "createdBy.fullName")
    @Mapping(target = "assignedToName", source = "assignedTo.fullName")
    ComplaintListItem toListItem(Complaint complaint);

    HistoryResponse toHistory(ComplaintHistory history);
}
