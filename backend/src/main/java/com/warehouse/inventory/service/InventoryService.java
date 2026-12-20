package com.warehouse.inventory.service;

import com.warehouse.inventory.dto.InventoryBalanceDTO;
import com.warehouse.inventory.dto.InventorySummaryDTO;
import com.warehouse.inventory.dto.response.RecentMovementDTO;
import com.warehouse.inventory.entity.Item;
import com.warehouse.inventory.entity.StockIssue;
import com.warehouse.inventory.entity.StockReceipt;
import com.warehouse.inventory.entity.StockTransfer;
import com.warehouse.inventory.entity.TransferStatus;
import com.warehouse.inventory.entity.Warehouse;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.ItemRepository;
import com.warehouse.inventory.repository.ItemWarehouseQuantityProjection;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.repository.StockTransferRepository;
import com.warehouse.inventory.repository.WarehouseRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

@Service
public class InventoryService {

    public record ItemWarehouseKey(Long itemId, Long warehouseId) {
    }

    public record LockedEntities(Map<Long, Item> items, Map<Long, Warehouse> warehouses) {
    }

    private final ItemRepository itemRepository;
    private final WarehouseRepository warehouseRepository;
    private final StockReceiptRepository stockReceiptRepository;
    private final StockIssueRepository stockIssueRepository;
    private final StockTransferRepository stockTransferRepository;

    public InventoryService(
            ItemRepository itemRepository,
            WarehouseRepository warehouseRepository,
            StockReceiptRepository stockReceiptRepository,
            StockIssueRepository stockIssueRepository,
            StockTransferRepository stockTransferRepository) {
        this.itemRepository = itemRepository;
        this.warehouseRepository = warehouseRepository;
        this.stockReceiptRepository = stockReceiptRepository;
        this.stockIssueRepository = stockIssueRepository;
        this.stockTransferRepository = stockTransferRepository;
    }

    /**
     * Locks involved Item and Warehouse master rows in deterministic ascending ID order
     * before reading stock balances or persisting stock-affecting movements.
     */
    @Transactional
    public LockedEntities lockItemsAndWarehouses(Collection<Long> itemIds, Collection<Long> warehouseIds) {
        Map<Long, Item> lockedItems = new HashMap<>();
        for (Long itemId : new TreeSet<>(itemIds)) {
            Item item = itemRepository.findByIdForUpdate(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + itemId));
            lockedItems.put(itemId, item);
        }

        Map<Long, Warehouse> lockedWarehouses = new HashMap<>();
        for (Long warehouseId : new TreeSet<>(warehouseIds)) {
            Warehouse warehouse = warehouseRepository.findByIdForUpdate(warehouseId)
                    .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + warehouseId));
            lockedWarehouses.put(warehouseId, warehouse);
        }

        return new LockedEntities(lockedItems, lockedWarehouses);
    }

    /**
     * Acquires locks on all referenced master rows, recalculates current balances,
     * and validates that no projected balance becomes negative after applying all deltas.
     */
    @Transactional
    public LockedEntities lockAndValidateProjectedBalances(
            Collection<Long> itemIdsToLock,
            Collection<Long> warehouseIdsToLock,
            Map<ItemWarehouseKey, BigDecimal> deltas,
            String quantityFieldForError) {

        TreeSet<Long> allItemIds = new TreeSet<>(itemIdsToLock);
        TreeSet<Long> allWarehouseIds = new TreeSet<>(warehouseIdsToLock);
        for (ItemWarehouseKey key : deltas.keySet()) {
            allItemIds.add(key.itemId());
            allWarehouseIds.add(key.warehouseId());
        }

        LockedEntities locked = lockItemsAndWarehouses(allItemIds, allWarehouseIds);

        for (Map.Entry<ItemWarehouseKey, BigDecimal> entry : deltas.entrySet()) {
            BigDecimal delta = entry.getValue();
            if (delta != null && delta.compareTo(BigDecimal.ZERO) < 0) {
                ItemWarehouseKey key = entry.getKey();
                BigDecimal currentStock = calculateStockBalance(key.itemId(), key.warehouseId());
                BigDecimal projectedStock = currentStock.add(delta);
                if (projectedStock.compareTo(BigDecimal.ZERO) < 0) {
                    Item item = locked.items().get(key.itemId());
                    Warehouse warehouse = locked.warehouses().get(key.warehouseId());
                    String message = "Insufficient stock available for item " + item.getItemCode()
                            + " (" + item.getItemName() + ") in warehouse " + warehouse.getWarehouseName()
                            + ". Available stock: " + currentStock
                            + ", projected balance after operation: " + projectedStock;
                    Map<String, String> fieldErrors = quantityFieldForError != null
                            ? Map.of(quantityFieldForError, message)
                            : Map.of();
                    throw new BusinessValidationException(message, fieldErrors);
                }
            }
        }

        return locked;
    }

    @Transactional(readOnly = true)
    public BigDecimal calculateStockBalance(Long itemId, Long warehouseId) {
        BigDecimal receipts = safeAmount(stockReceiptRepository.sumQuantityByItemAndWarehouse(itemId, warehouseId));
        BigDecimal issues = safeAmount(stockIssueRepository.sumQuantityByItemAndWarehouse(itemId, warehouseId));
        BigDecimal outgoing = safeAmount(stockTransferRepository.sumCompletedOutgoingByItemAndWarehouse(itemId, warehouseId));
        BigDecimal incoming = safeAmount(stockTransferRepository.sumCompletedIncomingByItemAndWarehouse(itemId, warehouseId));

        return receipts.subtract(issues).subtract(outgoing).add(incoming);
    }

    @Transactional(readOnly = true)
    public List<InventoryBalanceDTO> getBalances(Long warehouseId, Long itemId, Boolean lowStockOnly) {
        List<Item> items;
        if (itemId != null) {
            Item item = itemRepository.findById(itemId)
                    .orElseThrow(() -> new ResourceNotFoundException("Item not found with ID: " + itemId));
            items = List.of(item);
        } else {
            items = itemRepository.findAllByOrderByItemCodeAsc();
        }

        List<Warehouse> warehouses;
        if (warehouseId != null) {
            Warehouse warehouse = warehouseRepository.findById(warehouseId)
                    .orElseThrow(() -> new ResourceNotFoundException("Warehouse not found with ID: " + warehouseId));
            warehouses = List.of(warehouse);
        } else {
            warehouses = warehouseRepository.findAllByOrderByWarehouseCodeAsc();
        }

        if (items.isEmpty() || warehouses.isEmpty()) {
            return List.of();
        }

        Map<ItemWarehouseKey, BigDecimal> receiptMap = toMap(stockReceiptRepository.sumAllGroupedByItemAndWarehouse());
        Map<ItemWarehouseKey, BigDecimal> issueMap = toMap(stockIssueRepository.sumAllGroupedByItemAndWarehouse());
        Map<ItemWarehouseKey, BigDecimal> outgoingMap = toMap(stockTransferRepository.sumCompletedOutgoingGroupedByItemAndWarehouse());
        Map<ItemWarehouseKey, BigDecimal> incomingMap = toMap(stockTransferRepository.sumCompletedIncomingGroupedByItemAndWarehouse());

        boolean filterLowStock = Boolean.TRUE.equals(lowStockOnly);
        List<InventoryBalanceDTO> balances = new ArrayList<>();

        for (Warehouse warehouse : warehouses) {
            for (Item item : items) {
                ItemWarehouseKey key = new ItemWarehouseKey(item.getItemId(), warehouse.getWarehouseId());
                BigDecimal currentStock = receiptMap.getOrDefault(key, BigDecimal.ZERO)
                        .subtract(issueMap.getOrDefault(key, BigDecimal.ZERO))
                        .subtract(outgoingMap.getOrDefault(key, BigDecimal.ZERO))
                        .add(incomingMap.getOrDefault(key, BigDecimal.ZERO));

                boolean isLowStock = currentStock.compareTo(safeAmount(item.getReorderLevel())) <= 0;
                if (filterLowStock && !isLowStock) {
                    continue;
                }

                balances.add(new InventoryBalanceDTO(
                        item.getItemId(),
                        item.getItemCode(),
                        item.getItemName(),
                        item.getUnit(),
                        item.getReorderLevel(),
                        warehouse.getWarehouseId(),
                        warehouse.getWarehouseName(),
                        currentStock,
                        isLowStock));
            }
        }

        return balances;
    }

    @Transactional(readOnly = true)
    public InventorySummaryDTO getSummary() {
        InventorySummaryDTO summary = new InventorySummaryDTO();
        summary.setTotalItems(itemRepository.count());
        summary.setActiveItems(itemRepository.countByActiveTrue());
        summary.setTotalWarehouses(warehouseRepository.count());
        summary.setActiveWarehouses(warehouseRepository.countByActiveTrue());
        summary.setLowStockCount(getBalances(null, null, Boolean.TRUE).size());
        summary.setTotalReceipts(stockReceiptRepository.count());
        summary.setTotalIssues(stockIssueRepository.count());
        summary.setTotalTransfers(stockTransferRepository.count());
        summary.setPendingTransfers(stockTransferRepository.countByStatus(TransferStatus.PENDING));
        summary.setRecentMovements(buildRecentMovements());
        return summary;
    }

    private List<RecentMovementDTO> buildRecentMovements() {
        PageRequest topFive = PageRequest.of(0, 5);
        List<RecentMovementDTO> combined = new ArrayList<>();

        for (StockReceipt receipt : stockReceiptRepository.findRecentWithDetails(topFive)) {
            combined.add(new RecentMovementDTO(
                    "RECEIPT",
                    receipt.getReceiptNumber(),
                    receipt.getReceiptDate(),
                    receipt.getItem().getItemCode(),
                    receipt.getItem().getItemName(),
                    receipt.getItem().getUnit(),
                    receipt.getWarehouse().getWarehouseName(),
                    receipt.getQuantity(),
                    "POSTED"));
        }

        for (StockIssue issue : stockIssueRepository.findRecentWithDetails(topFive)) {
            combined.add(new RecentMovementDTO(
                    "ISSUE",
                    issue.getIssueNumber(),
                    issue.getIssueDate(),
                    issue.getItem().getItemCode(),
                    issue.getItem().getItemName(),
                    issue.getItem().getUnit(),
                    issue.getWarehouse().getWarehouseName(),
                    issue.getQuantity(),
                    "POSTED"));
        }

        for (StockTransfer transfer : stockTransferRepository.findRecentWithDetails(topFive)) {
            combined.add(new RecentMovementDTO(
                    "TRANSFER",
                    transfer.getTransferNumber(),
                    transfer.getTransferDate(),
                    transfer.getItem().getItemCode(),
                    transfer.getItem().getItemName(),
                    transfer.getItem().getUnit(),
                    transfer.getFromWarehouse().getWarehouseName() + " -> " + transfer.getToWarehouse().getWarehouseName(),
                    transfer.getQuantity(),
                    transfer.getStatus().name()));
        }

        return combined.stream()
                .sorted(Comparator.comparing(
                        RecentMovementDTO::getMovementDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(8)
                .toList();
    }

    private Map<ItemWarehouseKey, BigDecimal> toMap(List<ItemWarehouseQuantityProjection> projections) {
        Map<ItemWarehouseKey, BigDecimal> map = new HashMap<>();
        for (ItemWarehouseQuantityProjection projection : projections) {
            map.put(
                    new ItemWarehouseKey(projection.getItemId(), projection.getWarehouseId()),
                    safeAmount(projection.getTotalQuantity()));
        }
        return map;
    }

    private BigDecimal safeAmount(BigDecimal value) {
        return value != null ? value : BigDecimal.ZERO;
    }
}
