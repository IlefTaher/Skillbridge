package com.skillbridge.repository;

import com.skillbridge.entity.Skill;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SkillRepository extends JpaRepository<Skill, Long> {

    @Query("select s from User u join u.skills s join fetch s.category where u.id = :mentorId order by s.name")
    List<Skill> findByMentorId(@Param("mentorId") Long mentorId);

    // Toutes les compétences d'une catégorie donnée
    List<Skill> findByCategoryId(Long categoryId);

    boolean existsByCategoryId(Long categoryId);

    // Recherche partielle, insensible à la casse (utile pour une barre de recherche)
    List<Skill> findByNameContainingIgnoreCase(String keyword);

    // Règle métier : empêcher les doublons de nom
    boolean existsByNameIgnoreCase(String name);

    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}