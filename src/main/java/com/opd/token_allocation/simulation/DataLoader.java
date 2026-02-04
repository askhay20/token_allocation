package com.opd.token_allocation.simulation;

import com.opd.token_allocation.enums.SlotStatus;
import com.opd.token_allocation.model.Doctor;
import com.opd.token_allocation.model.TimeSlot;
import com.opd.token_allocation.repository.DoctorRepository;
import com.opd.token_allocation.repository.TimeSlotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.time.LocalTime;

@Component
@Order(1)
public class DataLoader implements CommandLineRunner {

    private final DoctorRepository doctorRepository;
    private final TimeSlotRepository timeSlotRepository;

    public DataLoader(DoctorRepository doctorRepository,
                      TimeSlotRepository timeSlotRepository) {
        this.doctorRepository = doctorRepository;
        this.timeSlotRepository = timeSlotRepository;
    }

    @Override
    public void run(String... args) {

        // Doctor 1
        Doctor d1 = new Doctor();
        d1.setName("Dr. A");
        d1.setSpeciality("Cardiology");
        doctorRepository.save(d1);

        // Doctor 2
        Doctor d2 = new Doctor();
        d2.setName("Dr. B");
        d2.setSpeciality("Orthopedics");
        doctorRepository.save(d2);

        // Doctor 3
        Doctor d3 = new Doctor();
        d3.setName("Dr. C");
        d3.setSpeciality("General Medicine");
        doctorRepository.save(d3);

        // Slots for Doctor 1
        createSlot(d1.getId(), LocalTime.of(9, 0), LocalTime.of(10, 0), 3);
        createSlot(d1.getId(), LocalTime.of(10, 0), LocalTime.of(11, 0), 3);

        // Slots for Doctor 2
        createSlot(d2.getId(), LocalTime.of(9, 0), LocalTime.of(10, 0), 2);
        createSlot(d2.getId(), LocalTime.of(10, 0), LocalTime.of(11, 0), 2);

        // Slots for Doctor 3
        createSlot(d3.getId(), LocalTime.of(9, 0), LocalTime.of(10, 0), 4);
    }

    private void createSlot(Long doctorId,
                            LocalTime start,
                            LocalTime end,
                            int capacity) {

        TimeSlot slot = new TimeSlot();
        slot.setDoctorId(doctorId);
        slot.setStartTime(start);
        slot.setEndTime(end);
        slot.setMaxCapacity(capacity);
        slot.setCurrentCount(0);
        slot.setStatus(SlotStatus.OPEN);

        timeSlotRepository.save(slot);
    }
}
