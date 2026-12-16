package com.fixora.fixora.controller;

import com.fixora.fixora.dto.response.CategoryResponse;
import com.fixora.fixora.dto.response.PagedResponse;
import com.fixora.fixora.dto.response.PublicIssueDetailResponse;
import com.fixora.fixora.dto.response.PublicIssueSummaryResponse;
import com.fixora.fixora.dto.response.PublicStatsResponse;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.enums.ComplaintStatus;
import com.fixora.fixora.service.PublicService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public")
public class PublicController {

    private final PublicService publicService;

    public PublicController(PublicService publicService) {
        this.publicService = publicService;
    }

    @GetMapping("/stats")
    public ResponseEntity<PublicStatsResponse> getStats() {
        return ResponseEntity.ok(publicService.getStats());
    }

    @GetMapping("/categories")
    public ResponseEntity<List<CategoryResponse>> getCategories() {
        return ResponseEntity.ok(publicService.getActiveCategories());
    }

    @GetMapping("/issues")
    public ResponseEntity<PagedResponse<PublicIssueSummaryResponse>> getPublicIssues(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) ComplaintPriority priority,
            @RequestParam(required = false) ComplaintStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "newest") String sort
    ) {
        return ResponseEntity.ok(
                publicService.getPublicIssues(search, categoryId, priority, status, page, size, sort));
    }

    @GetMapping("/issues/{id}")
    public ResponseEntity<PublicIssueDetailResponse> getPublicIssueById(@PathVariable Long id) {
        return ResponseEntity.ok(publicService.getPublicIssueById(id));
    }
}
