package com.fixora.fixora.service;

import com.fixora.fixora.dto.request.AiAnalyzeRequest;
import com.fixora.fixora.dto.response.AiAnalysisResponse;

public interface AiCategorizationService {

    AiAnalysisResponse analyze(AiAnalyzeRequest request);

    AiAnalysisResponse analyze(String title, String description);
}
