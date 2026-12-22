import { DatePipe, DecimalPipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ParsedApiError } from '../../core/models/api-error.model';
import { InventoryBalance } from '../../core/models/inventory-balance.model';
import { InventorySummary } from '../../core/models/inventory-summary.model';
import { ItemResponse } from '../../core/models/item.model';
import { WarehouseResponse } from '../../core/models/warehouse.model';
import { InventoryService } from '../../core/services/inventory.service';
import { ItemService } from '../../core/services/item.service';
import { WarehouseService } from '../../core/services/warehouse.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';

@Component({
  selector: 'app-dashboard',
  standalone: true,
  imports: [
    DecimalPipe,
    DatePipe,
    FormsModule,
    RouterLink,
    AlertBannerComponent,
    LoadingIndicatorComponent,
    StatusBadgeComponent
  ],
  templateUrl: './dashboard.component.html'
})
export class DashboardComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly inventoryService = inject(InventoryService);
  private readonly itemService = inject(ItemService);
  private readonly warehouseService = inject(WarehouseService);

  summary: InventorySummary | null = null;
  lastSynced: Date | null = null;
  dashboardFailed = false;
  allBalances: InventoryBalance[] = [];

  get healthyBalanceCount(): number {
    return this.allBalances.filter(row => !row.lowStock).length;
  }

  get healthPercent(): number {
    return this.allBalances.length ? Math.round(this.healthyBalanceCount / this.allBalances.length * 100) : 0;
  }

  get warehouseOverview() {
    return this.warehouses.map(wh => {
      const rows = this.allBalances.filter(row => row.warehouseId === wh.warehouseId);
      const low = rows.filter(row => row.lowStock).length;
      return { ...wh, count: rows.length, low, healthy: rows.length - low };
    }).sort((a, b) => b.low - a.low || a.warehouseName.localeCompare(b.warehouseName));
  }

  get movementRing(): string {
    if (!this.summary || !this.movementTotal) return 'var(--wi-chart-empty)';
    const receipt = this.summary.totalReceipts / this.movementTotal * 100;
    const issue = receipt + this.summary.totalIssues / this.movementTotal * 100;
    return 'conic-gradient(var(--wi-receipt) 0% ' + receipt + '%, var(--wi-issue) ' + receipt + '% ' + issue + '%, var(--wi-transfer) ' + issue + '% 100%)';
  }

  viewWarehouse(id: number): void {
    this.selectedWarehouseId = id;
    this.selectedItemId = null;
    this.lowStockOnlyFilter = false;
    this.applyBalanceFilters();
    document.getElementById('stock-balances')?.scrollIntoView({ block: 'start', behavior: 'auto' });
  }

  viewAllAlerts(): void {
    document.getElementById('low-stock-details')?.scrollIntoView({ block: 'start', behavior: 'auto' });
  }
  lowStockBalances: InventoryBalance[] = [];
  filteredBalances: InventoryBalance[] = [];
  items: ItemResponse[] = [];
  warehouses: WarehouseResponse[] = [];

  selectedWarehouseId: number | null = null;
  selectedItemId: number | null = null;
  lowStockOnlyFilter = false;

  private balanceRequestId = 0;
  loading = false;
  balancesLoading = false;
  errorMessage: string | null = null;

  get movementTotal(): number {
    return this.summary ? this.summary.totalReceipts + this.summary.totalIssues + this.summary.totalTransfers : 0;
  }

  get movementBreakdown() {
    if (!this.summary) return [];
    const counts = [
      { label: 'Receipts', value: this.summary.totalReceipts, tone: 'inbound', path: '/receipts' },
      { label: 'Issues', value: this.summary.totalIssues, tone: 'outbound', path: '/issues' },
      { label: 'Transfers', value: this.summary.totalTransfers, tone: 'transfer', path: '/transfers' }
    ];
    const largest = Math.max(1, ...counts.map(row => row.value));
    return counts.map(row => ({ ...row, width: 100 * row.value / largest }));
  }

  get priorityBalances(): InventoryBalance[] {
    return [...this.lowStockBalances].sort((a, b) =>
      (a.reorderLevel > 0 ? a.currentStock / a.reorderLevel : 1) -
      (b.reorderLevel > 0 ? b.currentStock / b.reorderLevel : 1)).slice(0, 4);
  }

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.loading = true;
    this.dashboardFailed = false;
    this.balanceRequestId++;
    this.balancesLoading = false;
    this.errorMessage = null;

    forkJoin({
      summary: this.inventoryService.getSummary(),
      lowStockBalances: this.inventoryService.getBalances({ lowStockOnly: true }),
      allBalances: this.inventoryService.getBalances({
        warehouseId: this.selectedWarehouseId,
        itemId: this.selectedItemId,
        lowStockOnly: this.lowStockOnlyFilter
      }),
      networkBalances: this.inventoryService.getBalances({}),
      items: this.itemService.getAll(),
      warehouses: this.warehouseService.getAll()
    }).subscribe({
      next: ({ summary, lowStockBalances, allBalances, networkBalances, items, warehouses }) => {
        this.summary = summary;
        this.allBalances = networkBalances;
        this.lastSynced = new Date();
        this.lowStockBalances = lowStockBalances;
        this.filteredBalances = allBalances;
        this.items = items;
        this.warehouses = warehouses;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.errorMessage = err.message;
        this.dashboardFailed = true;
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  applyBalanceFilters(): void {
    const requestId = ++this.balanceRequestId;
    this.balancesLoading = true;
    this.errorMessage = null;

    this.inventoryService
      .getBalances({
        warehouseId: this.selectedWarehouseId,
        itemId: this.selectedItemId,
        lowStockOnly: this.lowStockOnlyFilter
      })
      .subscribe({
        next: (balances) => {
          if (requestId !== this.balanceRequestId) return;
          this.filteredBalances = balances;
          this.balancesLoading = false;
          this.cdr.markForCheck();
        },
        error: (err: ParsedApiError) => {
          if (requestId !== this.balanceRequestId) return;
          this.errorMessage = err.message;
          this.balancesLoading = false;
          this.cdr.markForCheck();
        }
      });
  }

  resetBalanceFilters(): void {
    this.selectedWarehouseId = null;
    this.selectedItemId = null;
    this.lowStockOnlyFilter = false;
    this.applyBalanceFilters();
  }
}
