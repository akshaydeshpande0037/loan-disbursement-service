package com.akshay.loan.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ApprovalRequest {
    @NotNull
    private Boolean approved;
    private BigDecimal approvedAmount;
    private BigDecimal interestRate;
    private String reviewerNotes;
    private String rejectionReason;
}
