package com.skillbridge.services;

import com.skillbridge.dtos.SkillRequestDTO;
import com.skillbridge.dtos.SkillResponseDTO;
import com.skillbridge.entity.Category;
import com.skillbridge.entity.Skill;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.CategoryRepository;
import com.skillbridge.repository.SkillRepository;
import com.skillbridge.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class SkillService {

    private final SkillRepository skillRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;

    public SkillService(SkillRepository skillRepository,
                        CategoryRepository categoryRepository,
                        UserRepository userRepository) {
        this.skillRepository = skillRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public SkillResponseDTO create(SkillRequestDTO request) {
        String name = request.name().trim();
        // R-CAT-02 : nom de compétence unique (casse ignorée)
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw new ConflictException("Cette compétence existe déjà");
        }
        // R-CAT-03 : la catégorie doit exister
        Category category = findCategory(request.categoryId());

        Skill skill = new Skill();
        skill.setName(name);
        skill.setCategory(category);
        return SkillResponseDTO.from(skillRepository.save(skill));
    }

    @Transactional(readOnly = true)
    public List<SkillResponseDTO> getAll() {
        return skillRepository.findAll().stream().map(SkillResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public SkillResponseDTO getById(Long id) {
        return SkillResponseDTO.from(getOrThrow(id));
    }

    @Transactional(readOnly = true)
    public List<SkillResponseDTO> getByCategory(Long categoryId) {
        return skillRepository.findByCategoryId(categoryId).stream()
                .map(SkillResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SkillResponseDTO> search(String keyword) {
        return skillRepository.findByNameContainingIgnoreCase(keyword.trim()).stream()
                .map(SkillResponseDTO::from)
                .toList();
    }

    @Transactional
    public SkillResponseDTO update(Long id, SkillRequestDTO request) {
        Skill skill = getOrThrow(id);
        String name = request.name().trim();
        // R-CAT-02 : le nom ne doit pas appartenir à une AUTRE compétence
        if (skillRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new ConflictException("Cette compétence existe déjà");
        }
        // R-CAT-03 : la catégorie doit exister
        skill.setName(name);
        skill.setCategory(findCategory(request.categoryId()));
        // Pas de save() : la compétence est gérée par la transaction
        return SkillResponseDTO.from(skill);
    }

    @Transactional
    public void delete(Long id) {
        Skill skill = getOrThrow(id);
        // R-CAT-06 : on ne supprime pas une compétence utilisée par un Mentor
        if (userRepository.existsBySkillsId(id)) {
            throw new ConflictException("Cette compétence est utilisée par un mentor");
        }
        skillRepository.delete(skill);
    }

    private Skill getOrThrow(Long id) {
        return skillRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Compétence introuvable"));
    }

    private Category findCategory(Long categoryId) {
        return categoryRepository.findById(categoryId)
                .orElseThrow(() -> new NotFoundException("Catégorie introuvable"));
    }
}