package com.warehouse.inventory.dto;

import java.math.BigDecimal;

public class InventoryBalanceDTO {

    private Long itemId;
    private String itemCode;
    private String itemName;
    private String unit;
    private BigDecimal reorderLevel;
    private Long warehouseId;
    private String warehouseName;
    private BigDecimal currentStock;
    private boolean lowStock;

    public InventoryBalanceDTO() {
    }

    public InventoryBalanceDTO(
            Long itemId,
            String itemCode,
            String itemName,
            String unit,
            BigDecimal reorderLevel,
            Long warehouseId,
            String warehouseName,
            BigDecimal currentStock,
            boolean lowStock) {
        this.itemId = itemId;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.reorderLevel = reorderLevel;
        this.warehouseId = warehouseId;
        this.warehouseName = warehouseName;
        this.currentStock = currentStock;
        this.lowStock = lowStock;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public String getItemCode() {
        return itemCode;
    }

    public void setItemCode(String itemCode) {
        this.itemCode = itemCode;
    }

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public String getUnit() {
        return unit;
    }

    public void setUnit(String unit) {
        this.unit = unit;
    }

    public BigDecimal getReorderLevel() {
        return reorderLevel;
    }

    public void setReorderLevel(BigDecimal reorderLevel) {
        this.reorderLevel = reorderLevel;
    }

    public Long getWarehouseId() {
        return warehouseId;
    }

    public void setWarehouseId(Long warehouseId) {
        this.warehouseId = warehouseId;
    }

    public String getWarehouseName() {
        return warehouseName;
    }

    public void setWarehouseName(String warehouseName) {
        this.warehouseName = warehouseName;
    }

    public BigDecimal getCurrentStock() {
        return currentStock;
    }

    public void setCurrentStock(BigDecimal currentStock) {
        this.currentStock = currentStock;
    }

    public boolean isLowStock() {
        return lowStock;
    }

    public void setLowStock(boolean lowStock) {
        this.lowStock = lowStock;
    }
}

