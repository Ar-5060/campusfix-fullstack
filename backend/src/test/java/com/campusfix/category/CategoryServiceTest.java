package com.campusfix.category;

import com.campusfix.category.dto.CategoryRequest;
import com.campusfix.category.dto.CategoryResponse;
import com.campusfix.common.exception.DuplicateResourceException;
import com.campusfix.common.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import static com.campusfix.support.TestUsers.ADMIN;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    CategoryRepository repository;

    CategoryService service;

    @BeforeEach
    void setUp() {
        service = new CategoryService(repository, Mappers.getMapper(CategoryMapper.class));
    }

    private Category category(Long id, String name, boolean active) {
        Category c = new Category();
        c.setId(id);
        c.setName(name);
        c.setActive(active);
        return c;
    }

    @Test
    void createIsActiveByDefault() {
        when(repository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        CategoryResponse result = service.create(new CategoryRequest(" Electrical ", "  ", null), ADMIN);

        assertThat(result.name()).isEqualTo("Electrical");
        assertThat(result.description()).isNull();
        assertThat(result.active()).isTrue();
    }

    @Test
    void createRejectsDuplicateName() {
        when(repository.existsByNameIgnoreCase("Electrical")).thenReturn(true);

        assertThatThrownBy(() -> service.create(new CategoryRequest("Electrical", null, null), ADMIN))
                .isInstanceOf(DuplicateResourceException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void findAllActiveOnlyUsesActiveQuery() {
        when(repository.findByActiveTrueOrderByNameAsc()).thenReturn(List.of(category(1L, "IT", true)));

        assertThat(service.findAll(true)).extracting(CategoryResponse::name).containsExactly("IT");
    }

    @Test
    void updateWithoutActiveKeepsCurrentValue() {
        Category existing = category(3L, "Old", false);
        when(repository.findById(3L)).thenReturn(Optional.of(existing));

        service.update(3L, new CategoryRequest("New", "desc", null), ADMIN);

        assertThat(existing.getName()).isEqualTo("New");
        assertThat(existing.isActive()).isFalse();
    }

    @Test
    void deactivateIsSoftDelete() {
        Category existing = category(4L, "Plumbing", true);
        when(repository.findById(4L)).thenReturn(Optional.of(existing));

        service.deactivate(4L, ADMIN);

        assertThat(existing.isActive()).isFalse();
        verify(repository, never()).delete(any());
    }

    @Test
    void findByIdThrowsWhenMissing() {
        when(repository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(9L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Category not found with id 9");
    }
}
