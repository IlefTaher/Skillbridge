package com.skillbridge.controller;

import com.skillbridge.dtos.AvailabilityRequest;
import com.skillbridge.dtos.AvailabilityResponse;
import com.skillbridge.services.AvailabilityService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mentor/availabilities")
public class MentorAvailabilityController {

    private final AvailabilityService availabilityService;

    public MentorAvailabilityController(AvailabilityService availabilityService) {
        this.availabilityService = availabilityService;
    }

    @GetMapping
    public List<AvailabilityResponse> mine() {
        return availabilityService.myAvailabilities();
    }

    @PostMapping
    public ResponseEntity<AvailabilityResponse> create(@Valid @RequestBody AvailabilityRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(availabilityService.create(request));
    }

    @PutMapping("/{id}")
    public AvailabilityResponse update(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return availabilityService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        availabilityService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
