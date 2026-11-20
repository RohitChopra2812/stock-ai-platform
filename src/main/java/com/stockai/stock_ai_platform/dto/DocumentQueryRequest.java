package com.stockai.stock_ai_platform.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class DocumentQueryRequest {

    @NotBlank(message = "Question is required")
    private String question;
}
