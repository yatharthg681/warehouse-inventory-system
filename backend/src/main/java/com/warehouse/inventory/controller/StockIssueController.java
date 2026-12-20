package com.warehouse.inventory.controller;

import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.response.StockIssueResponse;
import com.warehouse.inventory.service.StockIssueService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/stock-issues")
public class StockIssueController {

    private final StockIssueService stockIssueService;

    public StockIssueController(StockIssueService stockIssueService) {
        this.stockIssueService = stockIssueService;
    }

    @GetMapping
    public ResponseEntity<List<StockIssueResponse>> getAllIssues() {
        return ResponseEntity.ok(stockIssueService.getAllIssues());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockIssueResponse> getIssueById(@PathVariable Long id) {
        return ResponseEntity.ok(stockIssueService.getIssueById(id));
    }

    @PostMapping
    public ResponseEntity<StockIssueResponse> createIssue(@Valid @RequestBody StockIssueRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockIssueService.createIssue(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StockIssueResponse> updateIssue(
            @PathVariable Long id,
            @Valid @RequestBody StockIssueRequest request) {
        return ResponseEntity.ok(stockIssueService.updateIssue(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteIssue(@PathVariable Long id) {
        stockIssueService.deleteIssue(id);
        return ResponseEntity.noContent().build();
    }
}
