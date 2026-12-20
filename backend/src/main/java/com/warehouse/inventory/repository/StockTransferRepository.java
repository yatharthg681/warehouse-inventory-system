package com.warehouse.inventory.repository;

import com.warehouse.inventory.entity.StockTransfer;
import com.warehouse.inventory.entity.TransferStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface StockTransferRepository extends JpaRepository<StockTransfer, Long> {

    boolean existsByTransferNumberIgnoreCase(String transferNumber);

    boolean existsByTransferNumberIgnoreCaseAndTransferIdNot(String transferNumber, Long transferId);

    boolean existsByItemItemId(Long itemId);

    boolean existsByFromWarehouseWarehouseIdOrToWarehouseWarehouseId(Long fromWarehouseId, Long toWarehouseId);

    long countByStatus(TransferStatus status);

    @Query("SELECT t FROM StockTransfer t JOIN FETCH t.item JOIN FETCH t.fromWarehouse JOIN FETCH t.toWarehouse "
            + "ORDER BY t.transferDate DESC, t.transferId DESC")
    List<StockTransfer> findAllWithDetails();

    @Query("SELECT t FROM StockTransfer t JOIN FETCH t.item JOIN FETCH t.fromWarehouse JOIN FETCH t.toWarehouse "
            + "ORDER BY t.transferDate DESC, t.transferId DESC")
    List<StockTransfer> findRecentWithDetails(Pageable pageable);

    @Query("SELECT t FROM StockTransfer t JOIN FETCH t.item JOIN FETCH t.fromWarehouse JOIN FETCH t.toWarehouse "
            + "WHERE t.transferId = :id")
    Optional<StockTransfer> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT t FROM StockTransfer t WHERE t.transferId = :id")
    Optional<StockTransfer> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(t.quantity), 0) FROM StockTransfer t "
            + "WHERE t.item.itemId = :itemId AND t.fromWarehouse.warehouseId = :warehouseId "
            + "AND t.status = com.warehouse.inventory.entity.TransferStatus.COMPLETED")
    BigDecimal sumCompletedOutgoingByItemAndWarehouse(@Param("itemId") Long itemId, @Param("warehouseId") Long warehouseId);

    @Query("SELECT COALESCE(SUM(t.quantity), 0) FROM StockTransfer t "
            + "WHERE t.item.itemId = :itemId AND t.toWarehouse.warehouseId = :warehouseId "
            + "AND t.status = com.warehouse.inventory.entity.TransferStatus.COMPLETED")
    BigDecimal sumCompletedIncomingByItemAndWarehouse(@Param("itemId") Long itemId, @Param("warehouseId") Long warehouseId);

    @Query("SELECT t.item.itemId AS itemId, t.fromWarehouse.warehouseId AS warehouseId, COALESCE(SUM(t.quantity), 0) AS totalQuantity "
            + "FROM StockTransfer t WHERE t.status = com.warehouse.inventory.entity.TransferStatus.COMPLETED "
            + "GROUP BY t.item.itemId, t.fromWarehouse.warehouseId")
    List<ItemWarehouseQuantityProjection> sumCompletedOutgoingGroupedByItemAndWarehouse();

    @Query("SELECT t.item.itemId AS itemId, t.toWarehouse.warehouseId AS warehouseId, COALESCE(SUM(t.quantity), 0) AS totalQuantity "
            + "FROM StockTransfer t WHERE t.status = com.warehouse.inventory.entity.TransferStatus.COMPLETED "
            + "GROUP BY t.item.itemId, t.toWarehouse.warehouseId")
    List<ItemWarehouseQuantityProjection> sumCompletedIncomingGroupedByItemAndWarehouse();
}

