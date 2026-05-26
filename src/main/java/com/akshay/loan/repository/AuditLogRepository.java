package com.akshay.loan.repository;

import com.akshay.loan.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByLoanApplicationIdOrderByTimestampAsc(Long loanApplicationId);
}
