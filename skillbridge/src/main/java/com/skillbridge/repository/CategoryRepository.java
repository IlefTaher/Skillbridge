package com.skillbridge.repository;

import com.skillbridge.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    // Règle métier "nom unique" : utile pour empêcher les doublons de catégorie
    boolean existsByName(String name);

    // R-CAT-01 : unicité du nom, sans tenir compte de la casse
    boolean existsByNameIgnoreCase(String name);

    // R-CAT-01 pour une modification : on ignore la catégorie elle-même
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}