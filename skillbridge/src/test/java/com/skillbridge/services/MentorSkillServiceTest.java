package com.skillbridge.services;
import com.skillbridge.entity.Category;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.User;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;
@ExtendWith(MockitoExtension.class)
class MentorSkillServiceTest {
    @Mock CurrentUserService currentUserService;
    @Mock SkillRepository skillRepository;
    @InjectMocks MentorSkillService mentorSkillService;
    private Skill skill(Long id, String name) {
        Category category = new Category();
        ReflectionTestUtils.setField(category, "id", 1L);
        category.setName("Backend");
        Skill s = new Skill();
        ReflectionTestUtils.setField(s, "id", id);
        s.setName(name);
        s.setCategory(category);
        return s;
    }
    @Test
    void add_ajouteLaCompetenceAuProfil() {   // R-CAT-07
        User mentor = new User();
        Skill java = skill(5L, "Java");
        when(skillRepository.findById(5L)).thenReturn(Optional.of(java));
        when(currentUserService.getCurrentUser()).thenReturn(mentor);
        mentorSkillService.add(5L);
        assertTrue(mentor.getSkills().contains(java));
    }
    @Test
    void add_refuseUnDoublon() {   // R-CAT-07
        User mentor = new User();
        Skill java = skill(5L, "Java");
        mentor.getSkills().add(java);
        when(skillRepository.findById(5L)).thenReturn(Optional.of(java));
        when(currentUserService.getCurrentUser()).thenReturn(mentor);
        assertThrows(ConflictException.class, () -> mentorSkillService.add(5L));
    }
    @Test
    void add_competenceInconnue() {
        when(skillRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> mentorSkillService.add(99L));
    }
    @Test
    void remove_retireLaCompetence() {
        User mentor = new User();
        mentor.getSkills().add(skill(5L, "Java"));
        when(currentUserService.getCurrentUser()).thenReturn(mentor);
        mentorSkillService.remove(5L);
        assertTrue(mentor.getSkills().isEmpty());
    }
    @Test
    void remove_refuseUneCompetenceQueLeMentorNePossedePas() {
        when(currentUserService.getCurrentUser()).thenReturn(new User());
        assertThrows(NotFoundException.class, () -> mentorSkillService.remove(5L));
    }
}