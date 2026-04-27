package com.shebaledger.core.repository;

import com.shebaledger.core.entity.ShadowEvaluationResult;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface ShadowEvaluationResultRepository extends JpaRepository<ShadowEvaluationResult, UUID> {

    List<ShadowEvaluationResult> findByTransaction_Id(UUID transactionId);

    List<ShadowEvaluationResult> findByModelVersion(String modelVersion);

    List<ShadowEvaluationResult> findByWouldAlertTrue();

    @Query("SELECT s FROM ShadowEvaluationResult s WHERE s.evaluatedAt > :since ORDER BY s.evaluatedAt DESC")
    List<ShadowEvaluationResult> findRecentEvaluations(@Param("since") Instant since);

    @Query("SELECT COUNT(s) FROM ShadowEvaluationResult s WHERE s.modelVersion = :modelVersion AND s.wouldAlert = true")
    long countAlertsByModelVersion(@Param("modelVersion") String modelVersion);

    @Query("SELECT AVG(s.processingTimeMs) FROM ShadowEvaluationResult s WHERE s.modelVersion = :modelVersion")
    Double getAverageProcessingTime(@Param("modelVersion") String modelVersion);

    @Query("SELECT s FROM ShadowEvaluationResult s WHERE s.group.id = :groupId ORDER BY s.evaluatedAt DESC")
    Page<ShadowEvaluationResult> findByGroupId(@Param("groupId") UUID groupId, Pageable pageable);

}