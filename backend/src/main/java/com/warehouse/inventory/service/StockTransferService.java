package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.request.StockTransferRequest;
import com.warehouse.inventory.dto.response.StockTransferResponse;
import com.warehouse.inventory.entity.StockTransfer;
import com.warehouse.inventory.entity.TransferStatus;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.StockTransferRepository;
import com.warehouse.inventory.service.InventoryService.ItemWarehouseKey;
import com.warehouse.inventory.service.InventoryService.LockedEntities;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockTransferService {

    private final StockTransferRepository stockTransferRepository;
    private final InventoryService inventoryService;

    public StockTransferService(StockTransferRepository stockTransferRepository, InventoryService inventoryService) {
        this.stockTransferRepository = stockTransferRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional(readOnly = true)
    public List<StockTransferResponse> getAllTransfers() {
        return stockTransferRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StockTransferResponse getTransferById(Long id) {
        StockTransfer transfer = stockTransferRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock transfer not found with ID: " + id));
        return toResponse(transfer);
    }

    @Transactional
    public StockTransferResponse createTransfer(StockTransferRequest request) {
        String transferNumber = normalizeRequired(
                request.getTransferNumber(), "transferNumber", "Transfer number is required");
        validatePositiveQuantity(request.getQuantity());
        validateDistinctWarehouses(request.getFromWarehouseId(), request.getToWarehouseId());
        validateStatus(request.getStatus());

        if (stockTransferRepository.existsByTransferNumberIgnoreCase(transferNumber)) {
            throw new DuplicateResourceException("A stock transfer with number '" + transferNumber + "' already exists");
        }

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        addTransferEffect(
                deltas,
                request.getItemId(),
                request.getFromWarehouseId(),
                request.getToWarehouseId(),
                request.getQuantity(),
                request.getStatus(),
                1);

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(request.getItemId()),
                List.of(request.getFromWarehouseId(), request.getToWarehouseId()),
                deltas,
                "quantity");

        StockTransfer transfer = new StockTransfer();
        transfer.setTransferNumber(transferNumber);
        transfer.setItem(locked.items().get(request.getItemId()));
        transfer.setFromWarehouse(locked.warehouses().get(request.getFromWarehouseId()));
        transfer.setToWarehouse(locked.warehouses().get(request.getToWarehouseId()));
        transfer.setTransferDate(request.getTransferDate());
        transfer.setQuantity(request.getQuantity());
        transfer.setStatus(request.getStatus());

        return toResponse(stockTransferRepository.save(transfer));
    }

    @Transactional
    public StockTransferResponse updateTransfer(Long id, StockTransferRequest request) {
        StockTransfer existing = stockTransferRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock transfer not found with ID: " + id));

        String transferNumber = normalizeRequired(
                request.getTransferNumber(), "transferNumber", "Transfer number is required");
        validatePositiveQuantity(request.getQuantity());
        validateDistinctWarehouses(request.getFromWarehouseId(), request.getToWarehouseId());
        validateStatus(request.getStatus());

        if (stockTransferRepository.existsByTransferNumberIgnoreCaseAndTransferIdNot(transferNumber, id)) {
            throw new DuplicateResourceException("A stock transfer with number '" + transferNumber + "' already exists");
        }

        Long oldItemId = existing.getItem().getItemId();
        Long oldFromId = existing.getFromWarehouse().getWarehouseId();
        Long oldToId = existing.getToWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        addTransferEffect(deltas, oldItemId, oldFromId, oldToId, existing.getQuantity(), existing.getStatus(), -1);
        addTransferEffect(
                deltas,
                request.getItemId(),
                request.getFromWarehouseId(),
                request.getToWarehouseId(),
                request.getQuantity(),
                request.getStatus(),
                1);

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(oldItemId, request.getItemId()),
                List.of(oldFromId, oldToId, request.getFromWarehouseId(), request.getToWarehouseId()),
                deltas,
                "quantity");

        existing.setTransferNumber(transferNumber);
        existing.setItem(locked.items().get(request.getItemId()));
        existing.setFromWarehouse(locked.warehouses().get(request.getFromWarehouseId()));
        existing.setToWarehouse(locked.warehouses().get(request.getToWarehouseId()));
        existing.setTransferDate(request.getTransferDate());
        existing.setQuantity(request.getQuantity());
        existing.setStatus(request.getStatus());

        return toResponse(stockTransferRepository.save(existing));
    }

    @Transactional
    public void deleteTransfer(Long id) {
        StockTransfer existing = stockTransferRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock transfer not found with ID: " + id));

        Long itemId = existing.getItem().getItemId();
        Long fromId = existing.getFromWarehouse().getWarehouseId();
        Long toId = existing.getToWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        addTransferEffect(deltas, itemId, fromId, toId, existing.getQuantity(), existing.getStatus(), -1);

        inventoryService.lockAndValidateProjectedBalances(
                List.of(itemId),
                List.of(fromId, toId),
                deltas,
                null);

        stockTransferRepository.delete(existing);
    }

    private void addTransferEffect(
            Map<ItemWarehouseKey, BigDecimal> deltas,
            Long itemId,
            Long fromWarehouseId,
            Long toWarehouseId,
            BigDecimal quantity,
            TransferStatus status,
            int direction) {
        if (status != TransferStatus.COMPLETED) {
            return;
        }
        BigDecimal signedQty = direction >= 0 ? quantity : quantity.negate();
        deltas.merge(new ItemWarehouseKey(itemId, fromWarehouseId), signedQty.negate(), BigDecimal::add);
        deltas.merge(new ItemWarehouseKey(itemId, toWarehouseId), signedQty, BigDecimal::add);
    }

    private void validateDistinctWarehouses(Long fromWarehouseId, Long toWarehouseId) {
        if (fromWarehouseId != null && fromWarehouseId.equals(toWarehouseId)) {
            throw new BusinessValidationException(
                    "Source and destination warehouses must differ",
                    Map.of("toWarehouseId", "Source and destination warehouses must differ"));
        }
    }

    private void validateStatus(TransferStatus status) {
        if (status == null) {
            throw new BusinessValidationException(
                    "Transfer status is required",
                    Map.of("status", "Transfer status is required"));
        }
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

    private StockTransferResponse toResponse(StockTransfer transfer) {
        StockTransferResponse response = new StockTransferResponse();
        response.setTransferId(transfer.getTransferId());
        response.setTransferNumber(transfer.getTransferNumber());
        response.setItemId(transfer.getItem().getItemId());
        response.setItemCode(transfer.getItem().getItemCode());
        response.setItemName(transfer.getItem().getItemName());
        response.setUnit(transfer.getItem().getUnit());
        response.setFromWarehouseId(transfer.getFromWarehouse().getWarehouseId());
        response.setFromWarehouseCode(transfer.getFromWarehouse().getWarehouseCode());
        response.setFromWarehouseName(transfer.getFromWarehouse().getWarehouseName());
        response.setToWarehouseId(transfer.getToWarehouse().getWarehouseId());
        response.setToWarehouseCode(transfer.getToWarehouse().getWarehouseCode());
        response.setToWarehouseName(transfer.getToWarehouse().getWarehouseName());
        response.setTransferDate(transfer.getTransferDate());
        response.setQuantity(transfer.getQuantity());
        response.setStatus(transfer.getStatus());
        return response;
    }
}
