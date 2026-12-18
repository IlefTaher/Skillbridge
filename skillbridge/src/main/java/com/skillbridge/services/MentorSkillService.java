package com.skillbridge.services;

import com.skillbridge.dtos.SkillResponseDTO;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.User;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MentorSkillService {

    private final CurrentUserService currentUserService;
    private final SkillRepository skillRepository;

    public MentorSkillService(CurrentUserService currentUserService,
                              SkillRepository skillRepository) {
        this.currentUserService = currentUserService;
        this.skillRepository = skillRepository;
    }

    @Transactional(readOnly = true)
    public List<SkillResponseDTO> mySkills() {
        // Les compétences du Mentor sont déjà sur l'utilisateur : pas besoin d'une requête dédiée
        return currentUserService.getCurrentUser().getSkills().stream()
                .map(SkillResponseDTO::from)
                .toList();
    }

    @Transactional
    public SkillResponseDTO add(Long skillId) {
        Skill skill = skillRepository.findById(skillId)
                .orElseThrow(() -> new NotFoundException("Compétence introuvable"));

        // Le Mentor est celui du jeton : on ne passe JAMAIS un identifiant de Mentor dans l'URL
        User mentor = currentUserService.getCurrentUser();

        // R-CAT-07 : Set.add renvoie false si la compétence est déjà là
        if (!mentor.getSkills().add(skill)) {
            throw new ConflictException("Cette compétence est déjà dans votre profil");
        }
        // Pas de save() : l'utilisateur est géré par la transaction, la liaison est
        // écrite en base à la fin de la méthode
        return SkillResponseDTO.from(skill);
    }

    @Transactional
    public void remove(Long skillId) {
        User mentor = currentUserService.getCurrentUser();
        boolean removed = mentor.getSkills().removeIf(s -> s.getId().equals(skillId));
        if (!removed) {
            throw new NotFoundException("Cette compétence n'est pas dans votre profil");
        }
    }
}