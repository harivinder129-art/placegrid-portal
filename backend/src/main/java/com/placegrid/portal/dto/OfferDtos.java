package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.OfferStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

public final class OfferDtos {
    private OfferDtos() {}

    public record ExtendOfferRequest(
            @NotNull Long applicationId,
            @NotNull @DecimalMin("0.1") BigDecimal offeredCtcLpa,
            @NotBlank String roleTitle,
            LocalDate joiningDate,
            Instant offerExpiresAt,
            String notes
    ) {}

    public record RespondOfferRequest(
            @NotNull OfferDecision decision,
            String notes
    ) {}

    public enum OfferDecision {
        ACCEPT,
        DECLINE
    }

    public record OfferResponse(
            Long id,
            Long applicationId,
            Long jobId,
            String companyName,
            Long candidateId,
            String candidateName,
            String candidateEmail,
            BigDecimal offeredCtcLpa,
            String roleTitle,
            LocalDate joiningDate,
            Instant offerExpiresAt,
            OfferStatus status,
            String notes,
            Instant extendedAt,
            Instant respondedAt
    ) {}
}
