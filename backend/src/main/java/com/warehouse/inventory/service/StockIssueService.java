package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.response.StockIssueResponse;
import com.warehouse.inventory.entity.StockIssue;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.service.InventoryService.ItemWarehouseKey;
import com.warehouse.inventory.service.InventoryService.LockedEntities;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class StockIssueService {

    private final StockIssueRepository stockIssueRepository;
    private final InventoryService inventoryService;

    public StockIssueService(StockIssueRepository stockIssueRepository, InventoryService inventoryService) {
        this.stockIssueRepository = stockIssueRepository;
        this.inventoryService = inventoryService;
    }

    @Transactional(readOnly = true)
    public List<StockIssueResponse> getAllIssues() {
        return stockIssueRepository.findAllWithDetails().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public StockIssueResponse getIssueById(Long id) {
        StockIssue issue = stockIssueRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock issue not found with ID: " + id));
        return toResponse(issue);
    }

    @Transactional
    public StockIssueResponse createIssue(StockIssueRequest request) {
        String issueNumber = normalizeRequired(
                request.getIssueNumber(), "issueNumber", "Issue number is required");
        String issuedTo = normalizeRequired(
                request.getIssuedTo(), "issuedTo", "Issued To is required");
        validatePositiveQuantity(request.getQuantity());

        if (stockIssueRepository.existsByIssueNumberIgnoreCase(issueNumber)) {
            throw new DuplicateResourceException("A stock issue with number '" + issueNumber + "' already exists");
        }

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.put(new ItemWarehouseKey(request.getItemId(), request.getWarehouseId()), request.getQuantity().negate());

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(request.getItemId()),
                List.of(request.getWarehouseId()),
                deltas,
                "quantity");

        StockIssue issue = new StockIssue();
        issue.setIssueNumber(issueNumber);
        issue.setItem(locked.items().get(request.getItemId()));
        issue.setWarehouse(locked.warehouses().get(request.getWarehouseId()));
        issue.setIssueDate(request.getIssueDate());
        issue.setQuantity(request.getQuantity());
        issue.setIssuedTo(issuedTo);
        issue.setPurpose(normalizeOptional(request.getPurpose()));

        return toResponse(stockIssueRepository.save(issue));
    }

    @Transactional
    public StockIssueResponse updateIssue(Long id, StockIssueRequest request) {
        StockIssue existing = stockIssueRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock issue not found with ID: " + id));

        String issueNumber = normalizeRequired(
                request.getIssueNumber(), "issueNumber", "Issue number is required");
        String issuedTo = normalizeRequired(
                request.getIssuedTo(), "issuedTo", "Issued To is required");
        validatePositiveQuantity(request.getQuantity());

        if (stockIssueRepository.existsByIssueNumberIgnoreCaseAndIssueIdNot(issueNumber, id)) {
            throw new DuplicateResourceException("A stock issue with number '" + issueNumber + "' already exists");
        }

        Long oldItemId = existing.getItem().getItemId();
        Long oldWarehouseId = existing.getWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.merge(new ItemWarehouseKey(oldItemId, oldWarehouseId), existing.getQuantity(), BigDecimal::add);
        deltas.merge(
                new ItemWarehouseKey(request.getItemId(), request.getWarehouseId()),
                request.getQuantity().negate(),
                BigDecimal::add);

        LockedEntities locked = inventoryService.lockAndValidateProjectedBalances(
                List.of(oldItemId, request.getItemId()),
                List.of(oldWarehouseId, request.getWarehouseId()),
                deltas,
                "quantity");

        existing.setIssueNumber(issueNumber);
        existing.setItem(locked.items().get(request.getItemId()));
        existing.setWarehouse(locked.warehouses().get(request.getWarehouseId()));
        existing.setIssueDate(request.getIssueDate());
        existing.setQuantity(request.getQuantity());
        existing.setIssuedTo(issuedTo);
        existing.setPurpose(normalizeOptional(request.getPurpose()));

        return toResponse(stockIssueRepository.save(existing));
    }

    @Transactional
    public void deleteIssue(Long id) {
        StockIssue existing = stockIssueRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new ResourceNotFoundException("Stock issue not found with ID: " + id));

        Long itemId = existing.getItem().getItemId();
        Long warehouseId = existing.getWarehouse().getWarehouseId();

        Map<ItemWarehouseKey, BigDecimal> deltas = new HashMap<>();
        deltas.put(new ItemWarehouseKey(itemId, warehouseId), existing.getQuantity());

        inventoryService.lockAndValidateProjectedBalances(
                List.of(itemId),
                List.of(warehouseId),
                deltas,
                null);

        stockIssueRepository.delete(existing);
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

    private StockIssueResponse toResponse(StockIssue issue) {
        StockIssueResponse response = new StockIssueResponse();
        response.setIssueId(issue.getIssueId());
        response.setIssueNumber(issue.getIssueNumber());
        response.setItemId(issue.getItem().getItemId());
        response.setItemCode(issue.getItem().getItemCode());
        response.setItemName(issue.getItem().getItemName());
        response.setUnit(issue.getItem().getUnit());
        response.setWarehouseId(issue.getWarehouse().getWarehouseId());
        response.setWarehouseCode(issue.getWarehouse().getWarehouseCode());
        response.setWarehouseName(issue.getWarehouse().getWarehouseName());
        response.setIssueDate(issue.getIssueDate());
        response.setQuantity(issue.getQuantity());
        response.setIssuedTo(issue.getIssuedTo());
        response.setPurpose(issue.getPurpose());
        return response;
    }
}
