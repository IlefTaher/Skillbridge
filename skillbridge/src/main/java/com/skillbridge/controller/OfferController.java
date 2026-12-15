package com.skillbridge.controller;

import com.skillbridge.dtos.OfferResponse;
import com.skillbridge.services.OfferService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/offers")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping("/{id}")
    public OfferResponse get(@PathVariable Long id) {
        return offerService.findPublicById(id);
    }
}
