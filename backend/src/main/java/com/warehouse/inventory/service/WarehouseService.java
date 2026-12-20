package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.dto.response.WarehouseResponse;
import com.warehouse.inventory.entity.Warehouse;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceConflictException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.repository.StockTransferRepository;
import com.warehouse.inventory.repository.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class WarehouseService {

    private final WarehouseRepository warehouseRepository;
    private final StockReceiptRepository stockReceiptRepository;
    private final StockIssueRepository stockIssueRepository;
    private final StockTransferRepository stockTransferRepository;

    public WarehouseService(
            WarehouseRepository warehouseRepository,
            StockReceiptRepository stockReceiptRepository,
            StockIssueRepository stockIssueRepository,
            StockTransferRepository stockTransferRepository) {
        this.warehouseRepository = warehouseRepository;
        this.stockReceiptRepository = stockReceiptRepository;
        this.stockIssueRepository = stockIssueRepository;
        this.stockTransferRepository = stockTransferRepository;
    }

    @Transactional(readOnly = true)
    public List<WarehouseResponse> getAllWarehouses(String search) {
        List<Warehouse> warehouses;
        if (search != null && !search.trim().isEmpty()) {
            String term = search.trim();
            warehouses = warehouseRepository
                    .findByWarehouseCodeContainingIgnoreCaseOrWarehouseNameContainingIgnoreCaseOrderByWarehouseCodeAsc(
                            term, term);
        } else {
            warehouses = warehouseRepository.findAllByOrderByWarehouseCodeAsc();
        }
        return warehouses.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public WarehouseResponse getWarehouseById(Long id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + id));
        return toResponse(warehouse);
    }

    @Transactional
    public WarehouseResponse createWarehouse(WarehouseRequest request) {
        String code = normalizeRequired(request.getWarehouseCode(), "warehouseCode", "Warehouse code is required");
        String name = normalizeRequired(request.getWarehouseName(), "warehouseName", "Warehouse name is required");

        if (warehouseRepository.existsByWarehouseCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("A warehouse with code '" + code + "' already exists");
        }

        Warehouse warehouse = new Warehouse();
        warehouse.setWarehouseCode(code);
        warehouse.setWarehouseName(name);
        warehouse.setAddress(normalizeOptional(request.getAddress()));
        warehouse.setCity(normalizeOptional(request.getCity()));
        warehouse.setContactPerson(normalizeOptional(request.getContactPerson()));
        warehouse.setActive(request.getActive() != null ? request.getActive() : Boolean.TRUE);

        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse updateWarehouse(Long id, WarehouseRequest request) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + id));

        String code = normalizeRequired(request.getWarehouseCode(), "warehouseCode", "Warehouse code is required");
        String name = normalizeRequired(request.getWarehouseName(), "warehouseName", "Warehouse name is required");

        if (warehouseRepository.existsByWarehouseCodeIgnoreCaseAndWarehouseIdNot(code, id)) {
            throw new DuplicateResourceException("A warehouse with code '" + code + "' already exists");
        }

        warehouse.setWarehouseCode(code);
        warehouse.setWarehouseName(name);
        warehouse.setAddress(normalizeOptional(request.getAddress()));
        warehouse.setCity(normalizeOptional(request.getCity()));
        warehouse.setContactPerson(normalizeOptional(request.getContactPerson()));
        if (request.getActive() != null) {
            warehouse.setActive(request.getActive());
        }

        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional
    public WarehouseResponse updateActiveStatus(Long id, Boolean active) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + id));
        boolean nextActive = active != null ? active : !Boolean.TRUE.equals(warehouse.getActive());
        warehouse.setActive(nextActive);
        return toResponse(warehouseRepository.save(warehouse));
    }

    @Transactional
    public void deleteWarehouse(Long id) {
        Warehouse warehouse = warehouseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + id));

        boolean referenced = stockReceiptRepository.existsByWarehouseWarehouseId(id)
                || stockIssueRepository.existsByWarehouseWarehouseId(id)
                || stockTransferRepository.existsByFromWarehouseWarehouseIdOrToWarehouseWarehouseId(id, id);
        if (referenced) {
            throw new ResourceConflictException(
                    "Cannot delete warehouse '" + warehouse.getWarehouseCode()
                            + "' because it is referenced by existing stock movements. Deactivate the warehouse instead.");
        }

        warehouseRepository.delete(warehouse);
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

    private WarehouseResponse toResponse(Warehouse warehouse) {
        WarehouseResponse response = new WarehouseResponse();
        response.setWarehouseId(warehouse.getWarehouseId());
        response.setWarehouseCode(warehouse.getWarehouseCode());
        response.setWarehouseName(warehouse.getWarehouseName());
        response.setAddress(warehouse.getAddress());
        response.setCity(warehouse.getCity());
        response.setContactPerson(warehouse.getContactPerson());
        response.setActive(warehouse.getActive());
        return response;
    }
}
