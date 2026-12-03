package com.campusfix.user;

import com.campusfix.common.security.ActingUser;
import com.campusfix.common.security.CurrentUser;
import com.campusfix.user.dto.UserRequest;
import com.campusfix.user.dto.UserResponse;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Students, staff and admins. GET is open (Choose user screen); writes need an ADMIN X-User-Id")
public class UserController {

    private final UserService userService;

    @GetMapping
    @Operation(summary = "List users, optionally filtered by role and active")
    public List<UserResponse> findAll(@RequestParam(required = false) Role role,
                                      @RequestParam(required = false) Boolean active) {
        return userService.findAll(role, active);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get one user")
    public UserResponse findById(@PathVariable Long id) {
        return userService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Create a user (ADMIN)")
    public ResponseEntity<UserResponse> create(@Valid @RequestBody UserRequest request,
                                               @ActingUser CurrentUser actor) {
        UserResponse created = userService.create(request, actor);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update a user (ADMIN)")
    public UserResponse update(@PathVariable Long id, @Valid @RequestBody UserRequest request,
                               @ActingUser CurrentUser actor) {
        return userService.update(id, request, actor);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Deactivate a user (ADMIN, soft delete)")
    public ResponseEntity<Void> delete(@PathVariable Long id, @ActingUser CurrentUser actor) {
        userService.deactivate(id, actor);
        return ResponseEntity.noContent().build();
    }
}
