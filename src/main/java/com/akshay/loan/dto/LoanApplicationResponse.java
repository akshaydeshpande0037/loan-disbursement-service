package com.akshay.loan.dto;

import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.enums.LoanType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationResponse {
    private Long id;
    private String applicationNumber;
    private LoanType loanType;
    private BigDecimal requestedAmount;
    private BigDecimal approvedAmount;
    private BigDecimal disbursedAmount;
    private Integer tenureMonths;
    private BigDecimal interestRate;
    private LoanStatus status;
    private String applicantName;
    private String applicantEmail;
    private String rejectionReason;
    private String reviewerNotes;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private LocalDateTime disbursedAt;
    private List<DocumentResponse> documents;
    private BigDecimal emi;
}
