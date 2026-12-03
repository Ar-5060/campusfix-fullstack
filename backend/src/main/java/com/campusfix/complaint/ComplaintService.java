package com.campusfix.complaint;

import com.campusfix.category.Category;
import com.campusfix.category.CategoryRepository;
import com.campusfix.common.dto.PageResponse;
import com.campusfix.common.exception.BadRequestException;
import com.campusfix.common.exception.ForbiddenException;
import com.campusfix.common.exception.InvalidStatusTransitionException;
import com.campusfix.common.exception.ResourceNotFoundException;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.complaint.dto.AssignRequest;
import com.campusfix.complaint.dto.ComplaintFilter;
import com.campusfix.complaint.dto.ComplaintListItem;
import com.campusfix.complaint.dto.ComplaintRequest;
import com.campusfix.complaint.dto.ComplaintResponse;
import com.campusfix.complaint.dto.HistoryResponse;
import com.campusfix.complaint.dto.StatusChangeRequest;
import com.campusfix.complaint.history.ComplaintHistory;
import com.campusfix.complaint.history.ComplaintHistoryRepository;
import com.campusfix.complaint.history.HistoryAction;
import com.campusfix.department.Department;
import com.campusfix.department.DepartmentRepository;
import com.campusfix.user.Role;
import com.campusfix.user.User;
import com.campusfix.user.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.Year;
import java.time.ZoneOffset;
import java.util.List;

/**
 * All complaint business rules. Every change writes a history row in the SAME transaction,
 * so a status change can never exist without its history entry.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ComplaintService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintHistoryRepository historyRepository;
    private final CategoryRepository categoryRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ComplaintPermissions permissions;
    private final ComplaintMapper mapper;

    // ---------- read ----------

    public PageResponse<ComplaintListItem> search(ComplaintFilter filter, Pageable pageable, CurrentUser user) {
        var page = complaintRepository.findAll(ComplaintSpecifications.matches(filter, user), pageable);
        return PageResponse.from(page, mapper::toListItem);
    }

    public ComplaintResponse findById(Long id, CurrentUser user) {
        return toResponse(getVisible(id, user), user);
    }

    public List<HistoryResponse> history(Long id, CurrentUser user) {
        getVisible(id, user);
        return historyRepository.findByComplaintIdOrderByChangedAtAscIdAsc(id).stream()
                .map(mapper::toHistory)
                .toList();
    }

    // ---------- write ----------

    @Transactional
    public ComplaintResponse create(ComplaintRequest request, CurrentUser user) {
        user.requireRole(Role.STUDENT);
        Complaint c = new Complaint();
        apply(c, request);
        c.setStatus(ComplaintStatus.OPEN);
        c.setCreatedBy(userRepository.getReferenceById(user.id()));
        complaintRepository.save(c);   // IDENTITY: the INSERT runs now, so the id is ready
        c.setTicketNo("CF-%d-%05d".formatted(Year.now(ZoneOffset.UTC).getValue(), c.getId()));
        record(c, HistoryAction.CREATED, null, ComplaintStatus.OPEN, user, null, null);
        return toResponse(c, user);
    }

    @Transactional
    public ComplaintResponse update(Long id, ComplaintRequest request, CurrentUser user) {
        Complaint c = getVisible(id, user);
        if (!c.isCreatedBy(user.id())) {
            throw new ForbiddenException("Only the student who reported this complaint can edit it");
        }
        if (c.getStatus() != ComplaintStatus.OPEN) {
            throw new InvalidStatusTransitionException("A complaint can only be edited while it is OPEN");
        }
        apply(c, request);
        record(c, HistoryAction.UPDATED, ComplaintStatus.OPEN, ComplaintStatus.OPEN, user, null, null);
        return toResponse(c, user);
    }

    @Transactional
    public ComplaintResponse assign(Long id, AssignRequest request, CurrentUser user) {
        user.requireAdmin();
        Complaint c = getVisible(id, user);
        ComplaintStatus from = c.getStatus();
        boolean firstAssign = from == ComplaintStatus.OPEN;
        boolean reassign = from == ComplaintStatus.ASSIGNED || from == ComplaintStatus.IN_PROGRESS;
        if (!firstAssign && !reassign) {
            throw new InvalidStatusTransitionException("Cannot assign a complaint that is " + from);
        }
        User staff = userRepository.findById(request.staffId())
                .filter(u -> u.isActive() && u.getRole() == Role.STAFF)
                .orElseThrow(() -> new BadRequestException("User " + request.staffId() + " is not an active staff member"));
        if (c.isAssignedTo(staff.getId())) {
            throw new BadRequestException("Complaint is already assigned to " + staff.getFullName());
        }

        c.setAssignedTo(staff);
        ComplaintStatus to = firstAssign ? ComplaintStatus.ASSIGNED : from;
        c.setStatus(to);
        record(c, firstAssign ? HistoryAction.ASSIGNED : HistoryAction.REASSIGNED, from, to, user, staff,
                request.note());
        return toResponse(c, user);
    }

    @Transactional
    public ComplaintResponse changeStatus(Long id, StatusChangeRequest request, CurrentUser user) {
        Complaint c = getVisible(id, user);
        ComplaintStatus from = c.getStatus();
        ComplaintStatus to = request.status();

        if (to == ComplaintStatus.ASSIGNED) {
            throw new BadRequestException("Use PATCH /complaints/{id}/assign to assign a complaint");
        }
        // 1) Is the move allowed by the lifecycle at all?  -> 409
        if (!from.canTransitionTo(to)) {
            throw new InvalidStatusTransitionException("Cannot change status from " + from + " to " + to);
        }
        // 2) Is THIS user allowed to make it?               -> 403
        ComplaintAction action = permissions.actionFor(from, to, c, user);
        if (action == null || !permissions.can(action, c, user)) {
            throw new ForbiddenException("You are not allowed to " + action + " this complaint");
        }
        // 3) Is the required note there?                    -> 400
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        boolean noteRequired = action == ComplaintAction.RESOLVE || action == ComplaintAction.REJECT
                || action == ComplaintAction.CANCEL || action == ComplaintAction.REOPEN;
        if (noteRequired && note == null) {
            throw new BadRequestException("A note is required to " + action.name().toLowerCase() + " a complaint");
        }

        c.setStatus(to);
        if (to == ComplaintStatus.RESOLVED) {
            c.setResolutionNote(note);
            c.setResolvedAt(Instant.now());
        } else if (action == ComplaintAction.REOPEN) {
            c.setResolutionNote(null);
            c.setResolvedAt(null);
        }
        record(c, HistoryAction.STATUS_CHANGED, from, to, user, null, note);
        return toResponse(c, user);
    }

    // ---------- helpers ----------

    /** Not found AND not visible both return 404, so students can't probe other people's ids. */
    private Complaint getVisible(Long id, CurrentUser user) {
        return complaintRepository.findWithDetailsById(id)
                .filter(c -> permissions.canView(c, user))
                .orElseThrow(() -> new ResourceNotFoundException("Complaint", id));
    }

    private void apply(Complaint c, ComplaintRequest request) {
        Category category = categoryRepository.findById(request.categoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Category", request.categoryId()));
        if (!category.isActive()) {
            throw new BadRequestException("Category '" + category.getName() + "' is no longer active");
        }
        Department department = departmentRepository.findById(request.departmentId())
                .orElseThrow(() -> new ResourceNotFoundException("Department", request.departmentId()));
        c.setTitle(request.title().trim());
        c.setDescription(request.description().trim());
        c.setLocation(request.location().trim());
        c.setPriority(request.priority());
        c.setCategory(category);
        c.setDepartment(department);
    }

    private void record(Complaint c, HistoryAction action, ComplaintStatus from, ComplaintStatus to,
                        CurrentUser actor, User assignee, String note) {
        ComplaintHistory h = new ComplaintHistory();
        h.setComplaint(c);
        h.setAction(action);
        h.setFromStatus(from);
        h.setToStatus(to);
        h.setChangedBy(userRepository.getReferenceById(actor.id()));
        h.setAssignee(assignee);
        h.setNote(note == null || note.isBlank() ? null : note.trim());
        h.setChangedAt(Instant.now());
        historyRepository.save(h);
    }

    private ComplaintResponse toResponse(Complaint c, CurrentUser user) {
        return mapper.toResponse(c, permissions.allowedActions(c, user));
    }
}
