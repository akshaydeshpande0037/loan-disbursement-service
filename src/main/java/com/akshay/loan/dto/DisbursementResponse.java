package com.akshay.loan.dto;

import com.akshay.loan.enums.LoanStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DisbursementResponse {
    private String applicationNumber;
    private String transactionId;
    private BigDecimal disbursedAmount;
    private String bankAccount;
    private LoanStatus status;
    private LocalDateTime disbursedAt;
    private String message;
}
