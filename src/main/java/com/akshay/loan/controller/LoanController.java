package com.akshay.loan.controller;

import com.akshay.loan.dto.*;
import com.akshay.loan.entity.User;
import com.akshay.loan.service.LoanService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@SecurityRequirement(name = "bearerAuth")
@Tag(name = "Loan Applications", description = "Submit, track, approve and disburse loans")
public class LoanController {

    private final LoanService loanService;

    // ── APPLICANT ENDPOINTS ──────────────────────────────────────────

    @PostMapping
    @Operation(summary = "Submit a new loan application")
    public ResponseEntity<LoanApplicationResponse> submitApplication(
            @Valid @RequestBody LoanApplicationRequest request,
            @AuthenticationPrincipal User applicant) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(loanService.submitApplication(request, applicant));
    }

    @GetMapping("/my")
    @Operation(summary = "Get all my loan applications (paginated)")
    public ResponseEntity<Page<LoanApplicationResponse>> getMyApplications(
            @AuthenticationPrincipal User applicant,
            @PageableDefault(size = 10, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(
                loanService.getApplicationsByApplicant(applicant.getId(), pageable));
    }

    @GetMapping("/{applicationNumber}")
    @Operation(summary = "Get a specific loan application by application number")
    public ResponseEntity<LoanApplicationResponse> getApplication(
            @PathVariable String applicationNumber) {
        return ResponseEntity.ok(loanService.getApplicationByNumber(applicationNumber));
    }

    @GetMapping("/{applicationNumber}/eligibility")
    @Operation(summary = "Run or re-check eligibility for an application")
    public ResponseEntity<EligibilityResponse> checkEligibility(
            @PathVariable String applicationNumber) {
        return ResponseEntity.ok(loanService.checkEligibility(applicationNumber));
    }

    @PostMapping("/{applicationNumber}/disburse")
    @Operation(summary = "Request fund disbursement for an approved loan")
    public ResponseEntity<DisbursementResponse> disburseLoan(
            @PathVariable String applicationNumber,
            @Valid @RequestBody DisbursementRequest request,
            @AuthenticationPrincipal User applicant) {
        return ResponseEntity.ok(loanService.disburseLoan(applicationNumber, request, applicant));
    }

    @GetMapping("/{applicationNumber}/audit")
    @Operation(summary = "View complete audit trail for a loan application")
    public ResponseEntity<List<AuditLogResponse>> getAuditTrail(
            @PathVariable String applicationNumber) {
        return ResponseEntity.ok(loanService.getAuditTrail(applicationNumber));
    }

    // ── LOAN OFFICER ENDPOINTS ───────────────────────────────────────

    @GetMapping
    @Operation(summary = "Get all loan applications (Loan Officer / Admin only)")
    public ResponseEntity<Page<LoanApplicationResponse>> getAllApplications(
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        return ResponseEntity.ok(loanService.getAllApplications(pageable));
    }

    @PutMapping("/{applicationNumber}/approve")
    @Operation(summary = "Approve or reject a loan application (Loan Officer only)")
    public ResponseEntity<LoanApplicationResponse> approveLoan(
            @PathVariable String applicationNumber,
            @Valid @RequestBody ApprovalRequest request,
            @AuthenticationPrincipal User loanOfficer) {
        return ResponseEntity.ok(loanService.approveLoan(applicationNumber, request, loanOfficer));
    }
}
