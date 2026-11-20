package com.stockai.stock_ai_platform.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentDto {
    private Long id;
    private String filename;
    private Long fileSize;
    private String status;
    private String stockSymbol;
    private LocalDateTime createdAt;
}