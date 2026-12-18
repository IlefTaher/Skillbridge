package com.skillbridge.services;

import com.skillbridge.dtos.AvailabilityRequest;
import com.skillbridge.entity.Availability;
import com.skillbridge.entity.Role;
import com.skillbridge.entity.User;
import com.skillbridge.exception.BadRequestException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.repository.AvailabilityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AvailabilityServiceTest {

    @Mock AvailabilityRepository availabilityRepository;
    @Mock
    CurrentUserService currentUserService;

    @InjectMocks
    AvailabilityService availabilityService;

    private User mentor(Long id) {
        User mentor = new User();
        mentor.setId(id);
        mentor.setRole(Role.MENTOR);
        return mentor;
    }

    private AvailabilityRequest monday(int startHour, int endHour) {
        return new AvailabilityRequest(DayOfWeek.MONDAY, LocalTime.of(startHour, 0), LocalTime.of(endHour, 0));
    }

    @Test
    void create_refuseUneHeureDeDebutApresLaFin() { // R-AV-01
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L));

        assertThrows(BadRequestException.class, () -> availabilityService.create(monday(20, 17)));

        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void create_refuseUnChevauchement() { // R-AV-02
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L));
        when(availabilityRepository.existsOverlap(1L, DayOfWeek.MONDAY, LocalTime.of(19, 0), LocalTime.of(21, 0)))
                .thenReturn(true);

        assertThrows(ConflictException.class, () -> availabilityService.create(monday(19, 21)));

        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void create_enregistreUnePlageValide() {
        User mentor = mentor(1L);
        when(currentUserService.getCurrentMentor()).thenReturn(mentor);
        when(availabilityRepository.existsOverlap(any(), any(), any(), any())).thenReturn(false);
        when(availabilityRepository.save(any(Availability.class))).thenAnswer(inv -> inv.getArgument(0));

        availabilityService.create(monday(17, 20));

        ArgumentCaptor<Availability> captor = ArgumentCaptor.forClass(Availability.class);
        verify(availabilityRepository).save(captor.capture());
        assertSame(mentor, captor.getValue().getMentor());
        assertEquals(LocalTime.of(17, 0), captor.getValue().getStartTime());
    }

    @Test
    void update_refuseLaPlageDUnAutreMentor() { // R-AV-03
        Availability availability = new Availability();
        availability.setMentor(mentor(2L));
        when(currentUserService.getCurrentMentor()).thenReturn(mentor(1L));
        when(availabilityRepository.findById(7L)).thenReturn(Optional.of(availability));
        doThrow(new AccessDeniedException("Cette ressource ne vous appartient pas"))
                .when(currentUserService).requireOwner(2L);

        assertThrows(AccessDeniedException.class, () -> availabilityService.update(7L, monday(17, 20)));

        verify(availabilityRepository, never()).save(any());
    }

    @Test
    void isSlotAvailable_vraiSiUnePlageCouvreLeCreneau() { // R-AV-04
        // le 14 décembre 2026 est un lundi
        LocalDateTime start = LocalDateTime.of(2026, 12, 14, 17, 0);
        LocalDateTime end = LocalDateTime.of(2026, 12, 14, 18, 0);
        when(availabilityRepository.existsCoveringWindow(
                1L, DayOfWeek.MONDAY, LocalTime.of(17, 0), LocalTime.of(18, 0))).thenReturn(true);

        assertTrue(availabilityService.isSlotAvailable(1L, start, end));
    }

    @Test
    void isSlotAvailable_fauxSiLeCreneauChevaucheMinuit() { // R-AV-04
        LocalDateTime start = LocalDateTime.of(2026, 12, 14, 23, 30);
        LocalDateTime end = LocalDateTime.of(2026, 12, 15, 0, 30);

        assertFalse(availabilityService.isSlotAvailable(1L, start, end));

        verifyNoInteractions(availabilityRepository);
    }

    @Test
    void isSlotAvailable_fauxSiLeDebutNEstPasAvantLaFin() { // R-AV-04
        LocalDateTime time = LocalDateTime.of(2026, 12, 14, 17, 0);

        assertFalse(availabilityService.isSlotAvailable(1L, time, time));
    }
}
