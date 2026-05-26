package com.akshay.loan.messaging;

import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.enums.LoanType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Immutable event payload published to RabbitMQ queues at each stage
 * of the loan processing pipeline.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanEvent implements Serializable {

    private String applicationNumber;
    private LoanType loanType;
    private LoanStatus previousStatus;
    private LoanStatus newStatus;
    private BigDecimal loanAmount;
    private String applicantEmail;
    private String triggeredBy;
    private String remarks;
    private LocalDateTime eventTimestamp;

    public static LoanEvent of(String appNumber, LoanType type,
                               LoanStatus from, LoanStatus to,
                               BigDecimal amount, String email,
                               String triggeredBy, String remarks) {
        return LoanEvent.builder()
                .applicationNumber(appNumber)
                .loanType(type)
                .previousStatus(from)
                .newStatus(to)
                .loanAmount(amount)
                .applicantEmail(email)
                .triggeredBy(triggeredBy)
                .remarks(remarks)
                .eventTimestamp(LocalDateTime.now())
                .build();
    }
}
