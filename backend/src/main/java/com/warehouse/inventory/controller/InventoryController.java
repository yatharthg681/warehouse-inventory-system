package com.warehouse.inventory.controller;

import com.warehouse.inventory.dto.InventoryBalanceDTO;
import com.warehouse.inventory.dto.InventorySummaryDTO;
import com.warehouse.inventory.service.InventoryService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping("/balances")
    public ResponseEntity<List<InventoryBalanceDTO>> getBalances(
            @RequestParam(required = false) Long warehouseId,
            @RequestParam(required = false) Long itemId,
            @RequestParam(required = false, defaultValue = "false") Boolean lowStockOnly) {
        return ResponseEntity.ok(inventoryService.getBalances(warehouseId, itemId, lowStockOnly));
    }

    @GetMapping("/summary")
    public ResponseEntity<InventorySummaryDTO> getSummary() {
        return ResponseEntity.ok(inventoryService.getSummary());
    }
}
