package com.fixora.fixora.service;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.dto.response.AiAnalysisResponse;
import com.fixora.fixora.entity.Department;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.enums.AiAnalysisSource;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.service.impl.AiCategorizationServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AiCategorizationServiceImplTest {

    @Mock
    private IssueCategoryRepository categoryRepository;

    private AiCategorizationServiceImpl aiService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getAi().setGeminiApiKey("");
        props.getAi().setGeminiModel("gemini-2.5-flash");
        aiService = new AiCategorizationServiceImpl(props, categoryRepository, new ObjectMapper());
    }

    @Test
    void fallsBackToRuleBasedWhenGeminiKeyMissing() {
        Department powerDept = new Department();
        powerDept.setId(3L);
        powerDept.setDepartmentName("Power & Street Lighting");

        IssueCategory electricity = new IssueCategory();
        electricity.setId(3L);
        electricity.setCategoryName("Electricity Problems");
        electricity.setDefaultDepartment(powerDept);

        IssueCategory roads = new IssueCategory();
        roads.setId(1L);
        roads.setCategoryName("Road Damage");
        roads.setDefaultDepartment(powerDept);

        when(categoryRepository.findByActiveTrueOrderByCategoryNameAsc()).thenReturn(List.of(roads, electricity));

        AiAnalysisResponse response = aiService.analyze(
                "Exposed electrical wire near school gate",
                "Live wire sparking near the main school gate after storm."
        );

        assertEquals(AiAnalysisSource.RULE_BASED, response.analysisSource());
        assertEquals(3L, response.suggestedCategoryId());
        assertEquals("Electricity Problems", response.suggestedCategoryName());
        assertEquals(ComplaintPriority.URGENT, response.suggestedPriority());
        assertNull(response.confidence());
    }

    @Test
    void fallsBackToRuleBasedWhenGeminiUnreachable() {
        AppProperties props = new AppProperties();
        props.getAi().setGeminiApiKey("fake-key-for-unreachable-test");
        props.getAi().setGeminiBaseUrl("http://127.0.0.1:1");
        props.getAi().setTimeoutMs(2000);
        AiCategorizationServiceImpl unreachableAiService =
                new AiCategorizationServiceImpl(props, categoryRepository, new ObjectMapper());

        Department waterDept = new Department();
        waterDept.setId(2L);
        waterDept.setDepartmentName("Municipal Water Board");

        IssueCategory water = new IssueCategory();
        water.setId(2L);
        water.setCategoryName("Water Supply");
        water.setDefaultDepartment(waterDept);

        when(categoryRepository.findByActiveTrueOrderByCategoryNameAsc()).thenReturn(List.of(water));

        AiAnalysisResponse response = unreachableAiService.analyze(
                "Major water pipe leak on Elm Street",
                "Continuous water leak flooding sidewalk since morning."
        );

        assertEquals(AiAnalysisSource.RULE_BASED, response.analysisSource());
        assertEquals("Water Supply", response.suggestedCategoryName());
        assertEquals(ComplaintPriority.URGENT, response.suggestedPriority());
    }
}
