package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.response.StockReceiptResponse;
import com.warehouse.inventory.entity.StockReceipt;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.service.InventoryService.ItemWarehouseKey;
import com.warehouse.inventory.service.InventoryService.LockedEntities;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockReceiptService {

    private final StockReceiptRepository stockReceiptRepository;
    private final InventoryService inventoryService;

    public StockReceiptService(StockReceiptRepository stockReceiptRepository, InventoryService inventoryService) {
        this.stockReceiptRepository = stockReceiptRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional(readOnly = true)
    public List<StockReceiptResponse> getAllReceipts() {
        return stockReceiptRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StockReceiptResponse getReceiptById(Long id) {
        StockReceipt receipt = stockReceiptRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock receipt not found with ID: " + id));
        return toResponse(receipt);
    }

    @Transactional
    public StockReceiptResponse createReceipt(StockReceiptRequest request) {
        String receiptNumber = normalizeRequired(
                request.getReceiptNumber(), "receiptNumber", "Receipt number is required");
        validatePositiveQuantity(request.getQuantity());

        if (stockReceiptRepository.existsByReceiptNumberIgnoreCase(receiptNumber)) {
            throw new DuplicateResourceException("A stock receipt with number '" + receiptNumber + "' already exists");
        }

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.put(new ItemWarehouseKey(request.getItemId(), request.getWarehouseId()), request.getQuantity());

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(request.getItemId()),
                List.of(request.getWarehouseId()),
                deltas,
                "quantity");

        StockReceipt receipt = new StockReceipt();
        receipt.setReceiptNumber(receiptNumber);
        receipt.setItem(locked.items().get(request.getItemId()));
        receipt.setWarehouse(locked.warehouses().get(request.getWarehouseId()));
        receipt.setReceiptDate(request.getReceiptDate());
        receipt.setQuantity(request.getQuantity());
        receipt.setReferenceNumber(normalizeOptional(request.getReferenceNumber()));
        receipt.setRemarks(normalizeOptional(request.getRemarks()));

        return toResponse(stockReceiptRepository.save(receipt));
    }

    @Transactional
    public StockReceiptResponse updateReceipt(Long id, StockReceiptRequest request) {
        StockReceipt existing = stockReceiptRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock receipt not found with ID: " + id));

        String receiptNumber = normalizeRequired(
                request.getReceiptNumber(), "receiptNumber", "Receipt number is required");
        validatePositiveQuantity(request.getQuantity());

        if (stockReceiptRepository.existsByReceiptNumberIgnoreCaseAndReceiptIdNot(receiptNumber, id)) {
            throw new DuplicateResourceException("A stock receipt with number '" + receiptNumber + "' already exists");
        }

        Long oldItemId = existing.getItem().getItemId();
        Long oldWarehouseId = existing.getWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.merge(new ItemWarehouseKey(oldItemId, oldWarehouseId), existing.getQuantity().negate(), BigDecimal::add);
        deltas.merge(
                new ItemWarehouseKey(request.getItemId(), request.getWarehouseId()),
                request.getQuantity(),
                BigDecimal::add);

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(oldItemId, request.getItemId()),
                List.of(oldWarehouseId, request.getWarehouseId()),
                deltas,
                "quantity");

        existing.setReceiptNumber(receiptNumber);
        existing.setItem(locked.items().get(request.getItemId()));
        existing.setWarehouse(locked.warehouses().get(request.getWarehouseId()));
        existing.setReceiptDate(request.getReceiptDate());
        existing.setQuantity(request.getQuantity());
        existing.setReferenceNumber(normalizeOptional(request.getReferenceNumber()));
        existing.setRemarks(normalizeOptional(request.getRemarks()));

        return toResponse(stockReceiptRepository.save(existing));
    }

    @Transactional
    public void deleteReceipt(Long id) {
        StockReceipt existing = stockReceiptRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock receipt not found with ID: " + id));

        Long itemId = existing.getItem().getItemId();
        Long warehouseId = existing.getWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.put(new ItemWarehouseKey(itemId, warehouseId), existing.getQuantity().negate());

        inventoryService.lockAndValidateProjectedBalances(
                List.of(itemId),
                List.of(warehouseId),
                deltas,
                null);

        stockReceiptRepository.delete(existing);
    }

    private void validatePositiveQuantity(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessValidationException(
                    "Quantity must be greater than zero",
                    Map.of("quantity", "Quantity must be greater than zero"));
        }
    }

    private String normalizeRequired(String value, String field, String message) {
        if (value == null || value.trim().isEmpty()) {
            throw new BusinessValidationException(message, Map.of(field, message));
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private StockReceiptResponse toResponse(StockReceipt receipt) {
        StockReceiptResponse response = new StockReceiptResponse();
        response.setReceiptId(receipt.getReceiptId());
        response.setReceiptNumber(receipt.getReceiptNumber());
        response.setItemId(receipt.getItem().getItemId());
        response.setItemCode(receipt.getItem().getItemCode());
        response.setItemName(receipt.getItem().getItemName());
        response.setUnit(receipt.getItem().getUnit());
        response.setWarehouseId(receipt.getWarehouse().getWarehouseId());
        response.setWarehouseCode(receipt.getWarehouse().getWarehouseCode());
        response.setWarehouseName(receipt.getWarehouse().getWarehouseName());
        response.setReceiptDate(receipt.getReceiptDate());
        response.setQuantity(receipt.getQuantity());
        response.setReferenceNumber(receipt.getReferenceNumber());
        response.setRemarks(receipt.getRemarks());
        return response;
    }
}
