import { DecimalPipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { AbstractControl, FormBuilder, FormsModule, ReactiveFormsModule, ValidationErrors, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ParsedApiError } from '../../core/models/api-error.model';
import { InventoryBalance } from '../../core/models/inventory-balance.model';
import { ItemResponse } from '../../core/models/item.model';
import { StockTransferRequest, StockTransferResponse, TransferStatus } from '../../core/models/stock-transfer.model';
import { WarehouseResponse } from '../../core/models/warehouse.model';
import { InventoryService } from '../../core/services/inventory.service';
import { ItemService } from '../../core/services/item.service';
import { StockTransferService } from '../../core/services/stock-transfer.service';
import { WarehouseService } from '../../core/services/warehouse.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { ConfirmationDialogComponent } from '../../shared/components/confirmation-dialog/confirmation-dialog.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { notBlankValidator, todayIsoDate, validDateValidator, decimalDigitsValidator } from '../../shared/utils/form-validation.util';

function distinctWarehousesValidator(group: AbstractControl): ValidationErrors | null {
  const fromId = group.get('fromWarehouseId')?.value;
  const toId = group.get('toWarehouseId')?.value;
  if (fromId !== null && fromId !== undefined && toId !== null && toId !== undefined && Number(fromId) === Number(toId)) {
    return { sameWarehouse: true };
  }
  return null;
}

@Component({
  selector: 'app-transfers',
  standalone: true,
  imports: [
    DecimalPipe,
    FormsModule,
    ReactiveFormsModule,
    AlertBannerComponent,
    ConfirmationDialogComponent,
    LoadingIndicatorComponent,
    StatusBadgeComponent
  ],
  templateUrl: './transfers.component.html'
})
export class TransfersComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder);
  private readonly transferService = inject(StockTransferService);
  private readonly itemService = inject(ItemService);
  private readonly warehouseService = inject(WarehouseService);
  private readonly inventoryService = inject(InventoryService);

  transfers: StockTransferResponse[] = [];
  statusFilter: TransferStatus | null = null;
  transferCount(status: TransferStatus): number { return this.transfers.filter(row => row.status === status).length; }
  items: ItemResponse[] = [];
  warehouses: WarehouseResponse[] = [];
  warehouseBalances: InventoryBalance[] = [];

  balanceWarehouseFilter: number | null = null;
  readonly statusOptions: TransferStatus[] = ['PENDING', 'COMPLETED', 'CANCELLED'];

  loading = false;
  balancesLoading = false;
  submitting = false;
  deleting = false;
  statusUpdating = false;

  successMessage: string | null = null;
  errorMessage: string | null = null;
  errorFieldMap: Record<string, string> = {};

  formModalOpen = false;
  editingTransfer: StockTransferResponse | null = null;
  viewingTransfer: StockTransferResponse | null = null;
  transferToDelete: StockTransferResponse | null = null;
  pendingStatusChange: { transfer: StockTransferResponse; nextStatus: TransferStatus } | null = null;

  readonly transferForm = this.fb.group(
    {
      transferNumber: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(50)]],
      itemId: [null as number | null, [Validators.required, Validators.min(1)]],
      fromWarehouseId: [null as number | null, [Validators.required, Validators.min(1)]],
      toWarehouseId: [null as number | null, [Validators.required, Validators.min(1)]],
      transferDate: [todayIsoDate(), [Validators.required, validDateValidator()]],
      quantity: [null as number | null, [Validators.required, Validators.min(0.01), decimalDigitsValidator()]],
      status: ['PENDING' as TransferStatus, [Validators.required]]
    },
    { validators: distinctWarehousesValidator }
  );

  searchTerm = '';
  get filteredTransfers(): StockTransferResponse[] {
    const term = this.searchTerm.trim().toLowerCase();
    return this.transfers.filter(record =>
      (!this.statusFilter || record.status === this.statusFilter) &&
      [record.transferNumber, record.itemCode, record.itemName, record.fromWarehouseName, record.toWarehouseName, record.status, record.transferDate].some(value => String(value ?? '').toLowerCase().includes(term)));
  }

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = null;

    forkJoin({
      transfers: this.transferService.getAll(),
      items: this.itemService.getAll(),
      warehouses: this.warehouseService.getAll(),
      balances: this.inventoryService.getBalances({ warehouseId: this.balanceWarehouseFilter })
    }).subscribe({
      next: ({ transfers, items, warehouses, balances }) => {
        this.transfers = transfers;
        this.items = items;
        this.warehouses = warehouses;
        this.warehouseBalances = balances;
        this.loading = false;
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.loading = false;
        this.cdr.markForCheck();
      }
    });
  }

  loadWarehouseBalances(): void {
    this.balancesLoading = true;
    this.inventoryService
      .getBalances({ warehouseId: this.balanceWarehouseFilter })
      .subscribe({
        next: (balances) => {
          this.warehouseBalances = balances;
          this.balancesLoading = false;
          this.cdr.markForCheck();
        },
        error: (err: ParsedApiError) => {
          this.errorMessage = err.message;
          this.balancesLoading = false;
          this.cdr.markForCheck();
        }
      });
  }

  openCreateModal(): void {
    this.editingTransfer = null;
    this.errorFieldMap = {};
    this.transferForm.reset({
      transferNumber: '',
      itemId: null,
      fromWarehouseId: null,
      toWarehouseId: null,
      transferDate: todayIsoDate(),
      quantity: null,
      status: 'PENDING'
    });
    this.errorMessage = null;
    this.transferForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  openEditModal(transfer: StockTransferResponse): void {
    this.editingTransfer = transfer;
    this.errorFieldMap = {};
    this.transferForm.reset({
      transferNumber: transfer.transferNumber,
      itemId: transfer.itemId,
      fromWarehouseId: transfer.fromWarehouseId,
      toWarehouseId: transfer.toWarehouseId,
      transferDate: transfer.transferDate,
      quantity: transfer.quantity,
      status: transfer.status
    });
    this.errorMessage = null;
    this.transferForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  closeFormModal(): void {
    if (!this.submitting) {
      this.formModalOpen = false;
      this.editingTransfer = null;
    }
  }

  confirmEditCancellation = false;

  saveTransfer(confirmed = false): void {
    if (this.submitting) return;
    if (this.transferForm.invalid) {
      this.transferForm.markAllAsTouched();
      return;
    }

    const raw = this.transferForm.getRawValue();
    if (this.editingTransfer && this.editingTransfer.status !== 'CANCELLED' && raw.status === 'CANCELLED' && !confirmed) {
      this.confirmEditCancellation = true;
      return;
    }
    this.confirmEditCancellation = false;
    const payload: StockTransferRequest = {
      transferNumber: (raw.transferNumber ?? '').trim(),
      itemId: Number(raw.itemId),
      fromWarehouseId: Number(raw.fromWarehouseId),
      toWarehouseId: Number(raw.toWarehouseId),
      transferDate: raw.transferDate ?? todayIsoDate(),
      quantity: Number(raw.quantity),
      status: (raw.status ?? 'PENDING') as TransferStatus
    };

    this.submitting = true;
    this.clearAlerts();

    const request$ = this.editingTransfer
      ? this.transferService.update(this.editingTransfer.transferId, payload)
      : this.transferService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting = false;
        this.formModalOpen = false;
        this.successMessage = this.editingTransfer
          ? `Transfer "${saved.transferNumber}" updated (${saved.status}).`
          : `Transfer "${saved.transferNumber}" created (${saved.status}).`;
        this.editingTransfer = null;
        this.refreshAfterChange();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.submitting = false;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  requestStatusChange(transfer: StockTransferResponse, nextStatus: TransferStatus): void {
    if (nextStatus === 'CANCELLED') {
      this.pendingStatusChange = { transfer, nextStatus };
      return;
    }
    this.executeStatusChange(transfer, nextStatus);
  }

  confirmStatusChange(): void {
    if (!this.pendingStatusChange) {
      return;
    }
    const { transfer, nextStatus } = this.pendingStatusChange;
    this.executeStatusChange(transfer, nextStatus);
  }

  private executeStatusChange(transfer: StockTransferResponse, nextStatus: TransferStatus): void {
    this.statusUpdating = true;
    this.clearAlerts();

    const payload: StockTransferRequest = {
      transferNumber: transfer.transferNumber,
      itemId: transfer.itemId,
      fromWarehouseId: transfer.fromWarehouseId,
      toWarehouseId: transfer.toWarehouseId,
      transferDate: transfer.transferDate,
      quantity: transfer.quantity,
      status: nextStatus
    };

    this.transferService.update(transfer.transferId, payload).subscribe({
      next: (updated) => {
        this.statusUpdating = false;
        this.pendingStatusChange = null;
        this.successMessage = `Transfer "${updated.transferNumber}" status changed to ${updated.status}.`;
        this.refreshAfterChange();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.statusUpdating = false;
        this.pendingStatusChange = null;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  requestDelete(transfer: StockTransferResponse): void {
    this.transferToDelete = transfer;
  }

  confirmDelete(): void {
    if (!this.transferToDelete) {
      return;
    }
    const target = this.transferToDelete;
    this.deleting = true;
    this.clearAlerts();

    this.transferService.delete(target.transferId).subscribe({
      next: () => {
        this.deleting = false;
        this.transferToDelete = null;
        this.successMessage = `Transfer "${target.transferNumber}" deleted successfully.`;
        this.refreshAfterChange();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.deleting = false;
        this.transferToDelete = null;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  get hasSameWarehouseError(): boolean {
    const fromCtrl = this.transferForm.get('fromWarehouseId');
    const toCtrl = this.transferForm.get('toWarehouseId');
    const touched = Boolean(fromCtrl?.touched || toCtrl?.touched);
    return Boolean((this.transferForm.errors?.['sameWarehouse'] && touched) || this.errorFieldMap['toWarehouseId']);
  }

  clearFieldError(controlName: string): void {
    if (this.errorFieldMap[controlName]) {
      const remaining = { ...this.errorFieldMap };
      delete remaining[controlName];
      this.errorFieldMap = remaining;
    }
  }

  hasError(controlName: string): boolean {
    if (controlName === 'toWarehouseId' && this.hasSameWarehouseError) {
      return true;
    }
    const control = this.transferForm.get(controlName);
    return Boolean((control && control.invalid && (control.dirty || control.touched)) || this.errorFieldMap[controlName]);
  }

  getErrorText(controlName: string): string {
    if (this.errorFieldMap[controlName]) {
      return this.errorFieldMap[controlName];
    }
    if (controlName === 'toWarehouseId' && this.transferForm.errors?.['sameWarehouse']) {
      return 'Source and destination warehouses must be different.';
    }
    const control = this.transferForm.get(controlName);
    if (!control || !control.errors) {
      return '';
    }
    if (control.errors['required'] || control.errors['whitespace']) {
      return 'This field is required.';
    }
    if (control.errors['minlength']) {
      return 'Enter at least one character.';
    }
    if (control.errors['date']) {
      return 'Enter a valid calendar date.';
    }
    if (control.errors['decimalDigits']) {
      return 'Use at most 10 whole digits and 2 decimal places.';
    }
    if (control.errors['maxlength']) {
      return `Maximum length is ${control.errors['maxlength'].requiredLength} characters.`;
    }
    if (control.errors['min']) {
      return controlName === 'quantity' ? 'Quantity must be at least 0.01.' : 'Select a valid record.';
    }
    return 'Invalid value.';
  }

  private refreshAfterChange(): void {
    forkJoin({
      transfers: this.transferService.getAll(),
      balances: this.inventoryService.getBalances({ warehouseId: this.balanceWarehouseFilter })
    }).subscribe({
      next: ({ transfers, balances }) => {
        this.transfers = transfers;
        this.warehouseBalances = balances;
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.errorMessage = err.message;
        this.cdr.markForCheck();
      }
    });
  }

  private clearAlerts(): void {
    this.successMessage = null;
    this.errorMessage = null;
    this.errorFieldMap = {};
  }
}
