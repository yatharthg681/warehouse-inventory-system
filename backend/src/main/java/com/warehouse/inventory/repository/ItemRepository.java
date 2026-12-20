package com.warehouse.inventory.repository;

import com.warehouse.inventory.entity.Item;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItemRepository extends JpaRepository<Item, Long> {

    boolean existsByItemCodeIgnoreCase(String itemCode);

    boolean existsByItemCodeIgnoreCaseAndItemIdNot(String itemCode, Long itemId);

    List<Item> findAllByOrderByItemCodeAsc();

    List<Item> findByItemCodeContainingIgnoreCaseOrItemNameContainingIgnoreCaseOrderByItemCodeAsc(
            String itemCode,
            String itemName);

    long countByActiveTrue();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.itemId = :id")
    Optional<Item> findByIdForUpdate(@Param("id") Long id);
}

