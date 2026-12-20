package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.response.ItemResponse;
import com.warehouse.inventory.entity.Item;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceConflictException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.ItemRepository;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.repository.StockTransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final StockReceiptRepository stockReceiptRepository;
    private final StockIssueRepository stockIssueRepository;
    private final StockTransferRepository stockTransferRepository;

    public ItemService(
            ItemRepository itemRepository,
            StockReceiptRepository stockReceiptRepository,
            StockIssueRepository stockIssueRepository,
            StockTransferRepository stockTransferRepository) {
        this.itemRepository = itemRepository;
        this.stockReceiptRepository = stockReceiptRepository;
        this.stockIssueRepository = stockIssueRepository;
        this.stockTransferRepository = stockTransferRepository;
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> getAllItems(String search) {
        List<Item> items;
        if (search != null && !search.trim().isEmpty()) {
            String term = search.trim();
            items = itemRepository.findByItemCodeContainingIgnoreCaseOrItemNameContainingIgnoreCaseOrderByItemCodeAsc(
                    term, term);
        } else {
            items = itemRepository.findAllByOrderByItemCodeAsc();
        }
        return items.stream().map(this::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse getItemById(Long id) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + id));
        return toResponse(item);
    }

    @Transactional
    public ItemResponse createItem(ItemRequest request) {
        String code = normalizeRequired(request.getItemCode(), "itemCode", "Item code is required");
        String name = normalizeRequired(request.getItemName(), "itemName", "Item name is required");
        String unit = normalizeRequired(request.getUnit(), "unit", "Unit is required");
        validateReorderLevel(request.getReorderLevel());

        if (itemRepository.existsByItemCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("An item with code '" + code + "' already exists");
        }

        Item item = new Item();
        item.setItemCode(code);
        item.setItemName(name);
        item.setCategory(normalizeOptional(request.getCategory()));
        item.setUnit(unit);
        item.setReorderLevel(request.getReorderLevel());
        item.setActive(request.getActive() != null ? request.getActive() : Boolean.TRUE);

        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse updateItem(Long id, ItemRequest request) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + id));

        String code = normalizeRequired(request.getItemCode(), "itemCode", "Item code is required");
        String name = normalizeRequired(request.getItemName(), "itemName", "Item name is required");
        String unit = normalizeRequired(request.getUnit(), "unit", "Unit is required");
        validateReorderLevel(request.getReorderLevel());

        if (itemRepository.existsByItemCodeIgnoreCaseAndItemIdNot(code, id)) {
            throw new DuplicateResourceException("An item with code '" + code + "' already exists");
        }

        item.setItemCode(code);
        item.setItemName(name);
        item.setCategory(normalizeOptional(request.getCategory()));
        item.setUnit(unit);
        item.setReorderLevel(request.getReorderLevel());
        if (request.getActive() != null) {
            item.setActive(request.getActive());
        }

        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse updateActiveStatus(Long id, Boolean active) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + id));
        boolean nextActive = active != null ? active : !Boolean.TRUE.equals(item.getActive());
        item.setActive(nextActive);
        return toResponse(itemRepository.save(item));
    }

    @Transactional
    public void deleteItem(Long id) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + id));

        boolean referenced = stockReceiptRepository.existsByItemItemId(id)
                || stockIssueRepository.existsByItemItemId(id)
                || stockTransferRepository.existsByItemItemId(id);
        if (referenced) {
            throw new ResourceConflictException(
                    "Cannot delete item '" + item.getItemCode()
                            + "' because it is referenced by existing stock movements. Deactivate the item instead.");
        }

        itemRepository.delete(item);
    }

    private void validateReorderLevel(BigDecimal reorderLevel) {
        if (reorderLevel == null || reorderLevel.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessValidationException(
                    "Reorder level must be zero or greater",
                    Map.of("reorderLevel", "Reorder level must be zero or greater"));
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

    private ItemResponse toResponse(Item item) {
        ItemResponse response = new ItemResponse();
        response.setItemId(item.getItemId());
        response.setItemCode(item.getItemCode());
        response.setItemName(item.getItemName());
        response.setCategory(item.getCategory());
        response.setUnit(item.getUnit());
        response.setReorderLevel(item.getReorderLevel());
        response.setActive(item.getActive());
        return response;
    }
}
