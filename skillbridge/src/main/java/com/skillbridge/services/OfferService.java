package com.skillbridge.services;

import com.skillbridge.dtos.OfferRequest;
import com.skillbridge.dtos.OfferResponse;
import com.skillbridge.entity.Offer;
import com.skillbridge.entity.OfferType;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.User;
import com.skillbridge.exception.BadRequestException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.OfferRepository;
import com.skillbridge.repository.SkillRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class OfferService {

    private final OfferRepository offerRepository;
    private final SkillRepository skillRepository;
    private final CurrentUserService currentUserService;

    public OfferService(OfferRepository offerRepository,
                        SkillRepository skillRepository,
                        CurrentUserService currentUserService) {
        this.offerRepository = offerRepository;
        this.skillRepository = skillRepository;
        this.currentUserService = currentUserService;
    }

    // ---------- Lecture publique ----------

    // R-OFF-07 : le public ne voit que les offres actives
    @Transactional(readOnly = true)
    public OfferResponse findPublicById(Long id) {
        Offer offer = offerRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new NotFoundException("Offre introuvable"));
        return OfferResponse.from(offer);
    }

    // ---------- Espace Mentor ----------

    @Transactional(readOnly = true)
    public List<OfferResponse> myOffers() {
        User mentor = currentUserService.getCurrentMentor();
        return offerRepository.findByMentorIdOrderByCreatedAtDesc(mentor.getId()).stream()
                .map(OfferResponse::from)
                .toList();
    }

    @Transactional
    public OfferResponse create(OfferRequest request) {
        User mentor = currentUserService.getCurrentMentor();
        Skill skill = findSkill(request.skillId());   // R-OFF-03 (404)
        checkMentorHasSkill(mentor, skill);            // R-OFF-04
        checkTypeFields(request);                      // R-OFF-02

        Offer offer = new Offer();
        offer.setMentor(mentor);
        apply(offer, request, skill);
        return OfferResponse.from(offerRepository.save(offer));
    }

    @Transactional
    public OfferResponse update(Long id, OfferRequest request) {
        User mentor = currentUserService.getCurrentMentor();
        Offer offer = getOrThrow(id);
        currentUserService.requireOwner(offer.getMentor().getId()); // R-OFF-05 (403)

        Skill skill = findSkill(request.skillId());
        checkMentorHasSkill(mentor, skill);
        checkTypeFields(request);

        apply(offer, request, skill);
        return OfferResponse.from(offerRepository.save(offer));
    }

    // R-OFF-06 : on désactive au lieu de supprimer (l'historique des réservations en aura besoin)
    @Transactional
    public OfferResponse setActive(Long id, boolean active) {
        currentUserService.getCurrentMentor();
        Offer offer = getOrThrow(id);
        currentUserService.requireOwner(offer.getMentor().getId());

        offer.setActive(active);
        return OfferResponse.from(offerRepository.save(offer));
    }

    // ---------- Outils privés ----------

    private Offer getOrThrow(Long id) {
        return offerRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Offre introuvable"));
    }

    private Skill findSkill(Long skillId) {
        return skillRepository.findById(skillId)
                .orElseThrow(() -> new NotFoundException("Compétence introuvable"));
    }

    // R-OFF-04 : le Mentor ne vend que ce qu'il a déclaré maîtriser
    private void checkMentorHasSkill(User mentor, Skill skill) {
        boolean hasSkill = mentor.getSkills().stream()
                .anyMatch(s -> s.getId().equals(skill.getId()));
        if (!hasSkill) {
            throw new BadRequestException("Ajoute d'abord cette compétence à ton profil");
        }
    }

    // R-OFF-02 : durée pour une SESSION, délai pour une TASK, jamais les deux
    private void checkTypeFields(OfferRequest request) {
        if (request.type() == OfferType.SESSION) {
            if (request.durationMinutes() == null) {
                throw new BadRequestException("Une session doit avoir une durée");
            }
            if (request.deliveryDays() != null) {
                throw new BadRequestException("Une session n'a pas de délai de livraison");
            }
        } else {
            if (request.deliveryDays() == null) {
                throw new BadRequestException("Une tâche doit avoir un délai de livraison");
            }
            if (request.durationMinutes() != null) {
                throw new BadRequestException("Une tâche n'a pas de durée de séance");
            }
        }
    }

    // Copie les champs de la requête dans l'offre
    private void apply(Offer offer, OfferRequest request, Skill skill) {
        offer.setSkill(skill);
        offer.setTitle(request.title().trim());
        offer.setDescription(request.description().trim());
        offer.setLevel(request.level());
        offer.setPrice(request.price());
        offer.setType(request.type());
        offer.setDurationMinutes(request.type() == OfferType.SESSION ? request.durationMinutes() : null);
        offer.setDeliveryDays(request.type() == OfferType.TASK ? request.deliveryDays() : null);
    }
}
