package com.harini.complexity_analyzer;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AnalysisRepository extends JpaRepository<AnalysisRecord, Long> {
    List<AnalysisRecord> findTop20ByOrderByCreatedAtDesc();
}
