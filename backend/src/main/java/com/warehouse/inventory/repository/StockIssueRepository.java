package com.warehouse.inventory.repository;

import com.warehouse.inventory.entity.StockIssue;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public interface StockIssueRepository extends JpaRepository<StockIssue, Long> {

    boolean existsByIssueNumberIgnoreCase(String issueNumber);

    boolean existsByIssueNumberIgnoreCaseAndIssueIdNot(String issueNumber, Long issueId);

    boolean existsByItemItemId(Long itemId);

    boolean existsByWarehouseWarehouseId(Long warehouseId);

    @Query("SELECT i FROM StockIssue i JOIN FETCH i.item JOIN FETCH i.warehouse ORDER BY i.issueDate DESC, i.issueId DESC")
    List<StockIssue> findAllWithDetails();

    @Query("SELECT i FROM StockIssue i JOIN FETCH i.item JOIN FETCH i.warehouse ORDER BY i.issueDate DESC, i.issueId DESC")
    List<StockIssue> findRecentWithDetails(Pageable pageable);

    @Query("SELECT i FROM StockIssue i JOIN FETCH i.item JOIN FETCH i.warehouse WHERE i.issueId = :id")
    Optional<StockIssue> findByIdWithDetails(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM StockIssue i WHERE i.issueId = :id")
    Optional<StockIssue> findByIdForUpdate(@Param("id") Long id);

    @Query("SELECT COALESCE(SUM(i.quantity), 0) FROM StockIssue i WHERE i.item.itemId = :itemId AND i.warehouse.warehouseId = :warehouseId")
    BigDecimal sumQuantityByItemAndWarehouse(@Param("itemId") Long itemId, @Param("warehouseId") Long warehouseId);

    @Query("SELECT i.item.itemId AS itemId, i.warehouse.warehouseId AS warehouseId, COALESCE(SUM(i.quantity), 0) AS totalQuantity "
            + "FROM StockIssue i GROUP BY i.item.itemId, i.warehouse.warehouseId")
    List<ItemWarehouseQuantityProjection> sumAllGroupedByItemAndWarehouse();
}

