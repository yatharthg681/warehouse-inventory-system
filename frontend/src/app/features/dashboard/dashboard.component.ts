import { DecimalPipe } from '@angular/common';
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

  ngOnInit(): void {
    this.loadDashboard();
  }

  loadDashboard(): void {
    this.loading = true;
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
      items: this.itemService.getAll(),
      warehouses: this.warehouseService.getAll()
    }).subscribe({
      next: ({ summary, lowStockBalances, allBalances, items, warehouses }) => {
        this.summary = summary;
        this.lowStockBalances = lowStockBalances;
        this.filteredBalances = allBalances;
        this.items = items;
        this.warehouses = warehouses;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.errorMessage = err.message;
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
