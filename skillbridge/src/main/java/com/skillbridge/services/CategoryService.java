package com.skillbridge.services;

import com.skillbridge.dtos.CategoryRequest;
import com.skillbridge.dtos.CategoryResponse;
import com.skillbridge.entity.Category;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.CategoryRepository;
import com.skillbridge.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SkillRepository skillRepository;

    public CategoryService(CategoryRepository categoryRepository, SkillRepository skillRepository) {
        this.categoryRepository = categoryRepository;
        this.skillRepository = skillRepository;
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        String name = request.name().trim();
        // R-CAT-01 : pas deux catégories avec le même nom (casse ignorée)
        if (categoryRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Cette catégorie existe déjà");
        }
        Category category = new Category();
        category.setName(name);
        return CategoryResponse.from(categoryRepository.save(category));
    }

    @Transactional(readOnly = true)
    public List<Category> getAllCategories() {
        return categoryRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Category getCategoryById(Long id) {
        return getOrThrow(id);
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category existing = getOrThrow(id);
        String name = request.name().trim();
        // R-CAT-01 : le nom ne doit pas appartenir à une AUTRE catégorie
        if (categoryRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Cette catégorie existe déjà");
        }
        existing.setName(name);
        // Pas de save() : la catégorie est gérée par la transaction
        return CategoryResponse.from(existing);
    }

    @Transactional
    public void delete(Long id) {
        Category existing = getOrThrow(id);
        // R-CAT-04 : on ne supprime pas une catégorie qui contient encore des compétences
        if (skillRepository.existsByCategoryId(id)) {
            throw new ConflictException("Cette catégorie contient des compétences");
        }
        categoryRepository.delete(existing);
    }

    private Category getOrThrow(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));
    }
}