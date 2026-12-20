package com.warehouse.inventory;

import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.dto.response.ItemResponse;
import com.warehouse.inventory.dto.response.StockIssueResponse;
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
class StockIssueServiceTest {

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
        itemReq.setItemCode("ITM-ISS-1");
        itemReq.setItemName("Copper Wire");
        itemReq.setUnit("Meters");
        itemReq.setReorderLevel(new BigDecimal("20.00"));
        ItemResponse item = itemService.createItem(itemReq);
        itemId = item.getItemId();

        WarehouseRequest whReq = new WarehouseRequest();
        whReq.setWarehouseCode("WH-ISS-1");
        whReq.setWarehouseName("Central Depot");
        WarehouseResponse warehouse = warehouseService.createWarehouse(whReq);
        warehouseId = warehouse.getWarehouseId();

        StockReceiptRequest receipt = new StockReceiptRequest();
        receipt.setReceiptNumber("REC-ISS-BASE");
        receipt.setItemId(itemId);
        receipt.setWarehouseId(warehouseId);
        receipt.setReceiptDate(LocalDate.of(2026, 12, 20));
        receipt.setQuantity(new BigDecimal("100.00"));
        stockReceiptService.createReceipt(receipt);
    }

    @Test
    void createIssue_decreasesStockBalance() {
        stockIssueService.createIssue(buildIssueRequest("ISS-001", "35.00"));

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("65.00").compareTo(balance));
    }

    @Test
    void createIssue_exceedingAvailableStock_isRejected() {
        StockIssueRequest overIssue = buildIssueRequest("ISS-002", "120.00");

        assertThrows(BusinessValidationException.class, () -> stockIssueService.createIssue(overIssue));

        BigDecimal balance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("100.00").compareTo(balance));
        assertEquals(0, stockIssueRepository.count());
    }

    @Test
    void updateIssue_reversesOldEffectBeforeValidatingNewQuantity() {
        StockIssueResponse issue = stockIssueService.createIssue(buildIssueRequest("ISS-003", "60.00"));

        // Available stock is now 40, but updating from 60 to 80 is valid because reversing 60 restores 100 first.
        StockIssueRequest validIncrease = buildIssueRequest("ISS-003", "80.00");
        stockIssueService.updateIssue(issue.getIssueId(), validIncrease);

        BigDecimal balanceAfterValid = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("20.00").compareTo(balanceAfterValid));

        // Updating to 105 exceeds the 100 total available and must be rejected without modifying the saved 80.
        StockIssueRequest invalidIncrease = buildIssueRequest("ISS-003", "105.00");
        assertThrows(BusinessValidationException.class,
                () -> stockIssueService.updateIssue(issue.getIssueId(), invalidIncrease));

        BigDecimal balanceAfterRejected = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("20.00").compareTo(balanceAfterRejected));
    }

    @Test
    void deleteIssue_restoresStockBalance() {
        StockIssueResponse issue = stockIssueService.createIssue(buildIssueRequest("ISS-004", "45.00"));
        assertEquals(0, new BigDecimal("55.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseId)));

        stockIssueService.deleteIssue(issue.getIssueId());

        BigDecimal restoredBalance = inventoryService.calculateStockBalance(itemId, warehouseId);
        assertEquals(0, new BigDecimal("100.00").compareTo(restoredBalance));
    }

    @Test
    void createIssue_withZeroOrNegativeQuantity_isRejected() {
        assertThrows(BusinessValidationException.class,
                () -> stockIssueService.createIssue(buildIssueRequest("ISS-ZERO", "0.00")));
        assertThrows(BusinessValidationException.class,
                () -> stockIssueService.createIssue(buildIssueRequest("ISS-NEG", "-5.00")));

        assertEquals(0, stockIssueRepository.count());
    }

    private StockIssueRequest buildIssueRequest(String number, String qty) {
        StockIssueRequest request = new StockIssueRequest();
        request.setIssueNumber(number);
        request.setItemId(itemId);
        request.setWarehouseId(warehouseId);
        request.setIssueDate(LocalDate.of(2026, 12, 20));
        request.setQuantity(new BigDecimal(qty));
        request.setIssuedTo("Production Floor");
        return request;
    }
}
