package com.opd.token_allocation.service;

import com.opd.token_allocation.enums.TokenSourceType;
import com.opd.token_allocation.repository.DoctorRepository;
import com.opd.token_allocation.repository.TimeSlotRepository;
import com.opd.token_allocation.repository.TokenRepository;

import com.opd.token_allocation.dto.TokenRequestDto;
import com.opd.token_allocation.enums.SlotStatus;
import com.opd.token_allocation.enums.TokenStatus;
import com.opd.token_allocation.model.TimeSlot;
import com.opd.token_allocation.model.Token;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenAllocationService {

    private final DoctorRepository doctorRepository;
    private final TimeSlotRepository timeSlotRepository;
    private final TokenRepository tokenRepository;

    public TokenAllocationService(DoctorRepository doctorRepository,
                                  TimeSlotRepository timeSlotRepository,
                                  TokenRepository tokenRepository) {
        this.doctorRepository = doctorRepository;
        this.timeSlotRepository = timeSlotRepository;
        this.tokenRepository = tokenRepository;
    }

    public Token bookToken(TokenRequestDto request) {

        // EDGE CASE: Prevent duplicate active booking
        boolean alreadyBooked = tokenRepository
                .existsByPatientIdAndDoctorIdAndStatusIn(
                        request.getPatientId(),
                        request.getDoctorId(),
                        List.of(TokenStatus.BOOKED, TokenStatus.CREATED)
                );

        if (alreadyBooked) {
            throw new RuntimeException(
                    "Patient already has an active token for this doctor"
            );
        }

        TimeSlot slot = timeSlotRepository.findById(request.getSlotId())
                .orElseThrow(() -> new RuntimeException("Slot not found"));

        // CASE 1: Slot has capacity → normal booking
        if (slot.getCurrentCount() < slot.getMaxCapacity()) {
            return bookInSlot(request, slot);
        }

        // CASE 2: Slot FULL + EMERGENCY → override capacity
        if (request.getSourceType() == TokenSourceType.EMERGENCY) {
            return bookInSlot(request, slot);
        }

        // CASE 3: Slot FULL + NON-emergency → reallocate
        TimeSlot nextSlot =
                findNextAvailableSlot(slot.getDoctorId(), slot.getStartTime());

        if (nextSlot != null) {
            return bookInSlot(request, nextSlot);
        }

        // CASE 4: No slot available -> add to waitlist
        return addToWaitlist(request);
    }

    private Token addToWaitlist(TokenRequestDto request) {

        Token token = new Token();
        token.setPatientId(request.getPatientId());
        token.setDoctorId(request.getDoctorId());
        token.setSlotId(null); // not assigned yet
        token.setSourceType(request.getSourceType());
        token.setPriority(request.getSourceType().getPriority());
        token.setStatus(TokenStatus.CREATED); // WAITLIST
        token.setCreatedAt(LocalDateTime.now());

        return tokenRepository.save(token);
    }

    private TimeSlot findNextAvailableSlot(Long doctorId, LocalTime currentStartTime) {

        List<TimeSlot> futureSlots =
                timeSlotRepository.findByDoctorIdAndStartTimeAfterOrderByStartTimeAsc(
                        doctorId, currentStartTime
                );

        for (TimeSlot slot : futureSlots) {
            if (slot.getCurrentCount() < slot.getMaxCapacity()) {
                return slot;
            }
        }
        return null;
    }

    @Transactional
    public void markPatientDelayed(Long tokenId) {

        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new RuntimeException("Token not found"));

        if (token.getStatus() != TokenStatus.BOOKED) {
            throw new RuntimeException("Only BOOKED tokens can be delayed");
        }

        token.setStatus(TokenStatus.DELAYED);
        tokenRepository.save(token);

        System.out.println(
                "[PATIENT DELAY] tokenId=" + tokenId +
                        " marked as DELAYED"
        );
    }

    private Token bookInSlot(TokenRequestDto request, TimeSlot slot) {

        Token token = new Token();
        token.setPatientId(request.getPatientId());
        token.setDoctorId(slot.getDoctorId());
        token.setSlotId(slot.getId());
        token.setSourceType(request.getSourceType());
        token.setPriority(request.getSourceType().getPriority());
        token.setStatus(TokenStatus.BOOKED);
        token.setCreatedAt(LocalDateTime.now());

        slot.setCurrentCount(slot.getCurrentCount() + 1);
        if (slot.getCurrentCount() >= slot.getMaxCapacity()) {
            slot.setStatus(SlotStatus.FULL);
        }

        timeSlotRepository.save(slot);
        return tokenRepository.save(token);
    }

    @Transactional
    public void cancelToken(Long tokenId) {

        Token token = tokenRepository.findById(tokenId)
                .orElseThrow(() -> new RuntimeException("Token not found"));

        if (token.getStatus() != TokenStatus.BOOKED) {
            throw new RuntimeException("Only BOOKED tokens can be cancelled");
        }

        TimeSlot slot = timeSlotRepository.findById(token.getSlotId())
                .orElseThrow(() -> new RuntimeException("Slot not found"));

        // Cancel token
        token.setStatus(TokenStatus.CANCELLED);
        tokenRepository.save(token);

        // Free slot
        slot.setCurrentCount(slot.getCurrentCount() - 1);
        slot.setStatus(SlotStatus.OPEN);
        timeSlotRepository.save(slot);

        // Promote from waitlist (FIFO)
        tokenRepository
                .findFirstByDoctorIdAndStatusOrderByCreatedAtAsc(
                        slot.getDoctorId(), TokenStatus.CREATED)
                .ifPresent(waitlisted -> {
                    waitlisted.setSlotId(slot.getId());
                    waitlisted.setStatus(TokenStatus.BOOKED);
                    waitlisted.setCreatedAt(LocalDateTime.now());
                    tokenRepository.save(waitlisted);

                    slot.setCurrentCount(slot.getCurrentCount() + 1);
                    if (slot.getCurrentCount() >= slot.getMaxCapacity()) {
                        slot.setStatus(SlotStatus.FULL);
                    }
                    timeSlotRepository.save(slot);
                });
    }
    // allocation logic will come here later
}
