package com.skillbridge.dtos;

import com.skillbridge.entity.OfferLevel;
import com.skillbridge.entity.OfferType;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;

public record OfferRequest(
        @NotBlank @Size(max = 150) String title,
        @NotBlank @Size(max = 2000) String description,
        @NotNull Long skillId,
        @NotNull OfferLevel level,
        @NotNull @DecimalMin(value = "0.0", inclusive = false) @Digits(integer = 7, fraction = 3) BigDecimal price,
        @NotNull OfferType type,
        @Min(15) @Max(480) Integer durationMinutes,   // SESSION seulement
        @Min(1) @Max(60) Integer deliveryDays          // TASK seulement
) {}
