package com.opd.token_allocation.dto;

import com.opd.token_allocation.enums.TokenSourceType;

public class TokenRequestDto {

    private Long patientId;
    private Long doctorId;
    private Long slotId;
    private TokenSourceType sourceType;

    public Long getPatientId() {
        return patientId;
    }

    public void setPatientId(Long patientId) {
        this.patientId = patientId;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }

    public Long getSlotId() {
        return slotId;
    }

    public void setSlotId(Long slotId) {
        this.slotId = slotId;
    }

    public TokenSourceType getSourceType() {
        return sourceType;
    }

    public void setSourceType(TokenSourceType sourceType) {
        this.sourceType = sourceType;
    }
}