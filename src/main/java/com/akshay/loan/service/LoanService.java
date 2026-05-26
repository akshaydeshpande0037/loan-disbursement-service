package com.akshay.loan.service;

import com.akshay.loan.dto.*;
import com.akshay.loan.entity.AuditLog;
import com.akshay.loan.entity.LoanApplication;
import com.akshay.loan.entity.User;
import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.exception.LoanException;
import com.akshay.loan.messaging.LoanEvent;
import com.akshay.loan.messaging.LoanEventPublisher;
import com.akshay.loan.repository.AuditLogRepository;
import com.akshay.loan.repository.LoanApplicationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanService {

    private final LoanApplicationRepository loanRepo;
    private final AuditLogRepository auditLogRepo;
    private final LoanEventPublisher eventPublisher;

    // ── Eligibility constants ────────────────────────────────────────
    private static final int    MIN_CIBIL_SCORE         = 650;
    private static final double MAX_FOIR                = 0.50;  // Fixed Obligation to Income Ratio
    private static final double MAX_LOAN_TO_INCOME_RATIO = 20.0; // 20x annual income

    // ─────────────────────────────────────────────────────────────────
    //  SUBMIT APPLICATION
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public LoanApplicationResponse submitApplication(LoanApplicationRequest request, User applicant) {
        log.info("Submitting loan application for: {}", applicant.getEmail());

        LoanApplication application = LoanApplication.builder()
                .applicationNumber(generateApplicationNumber())
                .applicant(applicant)
                .loanType(request.getLoanType())
                .requestedAmount(request.getRequestedAmount())
                .tenureMonths(request.getTenureMonths())
                .annualIncome(request.getAnnualIncome())
                .cibilScore(request.getCibilScore())
                .existingEmis(request.getExistingEmis())
                .status(LoanStatus.PENDING_ELIGIBILITY)
                .build();

        application = loanRepo.save(application);
        addAuditLog(application, "APPLICATION_SUBMITTED", "NONE", LoanStatus.PENDING_ELIGIBILITY.name(),
                applicant.getEmail(), "Loan application submitted by applicant");

        // Trigger async eligibility check via RabbitMQ
        publishAndCheckEligibility(application);

        return mapToResponse(application);
    }

    // ─────────────────────────────────────────────────────────────────
    //  ELIGIBILITY CHECK
    // ─────────────────────────────────────────────────────────────────

    @Async
    @Transactional
    public void publishAndCheckEligibility(LoanApplication application) {
        EligibilityResponse eligibility = checkEligibility(application.getApplicationNumber());
        LoanStatus newStatus = eligibility.isEligible() ? LoanStatus.ELIGIBLE : LoanStatus.INELIGIBLE;

        application.setStatus(newStatus);
        if (eligibility.isEligible()) {
            application.setInterestRate(eligibility.getInterestRate());
        }
        loanRepo.save(application);

        addAuditLog(application, "ELIGIBILITY_CHECKED",
                LoanStatus.PENDING_ELIGIBILITY.name(), newStatus.name(),
                "SYSTEM", eligibility.getDecision());

        eventPublisher.publishEligibilityEvent(
                LoanEvent.of(application.getApplicationNumber(), application.getLoanType(),
                        LoanStatus.PENDING_ELIGIBILITY, newStatus,
                        application.getRequestedAmount(),
                        application.getApplicant().getEmail(),
                        "SYSTEM", eligibility.getDecision()));
    }

    public EligibilityResponse checkEligibility(String applicationNumber) {
        LoanApplication app = findByApplicationNumber(applicationNumber);
        List<String> reasons = new ArrayList<>();
        boolean eligible = true;

        // 1. CIBIL Score check
        if (app.getCibilScore() < MIN_CIBIL_SCORE) {
            eligible = false;
            reasons.add(String.format("CIBIL score %d is below minimum required %d",
                    app.getCibilScore(), MIN_CIBIL_SCORE));
        }

        // 2. FOIR check: (existingEMIs + proposedEMI) / monthlyIncome <= 50%
        BigDecimal monthlyIncome  = app.getAnnualIncome().divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);
        BigDecimal interestRate   = calculateInterestRate(app.getCibilScore());
        BigDecimal proposedEmi    = calculateEmi(app.getRequestedAmount(), interestRate, app.getTenureMonths());
        BigDecimal totalObligations = app.getExistingEmis().add(proposedEmi);
        double foir = totalObligations.divide(monthlyIncome, 4, RoundingMode.HALF_UP).doubleValue();

        if (foir > MAX_FOIR) {
            eligible = false;
            reasons.add(String.format("FOIR %.1f%% exceeds maximum allowed 50%%", foir * 100));
        }

        // 3. Loan-to-income check
        double loanToIncome = app.getRequestedAmount()
                .divide(app.getAnnualIncome(), 4, RoundingMode.HALF_UP).doubleValue();
        if (loanToIncome > MAX_LOAN_TO_INCOME_RATIO) {
            eligible = false;
            reasons.add(String.format("Requested amount exceeds %dx annual income", (int) MAX_LOAN_TO_INCOME_RATIO));
        }

        if (eligible) {
            reasons.add("All eligibility criteria passed");
        }

        return EligibilityResponse.builder()
                .applicationNumber(applicationNumber)
                .eligible(eligible)
                .eligibleAmount(eligible ? app.getRequestedAmount() : BigDecimal.ZERO)
                .proposedEmi(eligible ? proposedEmi : null)
                .interestRate(eligible ? interestRate : null)
                .decision(eligible ? "ELIGIBLE — documents required" : "INELIGIBLE — criteria not met")
                .reasons(reasons)
                .build();
    }

    // ─────────────────────────────────────────────────────────────────
    //  APPROVAL (Loan Officer)
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public LoanApplicationResponse approveLoan(String applicationNumber, ApprovalRequest request,
                                               User loanOfficer) {
        LoanApplication app = findByApplicationNumber(applicationNumber);

        if (app.getStatus() != LoanStatus.DOCUMENT_VERIFIED) {
            throw new LoanException(
                    "Loan can only be approved when documents are verified. Current status: " + app.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }

        LoanStatus prevStatus = app.getStatus();
        LoanStatus newStatus;

        if (Boolean.TRUE.equals(request.getApproved())) {
            app.setStatus(LoanStatus.APPROVED);
            app.setApprovedAmount(request.getApprovedAmount() != null
                    ? request.getApprovedAmount() : app.getRequestedAmount());
            app.setInterestRate(request.getInterestRate());
            app.setReviewerNotes(request.getReviewerNotes());
            newStatus = LoanStatus.APPROVED;
            log.info("Loan {} APPROVED by {}", applicationNumber, loanOfficer.getEmail());
        } else {
            app.setStatus(LoanStatus.REJECTED);
            app.setRejectionReason(request.getRejectionReason());
            newStatus = LoanStatus.REJECTED;
            log.info("Loan {} REJECTED by {}", applicationNumber, loanOfficer.getEmail());
        }

        loanRepo.save(app);
        addAuditLog(app, "LOAN_DECISION", prevStatus.name(), newStatus.name(),
                loanOfficer.getEmail(), request.getReviewerNotes());

        eventPublisher.publishApprovalEvent(
                LoanEvent.of(applicationNumber, app.getLoanType(), prevStatus, newStatus,
                        app.getApprovedAmount(), app.getApplicant().getEmail(),
                        loanOfficer.getEmail(), request.getReviewerNotes()));

        return mapToResponse(app);
    }

    // ─────────────────────────────────────────────────────────────────
    //  DISBURSEMENT
    // ─────────────────────────────────────────────────────────────────

    @Transactional
    public DisbursementResponse disburseLoan(String applicationNumber,
                                              DisbursementRequest request,
                                              User applicant) {
        LoanApplication app = findByApplicationNumber(applicationNumber);

        if (!app.getApplicant().getId().equals(applicant.getId())) {
            throw new LoanException("Unauthorized: application does not belong to this user",
                    HttpStatus.FORBIDDEN);
        }
        if (app.getStatus() != LoanStatus.APPROVED) {
            throw new LoanException(
                    "Disbursement requires APPROVED status. Current: " + app.getStatus(),
                    HttpStatus.BAD_REQUEST);
        }

        String transactionId = "TXN-" + UUID.randomUUID().toString().substring(0, 12).toUpperCase();

        app.setStatus(LoanStatus.DISBURSED);
        app.setDisbursedAmount(app.getApprovedAmount());
        app.setDisbursedAt(LocalDateTime.now());
        loanRepo.save(app);

        addAuditLog(app, "LOAN_DISBURSED", LoanStatus.APPROVED.name(), LoanStatus.DISBURSED.name(),
                applicant.getEmail(), "Disbursed to account " + request.getBankAccountNumber());

        eventPublisher.publishDisbursementEvent(
                LoanEvent.of(applicationNumber, app.getLoanType(),
                        LoanStatus.APPROVED, LoanStatus.DISBURSED,
                        app.getDisbursedAmount(), applicant.getEmail(),
                        applicant.getEmail(), transactionId));

        return DisbursementResponse.builder()
                .applicationNumber(applicationNumber)
                .transactionId(transactionId)
                .disbursedAmount(app.getDisbursedAmount())
                .bankAccount(maskAccountNumber(request.getBankAccountNumber()))
                .status(LoanStatus.DISBURSED)
                .disbursedAt(app.getDisbursedAt())
                .message("Loan of ₹" + app.getDisbursedAmount() + " disbursed successfully")
                .build();
    }

    // ─────────────────────────────────────────────────────────────────
    //  QUERIES
    // ─────────────────────────────────────────────────────────────────

    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> getApplicationsByApplicant(Long applicantId, Pageable pageable) {
        return loanRepo.findByApplicantId(applicantId, pageable).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public Page<LoanApplicationResponse> getAllApplications(Pageable pageable) {
        return loanRepo.findAll(pageable).map(this::mapToResponse);
    }

    @Transactional(readOnly = true)
    public LoanApplicationResponse getApplicationByNumber(String applicationNumber) {
        return mapToResponse(findByApplicationNumber(applicationNumber));
    }

    @Transactional(readOnly = true)
    public List<AuditLogResponse> getAuditTrail(String applicationNumber) {
        LoanApplication app = findByApplicationNumber(applicationNumber);
        return auditLogRepo.findByLoanApplicationIdOrderByTimestampAsc(app.getId())
                .stream().map(this::mapAuditLog).toList();
    }

    // ─────────────────────────────────────────────────────────────────
    //  PRIVATE HELPERS
    // ─────────────────────────────────────────────────────────────────

    private LoanApplication findByApplicationNumber(String number) {
        return loanRepo.findByApplicationNumber(number)
                .orElseThrow(() -> new LoanException(
                        "Application not found: " + number, HttpStatus.NOT_FOUND));
    }

    /**
     * EMI = P * r * (1+r)^n / ((1+r)^n - 1)
     * where r = monthly interest rate, n = tenure in months
     */
    private BigDecimal calculateEmi(BigDecimal principal, BigDecimal annualRate, int months) {
        double r = annualRate.doubleValue() / 12 / 100;
        double emi = principal.doubleValue() * r * Math.pow(1 + r, months)
                / (Math.pow(1 + r, months) - 1);
        return BigDecimal.valueOf(emi).setScale(2, RoundingMode.HALF_UP);
    }

    /**
     * Risk-based pricing: higher CIBIL → lower interest rate.
     */
    private BigDecimal calculateInterestRate(int cibilScore) {
        if (cibilScore >= 800) return new BigDecimal("8.50");
        if (cibilScore >= 750) return new BigDecimal("9.50");
        if (cibilScore >= 700) return new BigDecimal("10.50");
        if (cibilScore >= 650) return new BigDecimal("11.50");
        return new BigDecimal("12.50");
    }

    private String generateApplicationNumber() {
        String uuid = UUID.randomUUID().toString().replace("-", "").substring(0, 8).toUpperCase();
        return "LOAN-2025-" + uuid;
    }

    private String maskAccountNumber(String account) {
        if (account.length() <= 4) return account;
        return "XXXX-XXXX-" + account.substring(account.length() - 4);
    }

    private void addAuditLog(LoanApplication app, String action,
                              String prevStatus, String newStatus,
                              String performedBy, String remarks) {
        AuditLog log = AuditLog.builder()
                .loanApplication(app)
                .action(action)
                .previousStatus(prevStatus)
                .newStatus(newStatus)
                .performedBy(performedBy)
                .remarks(remarks)
                .build();
        auditLogRepo.save(log);
    }

    private LoanApplicationResponse mapToResponse(LoanApplication app) {
        BigDecimal emi = null;
        if (app.getApprovedAmount() != null && app.getInterestRate() != null) {
            emi = calculateEmi(app.getApprovedAmount(), app.getInterestRate(), app.getTenureMonths());
        }

        List<DocumentResponse> docs = app.getDocuments().stream()
                .map(d -> DocumentResponse.builder()
                        .id(d.getId())
                        .documentType(d.getDocumentType())
                        .documentName(d.getDocumentName())
                        .verified(d.getVerified())
                        .verificationRemarks(d.getVerificationRemarks())
                        .uploadedAt(d.getUploadedAt())
                        .build())
                .toList();

        return LoanApplicationResponse.builder()
                .id(app.getId())
                .applicationNumber(app.getApplicationNumber())
                .loanType(app.getLoanType())
                .requestedAmount(app.getRequestedAmount())
                .approvedAmount(app.getApprovedAmount())
                .disbursedAmount(app.getDisbursedAmount())
                .tenureMonths(app.getTenureMonths())
                .interestRate(app.getInterestRate())
                .status(app.getStatus())
                .applicantName(app.getApplicant().getFullName())
                .applicantEmail(app.getApplicant().getEmail())
                .rejectionReason(app.getRejectionReason())
                .reviewerNotes(app.getReviewerNotes())
                .createdAt(app.getCreatedAt())
                .updatedAt(app.getUpdatedAt())
                .disbursedAt(app.getDisbursedAt())
                .documents(docs)
                .emi(emi)
                .build();
    }

    private AuditLogResponse mapAuditLog(AuditLog log) {
        return AuditLogResponse.builder()
                .id(log.getId())
                .action(log.getAction())
                .previousStatus(log.getPreviousStatus())
                .newStatus(log.getNewStatus())
                .performedBy(log.getPerformedBy())
                .remarks(log.getRemarks())
                .timestamp(log.getTimestamp())
                .build();
    }
}
