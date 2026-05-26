package com.akshay.loan.service;

import com.akshay.loan.dto.LoanApplicationRequest;
import com.akshay.loan.dto.LoanApplicationResponse;
import com.akshay.loan.entity.LoanApplication;
import com.akshay.loan.entity.User;
import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.enums.LoanType;
import com.akshay.loan.enums.Role;
import com.akshay.loan.exception.LoanException;
import com.akshay.loan.messaging.LoanEventPublisher;
import com.akshay.loan.repository.AuditLogRepository;
import com.akshay.loan.repository.LoanApplicationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
@DisplayName("LoanService Unit Tests")
class LoanServiceTest {

    @Mock private LoanApplicationRepository loanRepo;
    @Mock private AuditLogRepository auditLogRepo;
    @Mock private LoanEventPublisher eventPublisher;

    @InjectMocks private LoanService loanService;

    private User applicant;
    private LoanApplicationRequest validRequest;

    @BeforeEach
    void setUp() {
        applicant = User.builder()
                .id(1L)
                .email("akshay@example.com")
                .fullName("Akshay Deshpande")
                .role(Role.ROLE_APPLICANT)
                .build();

        validRequest = LoanApplicationRequest.builder()
                .loanType(LoanType.HOME_LOAN)
                .requestedAmount(new BigDecimal("2000000"))
                .tenureMonths(240)
                .annualIncome(new BigDecimal("1200000"))
                .cibilScore(760)
                .existingEmis(new BigDecimal("5000"))
                .build();
    }

    @Nested
    @DisplayName("Loan Application Submission")
    class SubmitApplicationTests {

        @Test
        @DisplayName("Should submit application and return PENDING_ELIGIBILITY status")
        void shouldSubmitApplicationSuccessfully() {
            LoanApplication savedApp = LoanApplication.builder()
                    .id(1L)
                    .applicationNumber("LOAN-2025-ABC12345")
                    .applicant(applicant)
                    .loanType(LoanType.HOME_LOAN)
                    .requestedAmount(new BigDecimal("2000000"))
                    .tenureMonths(240)
                    .annualIncome(new BigDecimal("1200000"))
                    .cibilScore(760)
                    .existingEmis(new BigDecimal("5000"))
                    .status(LoanStatus.PENDING_ELIGIBILITY)
                    .build();

            // Mock save() — returns the saved application
            when(loanRepo.save(any(LoanApplication.class))).thenReturn(savedApp);

            // Mock findByApplicationNumber() — needed because submitApplication()
            // triggers publishAndCheckEligibility() which calls findByApplicationNumber()
            when(loanRepo.findByApplicationNumber(anyString())).thenReturn(Optional.of(savedApp));

            LoanApplicationResponse response = loanService.submitApplication(validRequest, applicant);

            assertThat(response).isNotNull();
            assertThat(response.getApplicationNumber()).isEqualTo("LOAN-2025-ABC12345");
            assertThat(response.getApplicantEmail()).isEqualTo("akshay@example.com");
            verify(loanRepo, times(1)).save(any(LoanApplication.class));
        }
    }

    @Nested
    @DisplayName("Eligibility Check")
    class EligibilityTests {

        @Test
        @DisplayName("Should mark ELIGIBLE when CIBIL >= 750 and FOIR <= 50%")
        void shouldBeEligibleWithHighCibilAndLowFoir() {
            LoanApplication app = buildApplication(760, new BigDecimal("2000000"),
                    new BigDecimal("1200000"), new BigDecimal("5000"), 240);
            when(loanRepo.findByApplicationNumber("LOAN-TEST-001")).thenReturn(Optional.of(app));

            var result = loanService.checkEligibility("LOAN-TEST-001");

            assertThat(result.isEligible()).isTrue();
            assertThat(result.getInterestRate()).isEqualByComparingTo("9.50");
        }

        @Test
        @DisplayName("Should be INELIGIBLE when CIBIL score < 650")
        void shouldBeIneligibleWithLowCibil() {
            LoanApplication app = buildApplication(600, new BigDecimal("500000"),
                    new BigDecimal("800000"), BigDecimal.ZERO, 60);
            when(loanRepo.findByApplicationNumber("LOAN-TEST-002")).thenReturn(Optional.of(app));

            var result = loanService.checkEligibility("LOAN-TEST-002");

            assertThat(result.isEligible()).isFalse();
            assertThat(result.getReasons()).anyMatch(r -> r.contains("CIBIL score"));
        }

        @Test
        @DisplayName("Should be INELIGIBLE when FOIR exceeds 50%")
        void shouldBeIneligibleWhenFoirTooHigh() {
            LoanApplication app = buildApplication(720, new BigDecimal("3000000"),
                    new BigDecimal("500000"), new BigDecimal("25000"), 120);
            when(loanRepo.findByApplicationNumber("LOAN-TEST-003")).thenReturn(Optional.of(app));

            var result = loanService.checkEligibility("LOAN-TEST-003");

            assertThat(result.isEligible()).isFalse();
            assertThat(result.getReasons()).anyMatch(r -> r.contains("FOIR"));
        }

        @Test
        @DisplayName("Should throw LoanException for unknown application number")
        void shouldThrowForUnknownApplication() {
            when(loanRepo.findByApplicationNumber("LOAN-UNKNOWN")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> loanService.checkEligibility("LOAN-UNKNOWN"))
                    .isInstanceOf(LoanException.class)
                    .hasMessageContaining("Application not found");
        }
    }

    // ── Helper ──────────────────────────────────────────────────────

    private LoanApplication buildApplication(int cibil, BigDecimal amount,
                                              BigDecimal income, BigDecimal existingEmis,
                                              int tenure) {
        return LoanApplication.builder()
                .applicant(applicant)
                .loanType(LoanType.HOME_LOAN)
                .requestedAmount(amount)
                .annualIncome(income)
                .cibilScore(cibil)
                .existingEmis(existingEmis)
                .tenureMonths(tenure)
                .status(LoanStatus.PENDING_ELIGIBILITY)
                .build();
    }
}