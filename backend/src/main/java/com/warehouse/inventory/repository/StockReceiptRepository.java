package com.warehouse.inventory.repository;

import com.warehouse.inventory.entity.StockReceipt;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface StockReceiptRepository extends JpaRepository<StockReceipt, Long> {

    boolean existsByReceiptNumberIgnoreCase(String receiptNumber);

    boolean existsByReceiptNumberIgnoreCaseAndReceiptIdNot(String receiptNumber, Long receiptId);

    boolean existsByItemItemId(Long itemId);

    boolean existsByWarehouseWarehouseId(Long warehouseId);

    @Query("SELECT r FROM StockReceipt r JOIN FETCH r.item JOIN FETCH r.warehouse ORDER BY r.receiptDate DESC, r.receiptId DESC")
    List<StockReceipt> findAllWithDetails();

    @Query("SELECT r FROM StockReceipt r JOIN FETCH r.item JOIN FETCH r.warehouse ORDER BY r.receiptDate DESC, r.receiptId DESC")
    List<StockReceipt> findRecentWithDetails(Pageable pageable);

    @Query("SELECT r FROM StockReceipt r JOIN FETCH r.item JOIN FETCH r.warehouse WHERE r.receiptId = :id")
    Optional<StockReceipt> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT r FROM StockReceipt r WHERE r.receiptId = :id")
    Optional<StockReceipt> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(r.quantity), 0) FROM StockReceipt r WHERE r.item.itemId = :itemId AND r.warehouse.warehouseId = :warehouseId")
    BigDecimal sumQuantityByItemAndWarehouse(@Param("itemId") Long itemId, @Param("warehouseId") Long warehouseId);

    @Query("SELECT r.item.itemId AS itemId, r.warehouse.warehouseId AS warehouseId, COALESCE(SUM(r.quantity), 0) AS totalQuantity "
            + "FROM StockReceipt r GROUP BY r.item.itemId, r.warehouse.warehouseId")
    List<ItemWarehouseQuantityProjection> sumAllGroupedByItemAndWarehouse();
}

