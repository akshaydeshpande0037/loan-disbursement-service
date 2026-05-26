package com.akshay.loan.entity;

import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.enums.LoanType;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Core domain entity representing a complete loan application.
 * Tracks the full lifecycle: application → eligibility → approval → disbursement.
 */
@Entity
@Table(name = "loan_applications", indexes = {
    @Index(name = "idx_applicant_id", columnList = "applicant_id"),
    @Index(name = "idx_status", columnList = "status"),
    @Index(name = "idx_application_number", columnList = "applicationNumber", unique = true)
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoanApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 20)
    private String applicationNumber;  // e.g. LOAN-2025-000001

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "applicant_id", nullable = false)
    private User applicant;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanType loanType;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal requestedAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal approvedAmount;

    @Column(precision = 15, scale = 2)
    private BigDecimal disbursedAmount;

    @Column(nullable = false)
    private Integer tenureMonths;

    @Column(precision = 5, scale = 2)
    private BigDecimal interestRate;

    // Applicant financial details
    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal annualIncome;

    @Column(nullable = false)
    private Integer cibilScore;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal existingEmis;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private LoanStatus status;

    private String rejectionReason;

    private String reviewerNotes;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    private LocalDateTime disbursedAt;

    @OneToMany(mappedBy = "loanApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<LoanDocument> documents = new ArrayList<>();

    @OneToMany(mappedBy = "loanApplication", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AuditLog> auditLogs = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        this.status = LoanStatus.PENDING_ELIGIBILITY;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
