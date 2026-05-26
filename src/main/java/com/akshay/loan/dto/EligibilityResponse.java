package com.akshay.loan.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EligibilityResponse {
    private String applicationNumber;
    private boolean eligible;
    private BigDecimal eligibleAmount;
    private BigDecimal proposedEmi;
    private BigDecimal interestRate;
    private String decision;
    private List<String> reasons;
}
