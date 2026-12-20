package com.warehouse.inventory.controller;

import com.warehouse.inventory.dto.request.StockTransferRequest;
import com.warehouse.inventory.dto.response.StockTransferResponse;
import com.warehouse.inventory.service.StockTransferService;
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
@RequestMapping("/api/stock-transfers")
public class StockTransferController {

    private final StockTransferService stockTransferService;

    public StockTransferController(StockTransferService stockTransferService) {
        this.stockTransferService = stockTransferService;
    }

    @GetMapping
    public ResponseEntity<List<StockTransferResponse>> getAllTransfers() {
        return ResponseEntity.ok(stockTransferService.getAllTransfers());
    }

    @GetMapping("/{id}")
    public ResponseEntity<StockTransferResponse> getTransferById(@PathVariable Long id) {
        return ResponseEntity.ok(stockTransferService.getTransferById(id));
    }

    @PostMapping
    public ResponseEntity<StockTransferResponse> createTransfer(@Valid @RequestBody StockTransferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(stockTransferService.createTransfer(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<StockTransferResponse> updateTransfer(
            @PathVariable Long id,
            @Valid @RequestBody StockTransferRequest request) {
        return ResponseEntity.ok(stockTransferService.updateTransfer(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTransfer(@PathVariable Long id) {
        stockTransferService.deleteTransfer(id);
        return ResponseEntity.noContent().build();
    }
}
