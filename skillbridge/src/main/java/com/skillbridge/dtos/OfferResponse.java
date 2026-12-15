package com.skillbridge.dtos;

import com.skillbridge.entity.Offer;
import com.skillbridge.entity.OfferLevel;
import com.skillbridge.entity.OfferType;
import com.skillbridge.entity.Skill;
import com.skillbridge.entity.User;

import java.math.BigDecimal;

public record OfferResponse(
        Long id,
        String title,
        String description,
        Long skillId,
        String skillName,
        String categoryName,
        OfferLevel level,
        BigDecimal price,
        OfferType type,
        Integer durationMinutes,
        Integer deliveryDays,
        boolean active,
        Long mentorId,
        String mentorName
) {
    public static OfferResponse from(Offer offer) {
        Skill skill = offer.getSkill();
        User mentor = offer.getMentor();
        return new OfferResponse(
                offer.getId(),
                offer.getTitle(),
                offer.getDescription(),
                skill.getId(),
                skill.getName(),
                skill.getCategory().getName(),
                offer.getLevel(),
                offer.getPrice(),
                offer.getType(),
                offer.getDurationMinutes(),
                offer.getDeliveryDays(),
                offer.isActive(),
                mentor.getId(),
                mentor.getFirstName() + " " + mentor.getLastName());
    }
}
