package com.campusfix.department;

import com.campusfix.common.security.ActingUser;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.department.dto.DepartmentRequest;
import com.campusfix.department.dto.DepartmentResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * HTTP layer only: URLs, @Valid, status codes. No business rules here.
 * GET is open (the complaint form needs it). POST/PUT/DELETE need an ADMIN in X-User-Id.
 */
@RestController
@RequestMapping("/api/v1/departments")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "Manage university departments")
public class DepartmentController {

    private final DepartmentService departmentService;

    @GetMapping
    @Operation(summary = "List all departments")
    public List<DepartmentResponse> findAll() {
        return departmentService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one department")
    public DepartmentResponse findById(@PathVariable Long id) {
        return departmentService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a department (ADMIN)")
    public ResponseEntity<DepartmentResponse> create(@Valid @RequestBody DepartmentRequest request,
                                                     @ActingUser CurrentUser actor) {
        DepartmentResponse created = departmentService.create(request, actor);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);   // 201 + Location header
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a department (ADMIN)")
    public DepartmentResponse update(@PathVariable Long id, @Valid @RequestBody DepartmentRequest request,
                                     @ActingUser CurrentUser actor) {
        return departmentService.update(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a department (ADMIN, only if unused)")
    public ResponseEntity<Void> delete(@PathVariable Long id, @ActingUser CurrentUser actor) {
        departmentService.delete(id, actor);
        return ResponseEntity.noContent().build();               // 204
    }
}
