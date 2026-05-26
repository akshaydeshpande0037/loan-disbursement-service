package com.akshay.loan.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Contact;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.annotations.servers.Server;
import org.springframework.context.annotation.Configuration;

@Configuration
@OpenAPIDefinition(
    info = @Info(
        title       = "Loan Disbursement Service API",
        version     = "1.0.0",
        description = "Banking domain microservice for automated loan lifecycle management — " +
                      "eligibility checks, document verification, approval workflow, " +
                      "and fund disbursement with RabbitMQ event pipeline.",
        contact     = @Contact(
            name  = "Akshay Deshpande",
            email = "akshaydeshpande0037@gmail.com",
            url   = "https://github.com/akshay-deshpande8888"
        )
    ),
    servers = @Server(url = "http://localhost:8080", description = "Local dev")
)
@SecurityScheme(
    name   = "bearerAuth",
    type   = SecuritySchemeType.HTTP,
    scheme = "bearer",
    bearerFormat = "JWT"
)
public class OpenApiConfig {
    // All config via annotations above
}
