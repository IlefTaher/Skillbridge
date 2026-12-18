package com.skillbridge.services;

import com.skillbridge.dtos.SkillRequestDTO;
import com.skillbridge.entity.Category;
import com.skillbridge.entity.Skill;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.CategoryRepository;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SkillServiceTest {

    @Mock SkillRepository skillRepository;
    @Mock CategoryRepository categoryRepository;
    @Mock UserRepository userRepository;
    @InjectMocks SkillService skillService;

    private Category category(Long id) {
        Category c = new Category();
        ReflectionTestUtils.setField(c, "id", id);
        c.setName("Backend");
        return c;
    }

    private Skill skill(Long id, String name, Category category) {
        Skill s = new Skill();
        ReflectionTestUtils.setField(s, "id", id);
        s.setName(name);
        s.setCategory(category);
        return s;
    }

    @Test
    void create_refuseUnNomDejaPris() {   // R-CAT-02
        when(skillRepository.existsByNameIgnoreCase("Java")).thenReturn(true);

        assertThrows(ConflictException.class,
                () -> skillService.create(new SkillRequestDTO("Java", 1L)));
        verify(skillRepository, never()).save(any());
    }

    @Test
    void create_refuseUneCategorieInconnue() {   // R-CAT-03
        when(skillRepository.existsByNameIgnoreCase("Kotlin")).thenReturn(false);
        when(categoryRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> skillService.create(new SkillRequestDTO("Kotlin", 99L)));
        verify(skillRepository, never()).save(any());
    }

    @Test
    void create_rattacheLaCompetenceASaCategorie() {   // R-CAT-03
        Category backend = category(1L);
        when(skillRepository.existsByNameIgnoreCase("Kotlin")).thenReturn(false);
        when(categoryRepository.findById(1L)).thenReturn(Optional.of(backend));
        when(skillRepository.save(any(Skill.class))).thenAnswer(inv -> inv.getArgument(0));

        var response = skillService.create(new SkillRequestDTO(" Kotlin ", 1L));

        assertEquals("Kotlin", response.name());
        assertEquals(1L, response.categoryId());
    }

    @Test
    void delete_refuseUneCompetenceUtiliseeParUnMentor() {   // R-CAT-06
        Skill java = skill(5L, "Java", category(1L));
        when(skillRepository.findById(5L)).thenReturn(Optional.of(java));
        when(userRepository.existsBySkillsId(5L)).thenReturn(true);

        assertThrows(ConflictException.class, () -> skillService.delete(5L));
        verify(skillRepository, never()).delete(any());
    }

    @Test
    void delete_supprimeUneCompetenceInutilisee() {
        Skill rust = skill(6L, "Rust", category(1L));
        when(skillRepository.findById(6L)).thenReturn(Optional.of(rust));
        when(userRepository.existsBySkillsId(6L)).thenReturn(false);

        skillService.delete(6L);

        verify(skillRepository).delete(rust);
    }
}