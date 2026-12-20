package com.warehouse.inventory;

import com.warehouse.inventory.dto.InventoryBalanceDTO;
import com.warehouse.inventory.dto.InventorySummaryDTO;
import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.request.StockTransferRequest;
import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.entity.TransferStatus;
import com.warehouse.inventory.repository.ItemRepository;
import com.warehouse.inventory.repository.ItemWarehouseQuantityProjection;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.repository.StockTransferRepository;
import com.warehouse.inventory.repository.WarehouseRepository;
import com.warehouse.inventory.service.InventoryService;
import com.warehouse.inventory.service.ItemService;
import com.warehouse.inventory.service.StockIssueService;
import com.warehouse.inventory.service.StockReceiptService;
import com.warehouse.inventory.service.StockTransferService;
import com.warehouse.inventory.service.WarehouseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
class InventoryAndRepositoryTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private WarehouseService warehouseService;

    @Autowired
    private StockReceiptService stockReceiptService;

    @Autowired
    private StockIssueService stockIssueService;

    @Autowired
    private StockTransferService stockTransferService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private StockTransferRepository stockTransferRepository;

    @Autowired
    private StockIssueRepository stockIssueRepository;

    @Autowired
    private StockReceiptRepository stockReceiptRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private WarehouseRepository warehouseRepository;

    private Long itemAId;
    private Long itemBId;
    private Long wh1Id;
    private Long wh2Id;

    @BeforeEach
    void setUp() {
        stockTransferRepository.deleteAll();
        stockIssueRepository.deleteAll();
        stockReceiptRepository.deleteAll();
        itemRepository.deleteAll();
        warehouseRepository.deleteAll();

        itemAId = createItem("ITM-A", "Hex Nut", "25.00");
        itemBId = createItem("ITM-B", "Washer", "10.00");
        wh1Id = createWarehouse("WH-1", "North Hub");
        wh2Id = createWarehouse("WH-2", "South Hub");
    }

    @Test
    void stockFormula_combinesReceiptsIssuesAndTransfersCorrectly() {
        // WH-1 receives 100, issues 20, transfers 30 out (COMPLETED), ignores 15 PENDING and 10 CANCELLED
        createReceipt("REC-1", itemAId, wh1Id, "100.00");
        createIssue("ISS-1", itemAId, wh1Id, "20.00");
        createTransfer("TRF-1", itemAId, wh1Id, wh2Id, "30.00", TransferStatus.COMPLETED);
        createTransfer("TRF-2", itemAId, wh1Id, wh2Id, "15.00", TransferStatus.PENDING);
        createTransfer("TRF-3", itemAId, wh1Id, wh2Id, "10.00", TransferStatus.CANCELLED);

        // WH-2 also receives 5 directly and transfers 8 back to WH-1 (COMPLETED)
        createReceipt("REC-2", itemAId, wh2Id, "5.00");
        createTransfer("TRF-4", itemAId, wh2Id, wh1Id, "8.00", TransferStatus.COMPLETED);

        // Expected WH-1: 100 - 20 - 30 + 8 = 58
        // Expected WH-2: 5 + 30 - 8 = 27
        assertEquals(0, new BigDecimal("58.00").compareTo(inventoryService.calculateStockBalance(itemAId, wh1Id)));
        assertEquals(0, new BigDecimal("27.00").compareTo(inventoryService.calculateStockBalance(itemAId, wh2Id)));
    }

    @Test
    void balances_supportWarehouseItemZeroStockAndLowStockFiltering() {
        // ITM-A (reorderLevel=25) in WH-1 has 25.00 -> lowStock (<= reorderLevel)
        // ITM-A in WH-2 has 40.00 -> not lowStock
        // ITM-B (reorderLevel=10) has zero movements -> 0.00 in both warehouses -> lowStock
        createReceipt("REC-F1", itemAId, wh1Id, "25.00");
        createReceipt("REC-F2", itemAId, wh2Id, "40.00");

        List<InventoryBalanceDTO> allBalances = inventoryService.getBalances(null, null, false);
        assertEquals(4, allBalances.size());

        List<InventoryBalanceDTO> wh1Balances = inventoryService.getBalances(wh1Id, null, false);
        assertEquals(2, wh1Balances.size());
        assertTrue(wh1Balances.stream().allMatch(b -> b.getWarehouseId().equals(wh1Id)));

        List<InventoryBalanceDTO> itemBBalances = inventoryService.getBalances(null, itemBId, false);
        assertEquals(2, itemBBalances.size());
        assertTrue(itemBBalances.stream().allMatch(b -> b.getCurrentStock().compareTo(BigDecimal.ZERO) == 0));

        List<InventoryBalanceDTO> lowStockBalances = inventoryService.getBalances(null, null, true);
        assertEquals(3, lowStockBalances.size());
        assertFalse(lowStockBalances.stream()
                .anyMatch(b -> b.getItemId().equals(itemAId) && b.getWarehouseId().equals(wh2Id)));

        InventorySummaryDTO summary = inventoryService.getSummary();
        assertEquals(2, summary.getTotalItems());
        assertEquals(2, summary.getTotalWarehouses());
        assertEquals(3, summary.getLowStockCount());
        assertEquals(2, summary.getTotalReceipts());
    }

    @Test
    void repositoryAggregateQueries_handleEmptyAndPopulatedBigDecimalSums() {
        // Empty database must return BigDecimal.ZERO for single-pair sums and empty lists for grouped sums
        assertEquals(0, BigDecimal.ZERO.compareTo(stockReceiptRepository.sumQuantityByItemAndWarehouse(itemAId, wh1Id)));
        assertEquals(0, BigDecimal.ZERO.compareTo(stockIssueRepository.sumQuantityByItemAndWarehouse(itemAId, wh1Id)));
        assertEquals(0, BigDecimal.ZERO.compareTo(
                stockTransferRepository.sumCompletedOutgoingByItemAndWarehouse(itemAId, wh1Id)));
        assertEquals(0, BigDecimal.ZERO.compareTo(
                stockTransferRepository.sumCompletedIncomingByItemAndWarehouse(itemAId, wh1Id)));

        assertTrue(stockReceiptRepository.sumAllGroupedByItemAndWarehouse().isEmpty());
        assertTrue(stockIssueRepository.sumAllGroupedByItemAndWarehouse().isEmpty());
        assertTrue(stockTransferRepository.sumCompletedOutgoingGroupedByItemAndWarehouse().isEmpty());
        assertTrue(stockTransferRepository.sumCompletedIncomingGroupedByItemAndWarehouse().isEmpty());

        // Populate movements and verify projection BigDecimal results
        createReceipt("REC-Q1", itemAId, wh1Id, "50.25");
        createIssue("ISS-Q1", itemAId, wh1Id, "10.10");
        createTransfer("TRF-Q1", itemAId, wh1Id, wh2Id, "15.05", TransferStatus.COMPLETED);
        createTransfer("TRF-Q2", itemAId, wh1Id, wh2Id, "5.00", TransferStatus.PENDING);

        List<ItemWarehouseQuantityProjection> receiptAgg = stockReceiptRepository.sumAllGroupedByItemAndWarehouse();
        List<ItemWarehouseQuantityProjection> issueAgg = stockIssueRepository.sumAllGroupedByItemAndWarehouse();
        List<ItemWarehouseQuantityProjection> outAgg = stockTransferRepository.sumCompletedOutgoingGroupedByItemAndWarehouse();
        List<ItemWarehouseQuantityProjection> inAgg = stockTransferRepository.sumCompletedIncomingGroupedByItemAndWarehouse();

        assertEquals(1, receiptAgg.size());
        assertNotNull(receiptAgg.get(0).getTotalQuantity());
        assertEquals(0, new BigDecimal("50.25").compareTo(receiptAgg.get(0).getTotalQuantity()));

        assertEquals(1, issueAgg.size());
        assertEquals(0, new BigDecimal("10.10").compareTo(issueAgg.get(0).getTotalQuantity()));

        assertEquals(1, outAgg.size());
        assertEquals(0, new BigDecimal("15.05").compareTo(outAgg.get(0).getTotalQuantity()));

        assertEquals(1, inAgg.size());
        assertEquals(0, new BigDecimal("15.05").compareTo(inAgg.get(0).getTotalQuantity()));
    }

    private Long createItem(String code, String name, String reorderLevel) {
        ItemRequest req = new ItemRequest();
        req.setItemCode(code);
        req.setItemName(name);
        req.setUnit("Units");
        req.setReorderLevel(new BigDecimal(reorderLevel));
        return itemService.createItem(req).getItemId();
    }

    private Long createWarehouse(String code, String name) {
        WarehouseRequest req = new WarehouseRequest();
        req.setWarehouseCode(code);
        req.setWarehouseName(name);
        return warehouseService.createWarehouse(req).getWarehouseId();
    }

    private void createReceipt(String number, Long itemId, Long warehouseId, String qty) {
        StockReceiptRequest req = new StockReceiptRequest();
        req.setReceiptNumber(number);
        req.setItemId(itemId);
        req.setWarehouseId(warehouseId);
        req.setReceiptDate(LocalDate.of(2026, 12, 20));
        req.setQuantity(new BigDecimal(qty));
        stockReceiptService.createReceipt(req);
    }

    private void createIssue(String number, Long itemId, Long warehouseId, String qty) {
        StockIssueRequest req = new StockIssueRequest();
        req.setIssueNumber(number);
        req.setItemId(itemId);
        req.setWarehouseId(warehouseId);
        req.setIssueDate(LocalDate.of(2026, 12, 20));
        req.setQuantity(new BigDecimal(qty));
        req.setIssuedTo("Operations");
        stockIssueService.createIssue(req);
    }

    private void createTransfer(
            String number, Long itemId, Long fromWhId, Long toWhId, String qty, TransferStatus status) {
        StockTransferRequest req = new StockTransferRequest();
        req.setTransferNumber(number);
        req.setItemId(itemId);
        req.setFromWarehouseId(fromWhId);
        req.setToWarehouseId(toWhId);
        req.setTransferDate(LocalDate.of(2026, 12, 20));
        req.setQuantity(new BigDecimal(qty));
        req.setStatus(status);
        stockTransferService.createTransfer(req);
    }
}
