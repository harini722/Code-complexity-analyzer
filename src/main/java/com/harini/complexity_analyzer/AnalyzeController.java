package com.harini.complexity_analyzer;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
public class AnalyzeController {

    private final AnalyzerService analyzerService;
    private final AnalysisRepository repository;

    public AnalyzeController(AnalyzerService analyzerService, AnalysisRepository repository) {
        this.analyzerService = analyzerService;
        this.repository = repository;
    }

    @PostMapping("/api/analyze")
    public AnalyzeResponse analyze(@RequestBody AnalyzeRequest request) {
        AnalyzeResponse result = analyzerService.analyze(request.code());
        if (!result.time().equals("?")) {
            repository.save(new AnalysisRecord(
                    request.code(), result.time(), result.space(), result.explanation()));
        }
        return result;
    }

    @GetMapping("/api/history")
    public List<AnalysisRecord> history() {
        return repository.findTop20ByOrderByCreatedAtDesc();
    }
}