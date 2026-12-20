package com.warehouse.inventory;

import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.dto.response.ItemResponse;
import com.warehouse.inventory.dto.response.StockReceiptResponse;
import com.warehouse.inventory.dto.response.WarehouseResponse;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.repository.ItemRepository;
import com.warehouse.inventory.repository.StockIssueRepository;
import com.warehouse.inventory.repository.StockReceiptRepository;
import com.warehouse.inventory.repository.StockTransferRepository;
import com.warehouse.inventory.repository.WarehouseRepository;
import com.warehouse.inventory.service.InventoryService;
import com.warehouse.inventory.service.ItemService;
import com.warehouse.inventory.service.StockIssueService;
import com.warehouse.inventory.service.StockReceiptService;
import com.warehouse.inventory.service.WarehouseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class StockReceiptServiceTest {

    @Autowired
    private ItemService itemService;

    @Autowired
    private WarehouseService warehouseService;

    @Autowired
    private StockReceiptService stockReceiptService;

    @Autowired
    private StockIssueService stockIssueService;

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

    private Long itemId;
    private Long warehouseId;

    @BeforeEach
    void setUp() {
        stockTransferRepository.deleteAll();
        stockIssueRepository.deleteAll();
        stockReceiptRepository.deleteAll();
        itemRepository.deleteAll();
        warehouseRepository.deleteAll();

        ItemRequest itemReq = new ItemRequest();
        itemReq.setItemCode("ITM-REC-1");
        itemReq.setItemName("Steel Bolt");
        itemReq.setUnit("Pieces");
        itemReq.setReorderLevel(new BigDecimal("10.00"));
        ItemResponse item = itemService.createItem(itemReq);
        itemId = item.getItemId();

        WarehouseRequest whReq = new WarehouseRequest();
        whReq.setWarehouseCode("WH-REC-1");
        whReq.setWarehouseName("Main Warehouse");
        WarehouseResponse warehouse = warehouseService.createWarehouse(whReq);
        warehouseId = warehouse.getWarehouseId();
    }

    @Test
    void createReceipt_increasesStockBalance() {
        StockReceiptResponse receipt = createReceipt("REC-001", "100.00");

        assertEquals(0, new BigDecimal("100.00").compareTo(receipt.getQuantity()));
        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("100.00").compareTo(balance));
    }

    @Test
    void updateReceipt_recalculatesStockBalanceCorrectly() {
        StockReceiptResponse created = createReceipt("REC-002", "100.00");

        StockReceiptRequest updateReq = buildReceiptRequest("REC-002", "145.50");
        stockReceiptService.updateReceipt(created.getReceiptId(), updateReq);

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("145.50").compareTo(balance));
    }

    @Test
    void deleteReceipt_restoresCalculatedBalance() {
        createReceipt("REC-003A", "60.00");
        StockReceiptResponse second = createReceipt("REC-003B", "40.00");

        stockReceiptService.deleteReceipt(second.getReceiptId());

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("60.00").compareTo(balance));
    }

    @Test
    void updateReceipt_reducingBelowIssuedQuantity_isRejected() {
        StockReceiptResponse receipt = createReceipt("REC-004", "100.00");
        createIssue("ISS-004", "70.00");

        StockReceiptRequest reduceReq = buildReceiptRequest("REC-004", "50.00");

        assertThrows(BusinessValidationException.class,
                () -> stockReceiptService.updateReceipt(receipt.getReceiptId(), reduceReq));

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("30.00").compareTo(balance));
    }

    @Test
    void deleteReceipt_thatWouldMakeStockNegative_isRejected() {
        StockReceiptResponse receipt = createReceipt("REC-005", "80.00");
        createIssue("ISS-005", "25.00");

        assertThrows(BusinessValidationException.class,
                () -> stockReceiptService.deleteReceipt(receipt.getReceiptId()));

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("55.00").compareTo(balance));
    }

    private StockReceiptResponse createReceipt(String number, String qty) {
        return stockReceiptService.createReceipt(buildReceiptRequest(number, qty));
    }

    private StockReceiptRequest buildReceiptRequest(String number, String qty) {
        StockReceiptRequest request = new StockReceiptRequest();
        request.setReceiptNumber(number);
        request.setItemId(itemId);
        request.setWarehouseId(warehouseId);
        request.setReceiptDate(LocalDate.of(2026, 12, 20));
        request.setQuantity(new BigDecimal(qty));
        return request;
    }

    private void createIssue(String number, String qty) {
        StockIssueRequest request = new StockIssueRequest();
        request.setIssueNumber(number);
        request.setItemId(itemId);
        request.setWarehouseId(warehouseId);
        request.setIssueDate(LocalDate.of(2026, 12, 20));
        request.setQuantity(new BigDecimal(qty));
        request.setIssuedTo("Assembly Line");
        stockIssueService.createIssue(request);
    }
}
