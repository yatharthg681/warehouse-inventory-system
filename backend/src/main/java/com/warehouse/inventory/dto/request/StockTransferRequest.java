package com.warehouse.inventory.dto.request;

import com.warehouse.inventory.entity.TransferStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class StockTransferRequest {

    @NotBlank(message = "Transfer number is required")
    @Size(max = 50, message = "Transfer number must not exceed 50 characters")
    private String transferNumber;

    @NotNull(message = "Item ID is required")
    @Positive(message = "Item ID must be positive")
    private Long itemId;

    @NotNull(message = "Source warehouse ID is required")
    @Positive(message = "Source warehouse ID must be positive")
    private Long fromWarehouseId;

    @NotNull(message = "Destination warehouse ID is required")
    @Positive(message = "Destination warehouse ID must be positive")
    private Long toWarehouseId;

    @NotNull(message = "Transfer date is required")
    private LocalDate transferDate;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.01", inclusive = true, message = "Quantity must be greater than zero")
    @Digits(integer = 10, fraction = 2, message = "Quantity can have at most 10 integer digits and 2 decimal places")
    private BigDecimal quantity;

    @NotNull(message = "Transfer status is required")
    private TransferStatus status;

    public StockTransferRequest() {
    }

    public String getTransferNumber() {
        return transferNumber;
    }

    public void setTransferNumber(String transferNumber) {
        this.transferNumber = transferNumber;
    }

    public Long getItemId() {
        return itemId;
    }

    public void setItemId(Long itemId) {
        this.itemId = itemId;
    }

    public Long getFromWarehouseId() {
        return fromWarehouseId;
    }

    public void setFromWarehouseId(Long fromWarehouseId) {
        this.fromWarehouseId = fromWarehouseId;
    }

    public Long getToWarehouseId() {
        return toWarehouseId;
    }

    public void setToWarehouseId(Long toWarehouseId) {
        this.toWarehouseId = toWarehouseId;
    }

    public LocalDate getTransferDate() {
        return transferDate;
    }

    public void setTransferDate(LocalDate transferDate) {
        this.transferDate = transferDate;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public void setQuantity(BigDecimal quantity) {
        this.quantity = quantity;
    }

    public TransferStatus getStatus() {
        return status;
    }

    public void setStatus(TransferStatus status) {
        this.status = status;
    }
}
