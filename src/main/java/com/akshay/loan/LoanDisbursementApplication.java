package com.akshay.loan;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Loan Disbursement Microservice
 *
 * <p>Automates end-to-end loan lifecycle:
 * <ul>
 *   <li>Applicant registration and KYC verification</li>
 *   <li>Eligibility assessment (CIBIL score, income checks)</li>
 *   <li>Document upload and validation</li>
 *   <li>Loan approval workflow with RabbitMQ event pipeline</li>
 *   <li>Fund disbursement and audit logging</li>
 * </ul>
 *
 * @author Akshay Deshpande
 * @version 1.0.0
 */
@SpringBootApplication
@EnableAsync
public class LoanDisbursementApplication {

    public static void main(String[] args) {
        SpringApplication.run(LoanDisbursementApplication.class, args);
    }
}
