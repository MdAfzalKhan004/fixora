package com.fixora.fixora.controller;

import com.fixora.fixora.dto.request.AiAnalyzeRequest;
import com.fixora.fixora.dto.response.AiAnalysisResponse;
import com.fixora.fixora.service.AiCategorizationService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiCategorizationService aiCategorizationService;

    public AiController(AiCategorizationService aiCategorizationService) {
        this.aiCategorizationService = aiCategorizationService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<AiAnalysisResponse> analyze(@Valid @RequestBody AiAnalyzeRequest request) {
        return ResponseEntity.ok(aiCategorizationService.analyze(request));
    }
}
