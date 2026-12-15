//nzidouha ta7t l code mt3 l classe hedi
/* @Test
void delete_refuseUneCompetenceUtiliseeParUneOffre() { // complète R-SKILL-03
    Skill skill = new Skill();
    skill.setId(1L);
    when(skillRepository.findById(1L)).thenReturn(Optional.of(skill));
    when(userRepository.existsBySkills_Id(1L)).thenReturn(false);
    when(offerRepository.existsBySkillId(1L)).thenReturn(true);

    assertThrows(ConflictException.class, () -> skillService.delete(1L));

    verify(skillRepository, never()).delete(any());
}*/