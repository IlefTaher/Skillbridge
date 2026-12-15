package com.skillbridge.repository;

import com.skillbridge.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByMentorId(Long mentorId);

    // Deux plages se chevauchent si chacune commence AVANT que l'autre ne finisse
    @Query("""
            select count(a) > 0 from Availability a
            where a.mentor.id = :mentorId
              and a.dayOfWeek = :day
              and a.startTime < :end
              and a.endTime > :start
            """)
    boolean existsOverlap(@Param("mentorId") Long mentorId,
                          @Param("day") DayOfWeek day,
                          @Param("start") LocalTime start,
                          @Param("end") LocalTime end);

    // Même chose, en ignorant la plage qu'on est en train de modifier
    @Query("""
            select count(a) > 0 from Availability a
            where a.mentor.id = :mentorId
              and a.dayOfWeek = :day
              and a.startTime < :end
              and a.endTime > :start
              and a.id <> :excludeId
            """)
    boolean existsOverlapExcluding(@Param("mentorId") Long mentorId,
                                   @Param("day") DayOfWeek day,
                                   @Param("start") LocalTime start,
                                   @Param("end") LocalTime end,
                                   @Param("excludeId") Long excludeId);

    // « une plage de ce Mentor couvre-t-elle entièrement ce créneau ? »
    @Query("""
            select count(a) > 0 from Availability a
            where a.mentor.id = :mentorId
              and a.dayOfWeek = :day
              and a.startTime <= :start
              and a.endTime >= :end
            """)
    boolean existsCoveringWindow(@Param("mentorId") Long mentorId,
                                 @Param("day") DayOfWeek day,
                                 @Param("start") LocalTime start,
                                 @Param("end") LocalTime end);
}
