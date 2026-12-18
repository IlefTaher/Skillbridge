package com.skillbridge.services;

import com.skillbridge.dtos.CategoryRequest;
import com.skillbridge.entity.Category;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.CategoryRepository;
import com.skillbridge.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.junit.jupiter.api.Assertions;
import org.mockito.ArgumentMatchers;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock CategoryRepository categoryRepository;
    @Mock SkillRepository skillRepository;
    @InjectMocks CategoryService categoryService;

    private Category category(Long id, String name) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", id);
        c.setName(name);
        return c;
    }

    @Test
    void create_refuseUnNomDejaPris() {   // R-CAT-01
        Mockito.when(categoryRepository.existsByNameIgnoreCase("Backend")).thenReturn(true);

        // le nom est nettoyé (trim) avant la comparaison
        Assertions.assertThrows(ConflictException.class,
                () -> categoryService.create(new CategoryRequest(" Backend ")));
        Mockito.verify(categoryRepository, Mockito.never()).save(ArgumentMatchers.any());
    }

    @Test
    void create_enregistreUnNomLibre() {
        Mockito.when(categoryRepository.existsByNameIgnoreCase("Cloud")).thenReturn(false);
        Mockito.when(categoryRepository.save(ArgumentMatchers.any(Category.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = categoryService.create(new CategoryRequest(" Cloud "));

        Assertions.assertEquals("Cloud", response.name());
    }

    @Test
    void update_refuseLeNomDUneAutreCategorie() {   // R-CAT-01
        Mockito.when(categoryRepository.findById(1L)).thenReturn(Optional.of(category(1L, "Backend")));
        Mockito.when(categoryRepository.existsByNameIgnoreCaseAndIdNot("Frontend", 1L)).thenReturn(true);

        Assertions.assertThrows(ConflictException.class,
                () -> categoryService.update(1L, new CategoryRequest("Frontend")));
    }

    @Test
    void update_categorieInconnue() {
        Mockito.when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        Assertions.assertThrows(NotFoundException.class,
                () -> categoryService.update(99L, new CategoryRequest("X")));
    }

    @Test
    void delete_refuseUneCategorieNonVide() {   // R-CAT-04
        Category backend = category(1L, "Backend");
        Mockito.when(categoryRepository.findById(1L)).thenReturn(Optional.of(backend));
        Mockito.when(skillRepository.existsByCategoryId(1L)).thenReturn(true);

        Assertions.assertThrows(ConflictException.class, () -> categoryService.delete(1L));
        Mockito.verify(categoryRepository, Mockito.never()).delete(ArgumentMatchers.any());
    }

    @Test
    void delete_supprimeUneCategorieVide() {
        Category vide = category(2L, "Vide");
        Mockito.when(categoryRepository.findById(2L)).thenReturn(Optional.of(vide));
        Mockito.when(skillRepository.existsByCategoryId(2L)).thenReturn(false);

        categoryService.delete(2L);

        Mockito.verify(categoryRepository).delete(vide);
    }
}