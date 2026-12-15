package com.skillbridge.services;

import com.skillbridge.dtos.AvailabilityRequest;
import com.skillbridge.dtos.AvailabilityResponse;
import com.skillbridge.entity.Availability;
import com.skillbridge.entity.User;
import com.skillbridge.exception.BadRequestException;
import com.skillbridge.exception.ConflictException;
import com.skillbridge.exception.NotFoundException;
import com.skillbridge.repository.AvailabilityRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Comparator;
import java.util.List;

@Service
public class AvailabilityService {

    private final AvailabilityRepository availabilityRepository;
    private final CurrentUserService currentUserService;

    public AvailabilityService(AvailabilityRepository availabilityRepository,
                               CurrentUserService currentUserService) {
        this.availabilityRepository = availabilityRepository;
        this.currentUserService = currentUserService;
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> myAvailabilities() {
        User mentor = currentUserService.getCurrentMentor();
        // On trie en Java : en base, l'enum est enregistré en texte (FRIDAY avant MONDAY)
        return availabilityRepository.findByMentorId(mentor.getId()).stream()
                .sorted(Comparator.comparing(Availability::getDayOfWeek)
                        .thenComparing(Availability::getStartTime))
                .map(AvailabilityResponse::from)
                .toList();
    }

    @Transactional
    public AvailabilityResponse create(AvailabilityRequest request) {
        User mentor = currentUserService.getCurrentMentor();
        checkTimes(request);   // R-AV-01

        // R-AV-02 : pas de chevauchement
        if (availabilityRepository.existsOverlap(
                mentor.getId(), request.dayOfWeek(), request.startTime(), request.endTime())) {
            throw new ConflictException("Cette plage chevauche une plage existante");
        }

        Availability availability = new Availability();
        availability.setMentor(mentor);
        availability.setDayOfWeek(request.dayOfWeek());
        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        return AvailabilityResponse.from(availabilityRepository.save(availability));
    }

    @Transactional
    public AvailabilityResponse update(Long id, AvailabilityRequest request) {
        User mentor = currentUserService.getCurrentMentor();
        Availability availability = getOrThrow(id);
        currentUserService.requireOwner(availability.getMentor().getId()); // R-AV-03 (403)
        checkTimes(request);

        // On ignore la plage elle-même dans la vérification
        if (availabilityRepository.existsOverlapExcluding(
                mentor.getId(), request.dayOfWeek(), request.startTime(), request.endTime(), id)) {
            throw new ConflictException("Cette plage chevauche une plage existante");
        }

        availability.setDayOfWeek(request.dayOfWeek());
        availability.setStartTime(request.startTime());
        availability.setEndTime(request.endTime());
        return AvailabilityResponse.from(availabilityRepository.save(availability));
    }

    @Transactional
    public void delete(Long id) {
        currentUserService.getCurrentMentor();
        Availability availability = getOrThrow(id);
        currentUserService.requireOwner(availability.getMentor().getId());
        availabilityRepository.delete(availability);
    }

    // R-AV-04 : le contrat pour le sprint 5.
    // « Le Mentor est-il disponible entre start et end ? » (sans endpoint : c'est un service interne)
    @Transactional(readOnly = true)
    public boolean isSlotAvailable(Long mentorId, LocalDateTime start, LocalDateTime end) {
        // Un créneau doit commencer avant de finir, et tenir dans une seule journée
        if (!start.isBefore(end) || !start.toLocalDate().equals(end.toLocalDate())) {
            return false;
        }
        return availabilityRepository.existsCoveringWindow(
                mentorId, start.getDayOfWeek(), start.toLocalTime(), end.toLocalTime());
    }

    private Availability getOrThrow(Long id) {
        return availabilityRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Plage horaire introuvable"));
    }

    private void checkTimes(AvailabilityRequest request) {
        LocalTime start = request.startTime();
        LocalTime end = request.endTime();
        if (!start.isBefore(end)) {
            throw new BadRequestException("L'heure de début doit précéder l'heure de fin");
        }
    }
}
