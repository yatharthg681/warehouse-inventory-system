package com.warehouse.inventory.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;

public class RecentMovementDTO {

    private String movementType;
    private String movementNumber;
    private LocalDate movementDate;
    private String itemCode;
    private String itemName;
    private String unit;
    private String warehouseSummary;
    private BigDecimal quantity;
    private String status;

    public RecentMovementDTO() {
    }

    public RecentMovementDTO(
            String movementType,
            String movementNumber,
            LocalDate movementDate,
            String itemCode,
            String itemName,
            String unit,
            String warehouseSummary,
            BigDecimal quantity,
            String status) {
        this.movementType = movementType;
        this.movementNumber = movementNumber;
        this.movementDate = movementDate;
        this.itemCode = itemCode;
        this.itemName = itemName;
        this.unit = unit;
        this.warehouseSummary = warehouseSummary;
        this.quantity = quantity;
        this.status = status;
    }

    public String getMovementType() {
        return movementType;
    }

    public void setMovementType(String movementType) {
        this.movementType = movementType;
    }

    public String getMovementNumber() {
        return movementNumber;
    }

    public void setMovementNumber(String movementNumber) {
        this.movementNumber = movementNumber;
    }

    public LocalDate getMovementDate() {
        return movementDate;
    }

    public void setMovementDate(LocalDate movementDate) {
        this.movementDate = movementDate;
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

    public String getWarehouseSummary() {
        return warehouseSummary;
    }

    public void setWarehouseSummary(String warehouseSummary) {
        this.warehouseSummary = warehouseSummary;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}

