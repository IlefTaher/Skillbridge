package com.skillbridge.dtos;

import com.skillbridge.entity.Availability;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record AvailabilityResponse(Long id, DayOfWeek dayOfWeek, LocalTime startTime, LocalTime endTime) {

    public static AvailabilityResponse from(Availability a) {
        return new AvailabilityResponse(a.getId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime());
    }
}
