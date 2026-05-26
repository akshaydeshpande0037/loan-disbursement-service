package com.akshay.loan.messaging;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * Consumes loan pipeline events from RabbitMQ queues.
 * In production this would trigger notifications, credit bureau calls, etc.
 */
@Component
@Slf4j
public class LoanEventConsumer {

    @RabbitListener(queues = "${loan.rabbitmq.queue.eligibility}")
    public void handleEligibilityEvent(LoanEvent event) {
        log.info("[ELIGIBILITY] Application: {} | {} → {}",
                event.getApplicationNumber(),
                event.getPreviousStatus(),
                event.getNewStatus());
        // TODO: Trigger credit bureau check, send applicant email notification
    }

    @RabbitListener(queues = "${loan.rabbitmq.queue.approval}")
    public void handleApprovalEvent(LoanEvent event) {
        log.info("[APPROVAL] Application: {} | {} → {} | Amount: ₹{}",
                event.getApplicationNumber(),
                event.getPreviousStatus(),
                event.getNewStatus(),
                event.getLoanAmount());
        // TODO: Send approval/rejection notification to applicant
    }

    @RabbitListener(queues = "${loan.rabbitmq.queue.disbursement}")
    public void handleDisbursementEvent(LoanEvent event) {
        log.info("[DISBURSEMENT] Application: {} | ₹{} disbursed to {}",
                event.getApplicationNumber(),
                event.getLoanAmount(),
                event.getApplicantEmail());
        // TODO: Trigger bank transfer API, send disbursement confirmation
    }
}
