package com.skillbridge.dtos;

import com.skillbridge.entity.Skill;

public record SkillResponseDTO(Long id, String name, Long categoryId) {

    public static SkillResponseDTO from(Skill skill) {
        Long categoryId = skill.getCategory() == null ? null : skill.getCategory().getId();
        return new SkillResponseDTO(skill.getId(), skill.getName(), categoryId);
    }
}