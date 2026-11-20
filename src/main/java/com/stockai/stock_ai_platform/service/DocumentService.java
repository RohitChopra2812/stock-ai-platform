package com.stockai.stock_ai_platform.service;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import com.stockai.stock_ai_platform.client.ClaudeClient;
import com.stockai.stock_ai_platform.common.ApiResponse;
import com.stockai.stock_ai_platform.dto.DocumentDto;
import com.stockai.stock_ai_platform.dto.DocumentQueryRequest;
import com.stockai.stock_ai_platform.dto.DocumentQueryResponse;
import com.stockai.stock_ai_platform.entity.Document;
import com.stockai.stock_ai_platform.entity.DocumentChunk;
import com.stockai.stock_ai_platform.entity.Stock;
import com.stockai.stock_ai_platform.entity.User;
import com.stockai.stock_ai_platform.repository.DocumentChunkRepository;
import com.stockai.stock_ai_platform.repository.DocumentRepository;
import com.stockai.stock_ai_platform.repository.StockRepository;
import com.stockai.stock_ai_platform.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final DocumentChunkRepository documentChunkRepository;
    private final UserRepository userRepository;
    private final StockRepository stockRepository;
    private final EmbeddingService embeddingService;
    private final ClaudeClient claudeClient;

    @Value("${app.upload.dir}")
    private String uploadDir;

    private static final int CHUNK_SIZE = 500;
    private static final int CHUNK_OVERLAP = 50;


    public ApiResponse<DocumentDto> uploadDocument(String email, MultipartFile file, String symbol) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Stock stock = null;
        if (symbol != null && !symbol.isBlank()) {
            stock = stockRepository.findBySymbol(symbol.toUpperCase())
                    .orElseThrow(() -> new RuntimeException("Stock not found: " + symbol));
        }

        try {
            Path uploadPath = Paths.get(uploadDir);
            if (!Files.exists(uploadPath)) {
                Files.createDirectories(uploadPath);
            }

            String filename = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath = uploadPath.resolve(filename);
            file.transferTo(filePath.toFile());

            Document document = Document.builder()
                    .user(user)
                    .stock(stock)
                    .filename(file.getOriginalFilename())
                    .filePath(filePath.toString())
                    .fileSize(file.getSize())
                    .status(Document.Status.PENDING)
                    .build();
            document = documentRepository.save(document);

            processDocument(document);

            return ApiResponse.success("Document uploaded successfully", toDocumentDto(document));

        } catch (IOException e) {
            log.error("Failed to upload document: {}", e.getMessage());
            return ApiResponse.error("Failed to upload document: " + e.getMessage());
        }
    }

    @Transactional
    private void processDocument(Document document) {
        document.setStatus(Document.Status.PROCESSING);
        documentRepository.save(document);

        try {
            String text = extractTextFromPdf(document.getFilePath());
            List<String> chunks = chunkText(text);

            log.info("Processing {} chunks for document {}", chunks.size(), document.getId());

            for (int i = 0; i < chunks.size(); i++) {
                String chunk = chunks.get(i);
                float[] embedding = embeddingService.generateEmbedding(chunk);

            //    DocumentChunk documentChunk = DocumentChunk.builder()
            //         .document(document)
            //         .chunkText(chunk)
            //         .chunkIndex(i)
            //         .embedding(embeddingService.toPostgresVector(embedding))
            //         .build();
                documentChunkRepository.insertChunk(
                    i,
                    chunk,
                    document.getId(),
                    embeddingService.toPostgresVector(embedding)
                );
            }

            document.setStatus(Document.Status.DONE);
            documentRepository.save(document);
            log.info("Document {} processed successfully with {} chunks",
                    document.getId(), chunks.size());

        } catch (Exception e) {
            log.error("Failed to process document {}: {}", document.getId(), e.getMessage());
            document.setStatus(Document.Status.FAILED);
            documentRepository.save(document);
        }
    }

    private String extractTextFromPdf(String filePath) throws IOException {
        try (PDDocument pdDocument = Loader.loadPDF(new File(filePath))) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(pdDocument);
        }
    }

    private List<String> chunkText(String text) {
        List<String> chunks = new ArrayList<>();
        String[] words = text.split("\\s+");

        int i = 0;
        while (i < words.length) {
            int end = Math.min(i + CHUNK_SIZE, words.length);
            String chunk = String.join(" ", java.util.Arrays.copyOfRange(words, i, end));
            if (!chunk.isBlank()) {
                chunks.add(chunk);
            }
            i += CHUNK_SIZE - CHUNK_OVERLAP;
        }
        return chunks;
    }

    public ApiResponse<DocumentQueryResponse> queryDocument(Long documentId,
                                                             DocumentQueryRequest request) {
        documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found"));

        float[] queryEmbedding = embeddingService.generateEmbedding(request.getQuestion());
        String embeddingStr = embeddingService.toPostgresVector(queryEmbedding);

        List<DocumentChunk> similarChunks = documentChunkRepository
                .findSimilarChunksByDocumentId(documentId, embeddingStr, 5);

        if (similarChunks.isEmpty()) {
            return ApiResponse.error("No relevant content found in document");
        }

        String context = similarChunks.stream()
                .map(DocumentChunk::getChunkText)
                .collect(Collectors.joining("\n\n"));

        String answer = claudeClient.queryWithContext(request.getQuestion(), context);

        List<String> sourceChunks = similarChunks.stream()
                .map(c -> c.getChunkText().substring(0, Math.min(100, c.getChunkText().length())) + "...")
                .toList();

        return ApiResponse.success(DocumentQueryResponse.builder()
                .question(request.getQuestion())
                .answer(answer)
                .sourceChunks(sourceChunks)
                .build());
    }

    public ApiResponse<List<DocumentDto>> getUserDocuments(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));
        List<DocumentDto> docs = documentRepository.findByUserId(user.getId())
                .stream().map(this::toDocumentDto).toList();
        return ApiResponse.success(docs);
    }

    private DocumentDto toDocumentDto(Document document) {
        return DocumentDto.builder()
                .id(document.getId())
                .filename(document.getFilename())
                .fileSize(document.getFileSize())
                .status(document.getStatus().name())
                .stockSymbol(document.getStock() != null ?
                        document.getStock().getSymbol() : null)
                .createdAt(document.getCreatedAt())
                .build();
    }
}