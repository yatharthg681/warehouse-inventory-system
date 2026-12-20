package com.warehouse.inventory;

import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.request.StockTransferRequest;
import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.entity.TransferStatus;
import com.warehouse.inventory.exception.BusinessValidationException;
import com.warehouse.inventory.exception.DuplicateResourceException;
import com.warehouse.inventory.exception.ResourceConflictException;
import com.warehouse.inventory.exception.ResourceNotFoundException;
import com.warehouse.inventory.repository.ItemRepository;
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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
class ExceptionAndValidationTest {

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

    private Long itemId;
    private Long warehouseAId;
    private Long warehouseBId;

    @BeforeEach
    void setUp() {
        stockTransferRepository.deleteAll();
        stockIssueRepository.deleteAll();
        stockReceiptRepository.deleteAll();
        itemRepository.deleteAll();
        warehouseRepository.deleteAll();

        ItemRequest itemReq = new ItemRequest();
        itemReq.setItemCode("ITM-EX-1");
        itemReq.setItemName("Aluminum Sheet");
        itemReq.setUnit("Sheets");
        itemReq.setReorderLevel(new BigDecimal("5.00"));
        itemId = itemService.createItem(itemReq).getItemId();

        WarehouseRequest whAReq = new WarehouseRequest();
        whAReq.setWarehouseCode("WH-EX-A");
        whAReq.setWarehouseName("Alpha Store");
        warehouseAId = warehouseService.createWarehouse(whAReq).getWarehouseId();

        WarehouseRequest whBReq = new WarehouseRequest();
        whBReq.setWarehouseCode("WH-EX-B");
        whBReq.setWarehouseName("Beta Store");
        warehouseBId = warehouseService.createWarehouse(whBReq).getWarehouseId();
    }

    @Test
    void nonexistentIds_throwResourceNotFoundException() {
        assertThrows(ResourceNotFoundException.class, () -> itemService.getItemById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> warehouseService.getWarehouseById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> stockReceiptService.getReceiptById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> stockIssueService.getIssueById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> stockTransferService.getTransferById(99999L));
        assertThrows(ResourceNotFoundException.class, () -> inventoryService.getBalances(99999L, null, false));
        assertThrows(ResourceNotFoundException.class, () -> inventoryService.getBalances(null, 99999L, false));
    }

    @Test
    void duplicateCodesAndNumbers_throwDuplicateResourceException() {
        ItemRequest dupItem = new ItemRequest();
        dupItem.setItemCode("itm-ex-1");
        dupItem.setItemName("Duplicate Item");
        dupItem.setUnit("Units");
        dupItem.setReorderLevel(BigDecimal.ZERO);
        assertThrows(DuplicateResourceException.class, () -> itemService.createItem(dupItem));

        WarehouseRequest dupWh = new WarehouseRequest();
        dupWh.setWarehouseCode("wh-ex-a");
        dupWh.setWarehouseName("Duplicate Warehouse");
        assertThrows(DuplicateResourceException.class, () -> warehouseService.createWarehouse(dupWh));

        StockReceiptRequest receipt = new StockReceiptRequest();
        receipt.setReceiptNumber("REC-DUP-1");
        receipt.setItemId(itemId);
        receipt.setWarehouseId(warehouseAId);
        receipt.setReceiptDate(LocalDate.of(2026, 12, 20));
        receipt.setQuantity(new BigDecimal("50.00"));
        stockReceiptService.createReceipt(receipt);
        assertThrows(DuplicateResourceException.class, () -> stockReceiptService.createReceipt(receipt));

        StockIssueRequest issue = new StockIssueRequest();
        issue.setIssueNumber("ISS-DUP-1");
        issue.setItemId(itemId);
        issue.setWarehouseId(warehouseAId);
        issue.setIssueDate(LocalDate.of(2026, 12, 20));
        issue.setQuantity(new BigDecimal("10.00"));
        issue.setIssuedTo("Team A");
        stockIssueService.createIssue(issue);
        assertThrows(DuplicateResourceException.class, () -> stockIssueService.createIssue(issue));

        StockTransferRequest transfer = new StockTransferRequest();
        transfer.setTransferNumber("TRF-DUP-1");
        transfer.setItemId(itemId);
        transfer.setFromWarehouseId(warehouseAId);
        transfer.setToWarehouseId(warehouseBId);
        transfer.setTransferDate(LocalDate.of(2026, 12, 20));
        transfer.setQuantity(new BigDecimal("10.00"));
        transfer.setStatus(TransferStatus.PENDING);
        stockTransferService.createTransfer(transfer);
        assertThrows(DuplicateResourceException.class, () -> stockTransferService.createTransfer(transfer));
    }

    @Test
    void deletingReferencedMasterRecords_throwsConflict_andInvalidMovementDoesNotPartiallyPersist() {
        StockReceiptRequest receipt = new StockReceiptRequest();
        receipt.setReceiptNumber("REC-TX-1");
        receipt.setItemId(itemId);
        receipt.setWarehouseId(warehouseAId);
        receipt.setReceiptDate(LocalDate.of(2026, 12, 20));
        receipt.setQuantity(new BigDecimal("20.00"));
        stockReceiptService.createReceipt(receipt);

        assertThrows(ResourceConflictException.class, () -> itemService.deleteItem(itemId));
        assertThrows(ResourceConflictException.class, () -> warehouseService.deleteWarehouse(warehouseAId));

        // Attempt invalid completed transfer exceeding stock; verify DB row count and stock balance remain intact.
        StockTransferRequest invalidTransfer = new StockTransferRequest();
        invalidTransfer.setTransferNumber("TRF-FAIL-1");
        invalidTransfer.setItemId(itemId);
        invalidTransfer.setFromWarehouseId(warehouseAId);
        invalidTransfer.setToWarehouseId(warehouseBId);
        invalidTransfer.setTransferDate(LocalDate.of(2026, 12, 20));
        invalidTransfer.setQuantity(new BigDecimal("50.00"));
        invalidTransfer.setStatus(TransferStatus.COMPLETED);

        assertThrows(BusinessValidationException.class, () -> stockTransferService.createTransfer(invalidTransfer));
        assertEquals(0, stockTransferRepository.count());
        assertEquals(0, new BigDecimal("20.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }
}
