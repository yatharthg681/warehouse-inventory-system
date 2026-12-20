package com.warehouse.inventory.controller;

import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.response.StockReceiptResponse;
import com.warehouse.inventory.service.StockReceiptService;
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
@RequestMapping("/api/stock-receipts")
public class StockReceiptController {

    private final StockReceiptService stockReceiptService;

    public StockReceiptController(StockReceiptService stockReceiptService) {
        this.stockReceiptService = stockReceiptService;
    }

    @GetMapping
    public ResponseEntity<List<StockReceiptResponse>> getAllReceipts() {
        return ResponseEntity.ok(stockReceiptService.getAllReceipts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockReceiptResponse> getReceiptById(@PathVariable Long id) {
        return ResponseEntity.ok(stockReceiptService.getReceiptById(id));
    }

    @PostMapping
    public ResponseEntity<StockReceiptResponse> createReceipt(@Valid @RequestBody StockReceiptRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockReceiptService.createReceipt(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StockReceiptResponse> updateReceipt(
            @PathVariable Long id,
            @Valid @RequestBody StockReceiptRequest request) {
        return ResponseEntity.ok(stockReceiptService.updateReceipt(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReceipt(@PathVariable Long id) {
        stockReceiptService.deleteReceipt(id);
        return ResponseEntity.noContent().build();
    }
}
