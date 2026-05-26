package com.akshay.loan.repository;

import com.akshay.loan.entity.LoanApplication;
import com.akshay.loan.enums.LoanStatus;
import com.akshay.loan.enums.LoanType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LoanApplicationRepository extends JpaRepository<LoanApplication, Long> {

    Optional<LoanApplication> findByApplicationNumber(String applicationNumber);

    Page<LoanApplication> findByApplicantId(Long applicantId, Pageable pageable);

    Page<LoanApplication> findByStatus(LoanStatus status, Pageable pageable);

    List<LoanApplication> findByApplicantIdAndStatus(Long applicantId, LoanStatus status);

    @Query("SELECT la FROM LoanApplication la WHERE la.applicant.id = :applicantId AND la.loanType = :loanType")
    List<LoanApplication> findByApplicantAndLoanType(
            @Param("applicantId") Long applicantId,
            @Param("loanType") LoanType loanType);

    @Query("SELECT COUNT(la) FROM LoanApplication la WHERE la.status = :status")
    long countByStatus(@Param("status") LoanStatus status);

    boolean existsByApplicationNumber(String applicationNumber);
}
