package com.opd.token_allocation.repository;

import com.opd.token_allocation.model.TimeSlot;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalTime;
import java.util.*;

public interface TimeSlotRepository extends JpaRepository<TimeSlot, Long> {
    List<TimeSlot> findByDoctorIdAndStartTimeAfterOrderByStartTimeAsc(
            Long doctorId, LocalTime startTime
    );
}
