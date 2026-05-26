package com.akshay.loan.messaging;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class LoanEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Value("${loan.rabbitmq.exchange}")
    private String exchange;

    @Value("${loan.rabbitmq.routing.eligibility}")
    private String eligibilityRoutingKey;

    @Value("${loan.rabbitmq.routing.approval}")
    private String approvalRoutingKey;

    @Value("${loan.rabbitmq.routing.disbursement}")
    private String disbursementRoutingKey;

    public void publishEligibilityEvent(LoanEvent event) {
        log.info("Publishing eligibility event for application: {}", event.getApplicationNumber());
        rabbitTemplate.convertAndSend(exchange, eligibilityRoutingKey, event);
    }

    public void publishApprovalEvent(LoanEvent event) {
        log.info("Publishing approval event for application: {}", event.getApplicationNumber());
        rabbitTemplate.convertAndSend(exchange, approvalRoutingKey, event);
    }

    public void publishDisbursementEvent(LoanEvent event) {
        log.info("Publishing disbursement event for application: {}", event.getApplicationNumber());
        rabbitTemplate.convertAndSend(exchange, disbursementRoutingKey, event);
    }
}
