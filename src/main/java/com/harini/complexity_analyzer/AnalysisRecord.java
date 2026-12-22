package com.harini.complexity_analyzer;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
public class AnalysisRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(columnDefinition = "TEXT")
    private String code;

    private String time;
    private String space;

    @Column(columnDefinition = "TEXT")
    private String explanation;

    private LocalDateTime createdAt = LocalDateTime.now();

    public AnalysisRecord() {}

    public AnalysisRecord(String code, String time, String space, String explanation) {
        this.code = code;
        this.time = time;
        this.space = space;
        this.explanation = explanation;
    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getTime() { return time; }
    public String getSpace() { return space; }
    public String getExplanation() { return explanation; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}