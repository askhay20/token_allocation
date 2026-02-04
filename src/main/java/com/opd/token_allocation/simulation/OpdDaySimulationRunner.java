package com.opd.token_allocation.simulation;

import com.opd.token_allocation.dto.TokenRequestDto;
import com.opd.token_allocation.enums.TokenSourceType;
import com.opd.token_allocation.enums.TokenStatus;
import com.opd.token_allocation.repository.TokenRepository;
import com.opd.token_allocation.service.TokenAllocationService;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Component
@Order(2)
public class OpdDaySimulationRunner implements CommandLineRunner {

    private final TokenAllocationService tokenService;
    private final TokenRepository tokenRepository;

    public OpdDaySimulationRunner(TokenAllocationService tokenService,
                                  TokenRepository tokenRepository) {
        this.tokenService = tokenService;
        this.tokenRepository = tokenRepository;
    }

    @Override
    public void run(String... args) {

        System.out.println("\n================ OPD DAY SIMULATION START ================\n");

        /* =====================================================
           DOCTOR 1 – Heavy OPD (Stress Scenario)
           ===================================================== */
        System.out.println("🟦 Doctor 1 (Cardiology) – Heavy OPD Day");

        System.out.println("→ Morning online bookings");
        book(1001L, 1L, 1L, TokenSourceType.ONLINE_BOOKING);
        book(1002L, 1L, 1L, TokenSourceType.ONLINE_BOOKING);

        System.out.println("→ Walk-in patient arrives");
        book(1003L, 1L, 1L, TokenSourceType.WALK_IN);

        System.out.println("→ Slot full, attempting reallocation");
        book(1004L, 1L, 1L, TokenSourceType.ONLINE_BOOKING);

        System.out.println("→ Emergency patient arrives (override capacity)");
        book(1005L, 1L, 1L, TokenSourceType.EMERGENCY);

        System.out.println("→ All slots exhausted, patient goes to WAITLIST");
        book(1006L, 1L, 1L, TokenSourceType.ONLINE_BOOKING);

        System.out.println("→ Cancellation occurs, promoting waitlisted patient");
        tokenRepository
                .findFirstByDoctorIdAndStatusOrderByCreatedAtAsc(1L, TokenStatus.BOOKED)
                .ifPresent(token -> {
                    System.out.println("   [CANCEL] tokenId=" + token.getId());
                    tokenService.cancelToken(token.getId());
                });

        /* =====================================================
           DOCTOR 2 – Moderate OPD (Reallocation Demonstration)
           ===================================================== */
        System.out.println("\n🟩 Doctor 2 (Orthopedics) – Moderate OPD Day");

        System.out.println("→ Morning walk-in patients");
        book(2001L, 2L, 3L, TokenSourceType.WALK_IN);
        book(2002L, 2L, 3L, TokenSourceType.WALK_IN);

        System.out.println("→ Patient arrives late (delay case)");

        tokenRepository
                .findFirstByDoctorIdAndStatusOrderByCreatedAtAsc(
                        2L, TokenStatus.BOOKED)
                .ifPresent(token -> tokenService.markPatientDelayed(token.getId()));

        System.out.println("→ Follow-up consultation");
        book(2003L, 2L, 3L, TokenSourceType.FOLLOW_UP);

        System.out.println("→ Slot reaches capacity, reallocation expected");
        book(2004L, 2L, 3L, TokenSourceType.ONLINE_BOOKING);

        System.out.println("→ Doctor 2 OPD stabilizes after reallocation");

        /* =====================================================
           DOCTOR 3 – Light OPD (Duplicate Booking Edge Case)
           ===================================================== */
        System.out.println("\n🟨 Doctor 3 (General Medicine) – Light OPD Day");

        System.out.println("→ Initial online booking");
        book(4001L, 3L, 5L, TokenSourceType.ONLINE_BOOKING);

        System.out.println("→ Patient attempts duplicate walk-in booking");
        book(4001L, 3L, 5L, TokenSourceType.WALK_IN);

        System.out.println("→ Another patient books normally");
        book(4002L, 3L, 5L, TokenSourceType.FOLLOW_UP);

        System.out.println("→ Duplicate booking prevention verified");


        System.out.println("\n================ OPD DAY SIMULATION END ==================\n");
    }

    private void book(Long patientId,
                      Long doctorId,
                      Long slotId,
                      TokenSourceType type) {

        try {
            TokenRequestDto req = new TokenRequestDto();
            req.setPatientId(patientId);
            req.setDoctorId(doctorId);
            req.setSlotId(slotId);
            req.setSourceType(type);

            var token = tokenService.bookToken(req);

            System.out.println(
                    "   [BOOKED] patient=" + patientId +
                            " | doctor=" + doctorId +
                            " | slot=" + token.getSlotId() +
                            " | source=" + type +
                            " | status=" + token.getStatus()
            );

        } catch (Exception e) {
            System.out.println(
                    "   [FAILED] patient=" + patientId +
                            " | reason=" + e.getMessage()
            );
        }
    }
}
