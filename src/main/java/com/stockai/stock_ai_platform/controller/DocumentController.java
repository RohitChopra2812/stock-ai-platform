package com.stockai.stock_ai_platform.controller;

import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.DocumentDto;
import com.stockai.stock_ai_platform.dto.DocumentQueryRequest;
import com.stockai.stock_ai_platform.dto.DocumentQueryResponse;
import com.stockai.stock_ai_platform.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<DocumentDto>> upload(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "symbol", required = false) String symbol) {
        return ResponseEntity.ok(
                documentService.uploadDocument(userDetails.getUsername(), file, symbol));
    }

    @PostMapping("/{documentId}/query")
    public ResponseEntity<ApiResponse<DocumentQueryResponse>> query(
            @AuthenticationPrincipal UserDetails userDetails,
            @PathVariable Long documentId,
            @Valid @RequestBody DocumentQueryRequest request) {
        return ResponseEntity.ok(documentService.queryDocument(documentId, request));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentDto>>> getUserDocuments(
            @AuthenticationPrincipal UserDetails userDetails) {
        return ResponseEntity.ok(documentService.getUserDocuments(userDetails.getUsername()));
    }
}