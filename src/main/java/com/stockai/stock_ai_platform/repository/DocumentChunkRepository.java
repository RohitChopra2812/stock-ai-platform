package com.stockai.stock_ai_platform.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.stockai.stock_ai_platform.entity.DocumentChunk;

import jakarta.transaction.Transactional;

@Repository
public interface DocumentChunkRepository extends JpaRepository<DocumentChunk, Long> {

        List<DocumentChunk> findByDocumentId(Long documentId);

        @Query(value = """
            SELECT dc.* FROM document_chunks dc
            JOIN documents d ON dc.document_id = d.id
            WHERE d.stock_id = :stockId
            ORDER BY dc.embedding <=> CAST(:embedding AS vector)
            LIMIT :limit
            """, nativeQuery = true)
        List<DocumentChunk> findSimilarChunksByStockId(
            Long stockId,
            String embedding,
            int limit
        );

        @Query(value = """
                SELECT * FROM document_chunks
                WHERE document_id = :documentId
                ORDER BY embedding <=> CAST(:embedding AS vector)
                LIMIT :limit
                """, nativeQuery = true)
        List<DocumentChunk> findSimilarChunksByDocumentId(
                Long documentId,
                String embedding,
                int limit
        );

        @Modifying
        @Transactional
        @Query(value = "INSERT INTO document_chunks (chunk_index, chunk_text, created_at, document_id, embedding) VALUES (:chunkIndex, :chunkText, NOW(), :documentId, CAST(:embedding AS vector))", nativeQuery = true)
        void insertChunk(
                @Param("chunkIndex") int chunkIndex,
                @Param("chunkText") String chunkText,
                @Param("documentId") Long documentId,
                @Param("embedding") String embedding
        );
}