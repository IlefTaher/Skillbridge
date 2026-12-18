package com.skillbridge.services;

import com.skillbridge.dtos.OfferRequest;
import com.skillbridge.entity.*;
import com.skillbridge.exception.BadRequestException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.OfferRepository;
import com.skillbridge.repository.SkillRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OfferServiceTest {

    @Mock OfferRepository offerRepository;
    @Mock SkillRepository skillRepository;
    @Mock
    CurrentUserService currentUserService;

    @InjectMocks
    OfferService offerService;

    private Skill sql() {
        Category category = new Category();
        category.setName("Database");
        Skill skill = new Skill();
        ReflectionTestUtils.setField(skill, "id", 1L);
        skill.setName("SQL");
        skill.setCategory(category);
        return skill;
    }

    private User mentor(Long id, Skill... skills) {
        User mentor = new User();
        ReflectionTestUtils.setField(mentor, "id", id);
        mentor.setRole(Role.MENTOR);
        for (Skill skill : skills) {
            mentor.getSkills().add(skill);
        }
        return mentor;
    }

    private OfferRequest request(OfferType type, Integer duration, Integer delivery) {
        return new OfferRequest("SQL pour débutants", "Jointures et requêtes", 1L,
                OfferLevel.BEGINNER, new BigDecimal("20.000"), type, duration, delivery);
    }

    @Test
    void create_refuseUneSessionSansDuree() { // R-OFF-02
        Skill sql = sql();
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L, sql));
        when(skillRepository.findById(1L)).thenReturn(Optional.of(sql));

        assertThrows(BadRequestException.class,
                () -> offerService.create(request(OfferType.SESSION, null, null)));

        verify(offerRepository, never()).save(any());
    }

    @Test
    void create_refuseUneTacheAvecUneDuree() { // R-OFF-02
        Skill sql = sql();
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L, sql));
        when(skillRepository.findById(1L)).thenReturn(Optional.of(sql));

        assertThrows(BadRequestException.class,
                () -> offerService.create(request(OfferType.TASK, 60, 3)));
    }

    @Test
    void create_refuseUneCompetenceInconnue() { // R-OFF-03
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L));
        when(skillRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class,
                () -> offerService.create(request(OfferType.SESSION, 60, null)));
    }

    @Test
    void create_refuseUneCompetenceQueLeMentorNAPas() { // R-OFF-04
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L)); // aucune compétence
        when(skillRepository.findById(1L)).thenReturn(Optional.of(sql()));

        assertThrows(BadRequestException.class,
                () -> offerService.create(request(OfferType.SESSION, 60, null)));
    }

    @Test
    void create_enregistreUneSessionValide() {
        Skill sql = sql();
        User mentor = mentor(1L, sql);
        when(currentUserService.getCurrentMentor()).thenReturn(mentor);
        when(skillRepository.findById(1L)).thenReturn(Optional.of(sql));
        when(offerRepository.save(any(Offer.class))).thenAnswer(inv -> inv.getArgument(0));

        offerService.create(request(OfferType.SESSION, 60, null));

        ArgumentCaptor<Offer> captor = ArgumentCaptor.forClass(Offer.class);
        verify(offerRepository).save(captor.capture());
        Offer saved = captor.getValue();
        assertEquals(OfferType.SESSION, saved.getType());
        assertEquals(60, saved.getDurationMinutes());
        assertNull(saved.getDeliveryDays());
        assertSame(mentor, saved.getMentor());
        assertTrue(saved.isActive());
    }

    @Test
    void update_refuseLOffreDUnAutreMentor() { // R-OFF-05
        User other = mentor(2L);
        Offer offer = new Offer();
        offer.setMentor(other);
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L, sql()));
        when(offerRepository.findById(5L)).thenReturn(Optional.of(offer));
        // requireOwner est une méthode void : on utilise doThrow(...).when(...)
        doThrow(new AccessDeniedException("Cette ressource ne vous appartient pas"))
                .when(currentUserService).requireOwner(2L);

        assertThrows(AccessDeniedException.class,
                () -> offerService.update(5L, request(OfferType.SESSION, 60, null)));

        verify(offerRepository, never()).save(any());
    }

    @Test
    void findPublicById_renvoieNotFoundPourUneOffreInactive() { // R-OFF-07
        when(offerRepository.findByIdAndActiveTrue(3L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> offerService.findPublicById(3L));
    }
}