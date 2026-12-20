package com.warehouse.inventory;

import com.warehouse.inventory.dto.request.ItemRequest;
import com.warehouse.inventory.dto.request.StockIssueRequest;
import com.warehouse.inventory.dto.request.StockReceiptRequest;
import com.warehouse.inventory.dto.request.StockTransferRequest;
import com.warehouse.inventory.dto.request.WarehouseRequest;
import com.warehouse.inventory.dto.response.ItemResponse;
import com.warehouse.inventory.dto.response.StockTransferResponse;
import com.warehouse.inventory.dto.response.WarehouseResponse;
import com.warehouse.inventory.entity.TransferStatus;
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
class StockTransferServiceTest {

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
        itemReq.setItemCode("ITM-TRF-1");
        itemReq.setItemName("Packing Box");
        itemReq.setUnit("Boxes");
        itemReq.setReorderLevel(new BigDecimal("15.00"));
        ItemResponse item = itemService.createItem(itemReq);
        itemId = item.getItemId();

        WarehouseRequest whAReq = new WarehouseRequest();
        whAReq.setWarehouseCode("WH-A");
        whAReq.setWarehouseName("Warehouse A");
        WarehouseResponse whA = warehouseService.createWarehouse(whAReq);
        warehouseAId = whA.getWarehouseId();

        WarehouseRequest whBReq = new WarehouseRequest();
        whBReq.setWarehouseCode("WH-B");
        whBReq.setWarehouseName("Warehouse B");
        WarehouseResponse whB = warehouseService.createWarehouse(whBReq);
        warehouseBId = whB.getWarehouseId();

        StockReceiptRequest receipt = new StockReceiptRequest();
        receipt.setReceiptNumber("REC-TRF-BASE");
        receipt.setItemId(itemId);
        receipt.setWarehouseId(warehouseAId);
        receipt.setReceiptDate(LocalDate.of(2026, 12, 20));
        receipt.setQuantity(new BigDecimal("100.00"));
        stockReceiptService.createReceipt(receipt);
    }

    @Test
    void createPendingTransfer_doesNotChangeStock() {
        stockTransferService.createTransfer(buildTransferRequest("TRF-001", "40.00", TransferStatus.PENDING));

        assertEquals(0, new BigDecimal("100.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void createCompletedTransfer_movesStockBetweenWarehouses() {
        stockTransferService.createTransfer(buildTransferRequest("TRF-002", "30.00", TransferStatus.COMPLETED));

        assertEquals(0, new BigDecimal("70.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, new BigDecimal("30.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void cancelCompletedTransfer_reversesStockEffect_andBlocksWhenDestinationWouldGoNegative() {
        StockTransferResponse transfer = stockTransferService.createTransfer(
                buildTransferRequest("TRF-003", "50.00", TransferStatus.COMPLETED));

        // Cancelling while Warehouse B still holds 50 reverses both warehouses cleanly.
        stockTransferService.updateTransfer(transfer.getTransferId(),
                buildTransferRequest("TRF-003", "50.00", TransferStatus.CANCELLED));

        assertEquals(0, new BigDecimal("100.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));

        // Re-complete transfer, then issue 20 from Warehouse B so reversing 50 would leave -20 in B.
        stockTransferService.updateTransfer(transfer.getTransferId(),
                buildTransferRequest("TRF-003", "50.00", TransferStatus.COMPLETED));

        StockIssueRequest issueFromB = new StockIssueRequest();
        issueFromB.setIssueNumber("ISS-TRF-B");
        issueFromB.setItemId(itemId);
        issueFromB.setWarehouseId(warehouseBId);
        issueFromB.setIssueDate(LocalDate.of(2026, 12, 20));
        issueFromB.setQuantity(new BigDecimal("20.00"));
        issueFromB.setIssuedTo("Dispatch");
        stockIssueService.createIssue(issueFromB);

        assertThrows(BusinessValidationException.class, () -> stockTransferService.updateTransfer(
                transfer.getTransferId(),
                buildTransferRequest("TRF-003", "50.00", TransferStatus.CANCELLED)));

        assertEquals(0, new BigDecimal("50.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, new BigDecimal("30.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void cancelPendingTransfer_hasNoStockEffect() {
        StockTransferResponse pending = stockTransferService.createTransfer(
                buildTransferRequest("TRF-004", "40.00", TransferStatus.PENDING));

        stockTransferService.updateTransfer(pending.getTransferId(),
                buildTransferRequest("TRF-004", "40.00", TransferStatus.CANCELLED));

        assertEquals(0, new BigDecimal("100.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void editCompletedTransfer_recalculatesBothWarehouseBalances() {
        StockTransferResponse transfer = stockTransferService.createTransfer(
                buildTransferRequest("TRF-005", "30.00", TransferStatus.COMPLETED));

        stockTransferService.updateTransfer(transfer.getTransferId(),
                buildTransferRequest("TRF-005", "45.00", TransferStatus.COMPLETED));

        assertEquals(0, new BigDecimal("55.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, new BigDecimal("45.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void deleteCompletedTransfer_reversesStockEffect() {
        StockTransferResponse transfer = stockTransferService.createTransfer(
                buildTransferRequest("TRF-006", "25.00", TransferStatus.COMPLETED));

        stockTransferService.deleteTransfer(transfer.getTransferId());

        assertEquals(0, new BigDecimal("100.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    @Test
    void createTransfer_sameSourceAndDestinationWarehouse_isRejected() {
        StockTransferRequest sameWh = new StockTransferRequest();
        sameWh.setTransferNumber("TRF-SAME");
        sameWh.setItemId(itemId);
        sameWh.setFromWarehouseId(warehouseAId);
        sameWh.setToWarehouseId(warehouseAId);
        sameWh.setTransferDate(LocalDate.of(2026, 12, 20));
        sameWh.setQuantity(new BigDecimal("10.00"));
        sameWh.setStatus(TransferStatus.COMPLETED);

        assertThrows(BusinessValidationException.class, () -> stockTransferService.createTransfer(sameWh));
        assertEquals(0, stockTransferRepository.count());
    }

    @Test
    void createCompletedTransfer_exceedingSourceStock_isRejected() {
        StockTransferRequest overTransfer = buildTransferRequest("TRF-OVER", "150.00", TransferStatus.COMPLETED);

        assertThrows(BusinessValidationException.class, () -> stockTransferService.createTransfer(overTransfer));
        assertEquals(0, new BigDecimal("100.00").compareTo(inventoryService.calculateStockBalance(itemId, warehouseAId)));
        assertEquals(0, BigDecimal.ZERO.compareTo(inventoryService.calculateStockBalance(itemId, warehouseBId)));
    }

    private StockTransferRequest buildTransferRequest(String number, String qty, TransferStatus status) {
        StockTransferRequest request = new StockTransferRequest();
        request.setTransferNumber(number);
        request.setItemId(itemId);
        request.setFromWarehouseId(warehouseAId);
        request.setToWarehouseId(warehouseBId);
        request.setTransferDate(LocalDate.of(2026, 12, 20));
        request.setQuantity(new BigDecimal(qty));
        request.setStatus(status);
        return request;
    }
}
