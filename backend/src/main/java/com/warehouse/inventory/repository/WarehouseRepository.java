package com.warehouse.inventory.repository;

import com.warehouse.inventory.entity.Warehouse;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WarehouseRepository extends JpaRepository<Warehouse, Long> {

    boolean existsByWarehouseCodeIgnoreCase(String warehouseCode);

    boolean existsByWarehouseCodeIgnoreCaseAndWarehouseIdNot(String warehouseCode, Long warehouseId);

    List<Warehouse> findAllByOrderByWarehouseCodeAsc();

    List<Warehouse> findByWarehouseCodeContainingIgnoreCaseOrWarehouseNameContainingIgnoreCaseOrderByWarehouseCodeAsc(
            String warehouseCode,
            String warehouseName);

    long countByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT w FROM Warehouse w WHERE w.warehouseId = :id")
    Optional<Warehouse> findByIdForUpdate(@Param("id") Long id);
}

