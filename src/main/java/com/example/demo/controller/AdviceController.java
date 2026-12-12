package com.example.demo.controller;

import com.example.demo.model.AdviceResponse;
import com.example.demo.service.AnalysisService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/advice")
public class AdviceController {

    private final AnalysisService analysisService;

    public AdviceController(AnalysisService analysisService) {
        this.analysisService = analysisService;
    }

    @GetMapping
    public AdviceResponse getAdvice(@RequestParam("stock") String stock) {
        return analysisService.getAdvice(stock);
    }
}