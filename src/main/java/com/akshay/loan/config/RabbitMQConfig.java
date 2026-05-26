package com.akshay.loan.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

/**
 * RabbitMQ topology for the Loan Disbursement pipeline.
 *
 * <pre>
 *  Publisher → loan.exchange (Direct)
 *      ├─ routing key: loan.eligibility  → loan.eligibility.queue
 *      ├─ routing key: loan.approval     → loan.approval.queue
 *      └─ routing key: loan.disbursement → loan.disbursement.queue
 * </pre>
 */
@Configuration
public class RabbitMQConfig {

    @Value("${loan.rabbitmq.queue.eligibility}")
    private String eligibilityQueue;

    @Value("${loan.rabbitmq.queue.approval}")
    private String approvalQueue;

    @Value("${loan.rabbitmq.queue.disbursement}")
    private String disbursementQueue;

    @Value("${loan.rabbitmq.exchange}")
    private String exchange;

    @Value("${loan.rabbitmq.routing.eligibility}")
    private String eligibilityRoutingKey;

    @Value("${loan.rabbitmq.routing.approval}")
    private String approvalRoutingKey;

    @Value("${loan.rabbitmq.routing.disbursement}")
    private String disbursementRoutingKey;

    // ── Queues ──────────────────────────────────────────────────────

    @Bean
    public Queue eligibilityQueue() {
        return QueueBuilder.durable(eligibilityQueue).build();
    }

    @Bean
    public Queue approvalQueue() {
        return QueueBuilder.durable(approvalQueue).build();
    }

    @Bean
    public Queue disbursementQueue() {
        return QueueBuilder.durable(disbursementQueue).build();
    }

    // ── Exchange ─────────────────────────────────────────────────────

    @Bean
    public DirectExchange loanExchange() {
        return new DirectExchange(exchange);
    }

    // ── Bindings ─────────────────────────────────────────────────────

    @Bean
    public Binding eligibilityBinding() {
        return BindingBuilder.bind(eligibilityQueue()).to(loanExchange()).with(eligibilityRoutingKey);
    }

    @Bean
    public Binding approvalBinding() {
        return BindingBuilder.bind(approvalQueue()).to(loanExchange()).with(approvalRoutingKey);
    }

    @Bean
    public Binding disbursementBinding() {
        return BindingBuilder.bind(disbursementQueue()).to(loanExchange()).with(disbursementRoutingKey);
    }

    // ── Serialization ─────────────────────────────────────────────────

	@Bean
	public MessageConverter jsonMessageConverter() {
		ObjectMapper objectMapper = new ObjectMapper();
		objectMapper.registerModule(new JavaTimeModule());
		objectMapper.disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
		return new Jackson2JsonMessageConverter(objectMapper);
	}

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }
}
