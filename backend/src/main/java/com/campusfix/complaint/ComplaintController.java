package com.campusfix.complaint;

import com.campusfix.common.dto.PageResponse;
import com.campusfix.common.exception.BadRequestException;
import com.campusfix.common.security.ActingUser;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.dto.AssignRequest;
import com.campusfix.complaint.dto.ComplaintFilter;
import com.campusfix.complaint.dto.ComplaintListItem;
import com.campusfix.complaint.dto.ComplaintRequest;
import com.campusfix.complaint.dto.ComplaintResponse;
import com.campusfix.complaint.dto.HistoryResponse;
import com.campusfix.complaint.dto.StatusChangeRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/v1/complaints")
@RequiredArgsConstructor
@Tag(name = "Complaints", description = "Submit, track and resolve complaints. All endpoints need X-User-Id")
public class ComplaintController {

    private static final Set<String> SORTABLE = Set.of("createdAt", "updatedAt", "priority", "status", "title");

    private final ComplaintService complaintService;

    @PostMapping
    @Operation(summary = "Submit a complaint (STUDENT)")
    public ResponseEntity<ComplaintResponse> create(@Valid @RequestBody ComplaintRequest request,
                                                    @ActingUser CurrentUser user) {
        ComplaintResponse created = complaintService.create(request, user);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @GetMapping
    @Operation(summary = "List complaints visible to the user, with filters, search and pagination")
    public PageResponse<ComplaintListItem> search(
            @ParameterObject ComplaintFilter filter,
            @ParameterObject @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable,
            @ActingUser CurrentUser user) {
        for (Sort.Order order : pageable.getSort()) {
            if (!SORTABLE.contains(order.getProperty())) {
                throw new BadRequestException("Cannot sort by '" + order.getProperty() + "'. Allowed: " + SORTABLE);
            }
        }
        return complaintService.search(filter, pageable, user);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Complaint details, including allowedActions for this user")
    public ComplaintResponse findById(@PathVariable Long id, @ActingUser CurrentUser user) {
        return complaintService.findById(id, user);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Edit own complaint while OPEN (STUDENT)")
    public ComplaintResponse update(@PathVariable Long id, @Valid @RequestBody ComplaintRequest request,
                                    @ActingUser CurrentUser user) {
        return complaintService.update(id, request, user);
    }

    @PatchMapping("/{id}/assign")
    @Operation(summary = "Assign or reassign to a staff member (ADMIN)")
    public ComplaintResponse assign(@PathVariable Long id, @Valid @RequestBody AssignRequest request,
                                    @ActingUser CurrentUser user) {
        return complaintService.assign(id, request, user);
    }

    @PatchMapping("/{id}/status")
    @Operation(summary = "Change status following the lifecycle (see docs/02-srs.md section 5)")
    public ComplaintResponse changeStatus(@PathVariable Long id, @Valid @RequestBody StatusChangeRequest request,
                                          @ActingUser CurrentUser user) {
        return complaintService.changeStatus(id, request, user);
    }

    @GetMapping("/{id}/history")
    @Operation(summary = "History timeline, oldest first")
    public List<HistoryResponse> history(@PathVariable Long id, @ActingUser CurrentUser user) {
        return complaintService.history(id, user);
    }
}
