import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { DashboardComponent } from './dashboard.component';
import { InventoryBalance } from '../../core/models/inventory-balance.model';

describe('Executive dashboard', () => {
  beforeEach(() => TestBed.configureTestingModule({
    providers: [provideRouter([]), provideHttpClient(), provideHttpClientTesting()]
  }));

  it('calculates movement totals and proportional bars from API records, not constants', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    const vm = fixture.componentInstance;
    vm.summary = { totalItems: 4, activeItems: 3, totalWarehouses: 2, activeWarehouses: 2,
      lowStockCount: 2, totalReceipts: 8, totalIssues: 4, totalTransfers: 2,
      pendingTransfers: 1, recentMovements: [] };
    expect(vm.movementTotal).toBe(14);
    expect(vm.movementBreakdown.map(x => x.width)).toEqual([100, 50, 25]);
  });

  it('sorts reorder items by stock relative to threshold', () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    const vm = fixture.componentInstance;
    const entry: InventoryBalance = { itemId: 1, itemCode: 'A', itemName: 'A', unit: 'pcs', reorderLevel: 10, currentStock: 9,
      warehouseId: 1, warehouseName: 'W', lowStock: true };
    vm.lowStockBalances = [entry, { ...entry, itemId: 2, currentStock: 2 }];
    expect(vm.priorityBalances.map(b => b.itemId)).toEqual([2, 1]);
    expect(vm.lowStockBalances.map(b => b.itemId)).toEqual([1, 2]);
  });

  it('computes stock health and location counts from the unfiltered balances', () => {
    const vm = TestBed.createComponent(DashboardComponent).componentInstance;
    const row: InventoryBalance = { itemId: 1, itemCode: 'A', itemName: 'A', unit: 'pcs', reorderLevel: 10, currentStock: 11,
      warehouseId: 1, warehouseName: 'Central', lowStock: false };
    vm.allBalances = [row, { ...row, itemId: 2, currentStock: 3, lowStock: true }, { ...row, warehouseId: 2 }];
    vm.warehouses = [{ warehouseId: 1, warehouseCode: 'W1', warehouseName: 'Central', active: true, address: null, city: null, contactPerson: null }];
    expect(vm.healthPercent).toBe(67);
    expect(vm.healthyBalanceCount).toBe(2);
    expect(vm.warehouseOverview[0].low).toBe(1);
    expect(vm.warehouseOverview[0].healthy).toBe(1);
  });

  it('renders a retry state when the API is unavailable', async () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    http.match(r => r.method === 'GET')[0].flush(null, { status: 503, statusText: 'Unavailable' });
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Connect your inventory server');
    expect(fixture.componentInstance.dashboardFailed).toBe(true);
  });

  it('renders a loaded dashboard with real API summary and handles an empty catalogue', async () => {
    const fixture = TestBed.createComponent(DashboardComponent);
    fixture.detectChanges();
    const http = TestBed.inject(HttpTestingController);
    for (const request of http.match(r => r.method === 'GET')) {
      request.flush(request.request.url.endsWith('/summary') ?
        { totalItems: 0, activeItems: 0, totalWarehouses: 0, activeWarehouses: 0, lowStockCount: 0,
          totalReceipts: 0, totalIssues: 0, totalTransfers: 0, pendingTransfers: 0, recentMovements: [] } : []);
    }
    await fixture.whenStable();
    expect(fixture.nativeElement.textContent).toContain('Stock movement');
    expect(fixture.nativeElement.textContent).toContain('No reorder alerts');
    expect(fixture.componentInstance.loading).toBe(false);
    expect(fixture.componentInstance.movementBreakdown.map(b => b.width)).toEqual([0, 0, 0]);
    http.verify();
  });
});
