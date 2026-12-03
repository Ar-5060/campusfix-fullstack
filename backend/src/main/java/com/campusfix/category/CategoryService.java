package com.campusfix.category;

import com.campusfix.category.dto.CategoryRequest;
import com.campusfix.category.dto.CategoryResponse;
import com.campusfix.common.exception.DuplicateResourceException;
import com.campusfix.common.exception.ResourceNotFoundException;
import com.campusfix.common.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    /** activeOnly = true -> only active ones (complaint form). Otherwise all (admin page). */
    public List<CategoryResponse> findAll(Boolean activeOnly) {
        List<Category> categories = Boolean.TRUE.equals(activeOnly)
                ? categoryRepository.findByActiveTrueOrderByNameAsc()
                : categoryRepository.findAll(Sort.by("name"));
        return categories.stream().map(categoryMapper::toResponse).toList();
    }

    public CategoryResponse findById(Long id) {
        return categoryMapper.toResponse(getOrThrow(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request, CurrentUser actor) {
        actor.requireAdmin();
        CategoryRequest clean = normalize(request);
        if (categoryRepository.existsByNameIgnoreCase(clean.name())) {
            throw new DuplicateResourceException("Category name already exists: " + clean.name());
        }
        Category category = categoryMapper.toEntity(clean);
        category.setActive(clean.active() == null || clean.active());
        return categoryMapper.toResponse(categoryRepository.save(category));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request, CurrentUser actor) {
        actor.requireAdmin();
        Category category = getOrThrow(id);
        CategoryRequest clean = normalize(request);
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(clean.name(), id)) {
            throw new DuplicateResourceException("Category name already exists: " + clean.name());
        }
        categoryMapper.updateEntity(clean, category);
        return categoryMapper.toResponse(category);
    }

    /** Soft delete: the row stays so old complaints still show their category. */
    @Transactional
    public void deactivate(Long id, CurrentUser actor) {
        actor.requireAdmin();
        getOrThrow(id).setActive(false);
    }

    private Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private CategoryRequest normalize(CategoryRequest request) {
        String description = request.description() == null || request.description().isBlank()
                ? null : request.description().trim();
        return new CategoryRequest(request.name().trim(), description, request.active());
    }
}
