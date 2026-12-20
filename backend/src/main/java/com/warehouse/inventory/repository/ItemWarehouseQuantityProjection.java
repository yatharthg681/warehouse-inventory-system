package com.warehouse.inventory.repository;

import java.math.BigDecimal;

public interface ItemWarehouseQuantityProjection {

    Long getItemId();

    Long getWarehouseId();

    BigDecimal getTotalQuantity();
}

