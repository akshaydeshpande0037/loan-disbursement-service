package com.akshay.loan.dto;

import com.akshay.loan.enums.DocumentType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentResponse {
    private Long id;
    private DocumentType documentType;
    private String documentName;
    private Boolean verified;
    private String verificationRemarks;
    private LocalDateTime uploadedAt;
}
