package com.skillbridge.controller;

import com.skillbridge.dtos.OfferRequest;
import com.skillbridge.dtos.OfferResponse;
import com.skillbridge.services.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/mentor/offers")
public class MentorOfferController {

    private final OfferService offerService;

    public MentorOfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping
    public List<OfferResponse> myOffers() {
        return offerService.myOffers();
    }

    @PostMapping
    public ResponseEntity<OfferResponse> create(@Valid @RequestBody OfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.create(request));
    }

    @PutMapping("/{id}")
    public OfferResponse update(@PathVariable Long id, @Valid @RequestBody OfferRequest request) {
        return offerService.update(id, request);
    }

    @PatchMapping("/{id}/activate")
    public OfferResponse activate(@PathVariable Long id) {
        return offerService.setActive(id, true);
    }

    @PatchMapping("/{id}/deactivate")
    public OfferResponse deactivate(@PathVariable Long id) {
        return offerService.setActive(id, false);
    }
}
