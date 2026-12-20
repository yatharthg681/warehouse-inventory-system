import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { IssuesComponent } from './issues/issues.component';
import { ItemsComponent } from './items/items.component';
import { TransfersComponent } from './transfers/transfers.component';
import { ReceiptsComponent } from './receipts/receipts.component';
import { WarehousesComponent } from './warehouses/warehouses.component';

describe('Warehouse forms and API feedback', () => {
  beforeEach(() => TestBed.configureTestingModule({
    providers: [provideHttpClient(), provideHttpClientTesting()]
  }));

  function flushLists() {
    TestBed.inject(HttpTestingController).match(r => r.method === 'GET').forEach(r => r.flush([]));
  }

  for (const component of [ItemsComponent, WarehousesComponent, ReceiptsComponent, IssuesComponent, TransfersComponent]) {
    it(component.name + ' opens a required-field form with disabled submit', async () => {
      const fixture = TestBed.createComponent<{ openCreateModal(): void }>(component);
      fixture.detectChanges();
      flushLists();
      fixture.componentInstance.openCreateModal();
      fixture.detectChanges();
      const form = fixture.nativeElement.querySelector('form') as HTMLFormElement;
      expect(form.querySelectorAll('.invalid-feedback').length).toBeGreaterThan(0);
      expect((form.querySelector('[type=submit]') as HTMLButtonElement).disabled).toBe(true);
    });
  }

  it('shows an HTTP 400 stock error in the open issue form', async () => {
    const fixture = TestBed.createComponent(IssuesComponent);
    fixture.detectChanges();
    flushLists();
    const vm = fixture.componentInstance;
    vm.openCreateModal();
    vm.issueForm.patchValue({ issueNumber: 'ISS-1', itemId: 1, warehouseId: 1, quantity: 100, issuedTo: 'Dispatch' });
    vm.saveIssue();
    TestBed.inject(HttpTestingController).expectOne(r => r.method === 'POST').flush(
      { status: 400, message: 'Insufficient stock', fieldErrors: { quantity: 'Insufficient stock' } },
      { status: 400, statusText: 'Bad Request' }
    );
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.modal-dialog-custom .alert-danger').textContent).toContain('Insufficient stock');
  });

  it('shows HTTP 409 duplicate and delete conflict messages', async () => {
    const fixture = TestBed.createComponent(ItemsComponent);
    fixture.detectChanges();
    flushLists();
    const vm = fixture.componentInstance;
    vm.openCreateModal();
    vm.itemForm.patchValue({ itemCode: 'A', itemName: 'Tape', unit: 'Roll', reorderLevel: 1 });
    vm.saveItem();
    const http = TestBed.inject(HttpTestingController);
    http.expectOne(r => r.method === 'POST').flush(
      { status: 409, message: 'Duplicate item code', fieldErrors: {} },
      { status: 409, statusText: 'Conflict' }
    );
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.modal-dialog-custom .alert-danger').textContent).toContain('Duplicate item code');
    vm.closeFormModal();
    vm.requestDelete({itemId: 1, itemCode: 'A', itemName: 'Tape', unit: 'Roll', category: null, reorderLevel: 1, active: true});
    vm.confirmDelete();
    http.expectOne(r => r.method === 'DELETE').flush(
      { status: 409, message: 'Record is referenced', fieldErrors: {} },
      { status: 409, statusText: 'Conflict' }
    );
    await fixture.whenStable();
    expect(fixture.nativeElement.querySelector('.alert-danger').textContent).toContain('Record is referenced');
  });

  it('blocks transfers between the same warehouses', () => {
    const fixture = TestBed.createComponent(TransfersComponent);
    fixture.detectChanges();
    flushLists();
    const vm = fixture.componentInstance;
    vm.openCreateModal();
    vm.transferForm.patchValue({ transferNumber: 'TR-1', itemId: 1, fromWarehouseId: 1, toWarehouseId: 1, quantity: 1 });
    fixture.detectChanges();
    expect(vm.transferForm.invalid).toBe(true);
    expect(fixture.nativeElement.textContent).toContain('Source and destination warehouses must be different.');
    expect(fixture.nativeElement.querySelector('[type=submit]').disabled).toBe(true);
  });
});
