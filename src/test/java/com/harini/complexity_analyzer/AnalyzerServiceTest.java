package com.harini.complexity_analyzer;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AnalyzerServiceTest {

    private final AnalyzerService service = new AnalyzerService();

    @Test
    void singleLoopIsLinear() {
        AnalyzeResponse r = service.analyze("for(int i=0;i<n;i++){}");
        assertEquals("O(n)", r.time());
        assertEquals("O(1)", r.space());
    }

    @Test
    void nestedLoopsAreQuadratic() {
        AnalyzeResponse r = service.analyze("for(int i=0;i<n;i++){ for(int j=0;j<n;j++){} }");
        assertEquals("O(n^2)", r.time());
    }

    @Test
    void sequentialLoopsStayLinear() {
        AnalyzeResponse r = service.analyze("for(int i=0;i<n;i++){} for(int j=0;j<n;j++){}");
        assertEquals("O(n)", r.time());
    }

    @Test
    void doublingLoopIsLogarithmic() {
        AnalyzeResponse r = service.analyze("for(int i=1;i<n;i*=2){}");
        assertEquals("O(log n)", r.time());
    }

    @Test
    void fibonacciIsExponential() {
        AnalyzeResponse r = service.analyze(
                "int fib(int n){ if(n<=1) return n; return fib(n-1) + fib(n-2); }");
        assertEquals("O(2^n)", r.time());
        assertEquals("O(n)", r.space());
    }

    @Test
    void arrayUsesLinearSpace() {
        AnalyzeResponse r = service.analyze("int[] a = new int[n];");
        assertEquals("O(n)", r.space());
    }

    @Test
    void brokenCodeGivesFriendlyMessage() {
        AnalyzeResponse r = service.analyze("for(int i=0;i<n;i++){");
        assertEquals("?", r.time());
    }

    @Test
    void whileHalvingIsLogarithmic() {
        AnalyzeResponse r = service.analyze("while(n>1){ n/=2; }");
        assertEquals("O(log n)", r.time());
        assertEquals("O(1)", r.space());
    }

    @Test
    void factorialIsLinear() {
        AnalyzeResponse r = service.analyze("int fact(int n){ if(n<=1) return 1; return n * fact(n-1); }");
        assertEquals("O(n)", r.time());
        assertEquals("O(n)", r.space());
    }
}