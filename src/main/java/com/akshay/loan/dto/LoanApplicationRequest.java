package com.akshay.loan.dto;

import com.akshay.loan.enums.LoanType;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApplicationRequest {

    @NotNull(message = "Loan type is required")
    private LoanType loanType;

    @NotNull
    @DecimalMin(value = "10000.00", message = "Minimum loan amount is 10,000")
    @DecimalMax(value = "50000000.00", message = "Maximum loan amount is 5 Crore")
    private BigDecimal requestedAmount;

    @NotNull
    @Min(value = 6, message = "Minimum tenure is 6 months")
    @Max(value = 360, message = "Maximum tenure is 360 months")
    private Integer tenureMonths;

    @NotNull
    @DecimalMin(value = "100000.00")
    private BigDecimal annualIncome;

    @NotNull
    @Min(value = 300) @Max(value = 900)
    private Integer cibilScore;

    @NotNull
    @DecimalMin(value = "0.00")
    private BigDecimal existingEmis;
}
