package com.skillbridge.repository;

import com.skillbridge.entity.Offer;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OfferRepository extends JpaRepository<Offer, Long> {

    // Les offres d'un Mentor, les plus récentes d'abord
    List<Offer> findByMentorIdOrderByCreatedAtDesc(Long mentorId);

    // Le public ne voit que les offres actives
    Optional<Offer> findByIdAndActiveTrue(Long id);

    // « une offre utilise-t-elle cette compétence ? » (pour compléter le sprint 2)
    boolean existsBySkillId(Long skillId);
}
