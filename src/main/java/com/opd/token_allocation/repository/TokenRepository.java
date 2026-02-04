package com.opd.token_allocation.repository;

import com.opd.token_allocation.enums.TokenStatus;
import com.opd.token_allocation.model.Token;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.*;

public interface TokenRepository extends JpaRepository<Token, Long> {
    Optional<Token> findFirstByDoctorIdAndStatusOrderByCreatedAtAsc(
            Long doctorId, TokenStatus status
    );
    boolean existsByPatientIdAndDoctorIdAndStatusIn(
            Long patientId,
            Long doctorId,
            List<TokenStatus> statuses
    );

}
