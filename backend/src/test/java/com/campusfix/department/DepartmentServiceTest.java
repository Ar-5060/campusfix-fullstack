package com.campusfix.department;

import com.campusfix.common.exception.DuplicateResourceException;
import com.campusfix.common.exception.ResourceNotFoundException;
import com.campusfix.department.dto.DepartmentRequest;
import com.campusfix.department.dto.DepartmentResponse;
import com.campusfix.common.exception.ForbiddenException;
import com.campusfix.common.exception.ResourceInUseException;
import com.campusfix.user.UserRepository;
import static com.campusfix.support.TestUsers.ADMIN;
import static com.campusfix.support.TestUsers.STUDENT;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Unit test: the repository is mocked, so no database is used. */
@ExtendWith(MockitoExtension.class)
class DepartmentServiceTest {

    @Mock
    DepartmentRepository repository;

    @Mock
    UserRepository userRepository;

    @Mock
    com.campusfix.complaint.ComplaintRepository complaintRepository;

    DepartmentService service;

    @BeforeEach
    void setUp() {
        service = new DepartmentService(repository, Mappers.getMapper(DepartmentMapper.class), userRepository,
                complaintRepository);
    }

    @Test
    void createTrimsNameAndUppercasesCode() {
        when(repository.save(any(Department.class))).thenAnswer(inv -> {
            Department d = inv.getArgument(0);
            d.setId(1L);
            return d;
        });

        DepartmentResponse result = service.create(new DepartmentRequest("  Software Engineering ", "swe"), ADMIN);

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.name()).isEqualTo("Software Engineering");
        assertThat(result.code()).isEqualTo("SWE");
    }

    @Test
    void createRejectsDuplicateCode() {
        when(repository.existsByCodeIgnoreCase("SWE")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new DepartmentRequest("Software Engineering", "SWE"), ADMIN))
                .isInstanceOf(DuplicateResourceException.class)
                .hasMessageContaining("SWE");
        verify(repository, never()).save(any());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Department not found with id 99");
    }

    @Test
    void updateChangesFields() {
        Department existing = new Department();
        existing.setId(5L);
        existing.setName("Old Name");
        existing.setCode("OLD");
        when(repository.findById(5L)).thenReturn(Optional.of(existing));

        DepartmentResponse result = service.update(5L, new DepartmentRequest("New Name", "new"), ADMIN);

        assertThat(result.name()).isEqualTo("New Name");
        assertThat(existing.getCode()).isEqualTo("NEW");
    }

    @Test
    void nonAdminCannotCreate() {
        assertThatThrownBy(() -> service.create(new DepartmentRequest("Software Engineering", "SWE"), STUDENT))
                .isInstanceOf(ForbiddenException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void cannotDeleteDepartmentUsedByUsers() {
        Department d = new Department();
        d.setId(3L);
        when(repository.findById(3L)).thenReturn(Optional.of(d));
        when(userRepository.existsByDepartmentId(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(3L, ADMIN)).isInstanceOf(ResourceInUseException.class);
        verify(repository, never()).delete(any());
    }
}
