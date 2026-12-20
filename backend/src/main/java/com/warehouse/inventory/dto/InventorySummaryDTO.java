package com.warehouse.inventory.dto;

import com.warehouse.inventory.dto.response.RecentMovementDTO;

import java.util.ArrayList;
import java.util.List;

public class InventorySummaryDTO {

    private long totalItems;
    private long activeItems;
    private long totalWarehouses;
    private long activeWarehouses;
    private long lowStockCount;
    private long totalReceipts;
    private long totalIssues;
    private long totalTransfers;
    private long pendingTransfers;
    private List<RecentMovementDTO> recentMovements = new ArrayList<>();

    public InventorySummaryDTO() {
    }

    public long getTotalItems() {
        return totalItems;
    }

    public void setTotalItems(long totalItems) {
        this.totalItems = totalItems;
    }

    public long getActiveItems() {
        return activeItems;
    }

    public void setActiveItems(long activeItems) {
        this.activeItems = activeItems;
    }

    public long getTotalWarehouses() {
        return totalWarehouses;
    }

    public void setTotalWarehouses(long totalWarehouses) {
        this.totalWarehouses = totalWarehouses;
    }

    public long getActiveWarehouses() {
        return activeWarehouses;
    }

    public void setActiveWarehouses(long activeWarehouses) {
        this.activeWarehouses = activeWarehouses;
    }

    public long getLowStockCount() {
        return lowStockCount;
    }

    public void setLowStockCount(long lowStockCount) {
        this.lowStockCount = lowStockCount;
    }

    public long getTotalReceipts() {
        return totalReceipts;
    }

    public void setTotalReceipts(long totalReceipts) {
        this.totalReceipts = totalReceipts;
    }

    public long getTotalIssues() {
        return totalIssues;
    }

    public void setTotalIssues(long totalIssues) {
        this.totalIssues = totalIssues;
    }

    public long getTotalTransfers() {
        return totalTransfers;
    }

    public void setTotalTransfers(long totalTransfers) {
        this.totalTransfers = totalTransfers;
    }

    public long getPendingTransfers() {
        return pendingTransfers;
    }

    public void setPendingTransfers(long pendingTransfers) {
        this.pendingTransfers = pendingTransfers;
    }

    public List<RecentMovementDTO> getRecentMovements() {
        return recentMovements;
    }

    public void setRecentMovements(List<RecentMovementDTO> recentMovements) {
        this.recentMovements = recentMovements;
    }
}

