import { DecimalPipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ParsedApiError } from '../../core/models/api-error.model';
import { ItemResponse } from '../../core/models/item.model';
import { StockReceiptRequest, StockReceiptResponse } from '../../core/models/stock-receipt.model';
import { WarehouseResponse } from '../../core/models/warehouse.model';
import { ItemService } from '../../core/services/item.service';
import { StockReceiptService } from '../../core/services/stock-receipt.service';
import { WarehouseService } from '../../core/services/warehouse.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { ConfirmationDialogComponent } from '../../shared/components/confirmation-dialog/confirmation-dialog.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { notBlankValidator, todayIsoDate, validDateValidator, decimalDigitsValidator } from '../../shared/utils/form-validation.util';

@Component({
  selector: 'app-receipts',
  standalone: true,
  imports: [
    DecimalPipe,
    FormsModule,
    ReactiveFormsModule,
    AlertBannerComponent,
    ConfirmationDialogComponent,
    LoadingIndicatorComponent
  ],
  templateUrl: './receipts.component.html'
})
export class ReceiptsComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder);
  private readonly receiptService = inject(StockReceiptService);
  private readonly itemService = inject(ItemService);
  private readonly warehouseService = inject(WarehouseService);

  receipts: StockReceiptResponse[] = [];
  get receiptLocationCount(): number { return new Set(this.receipts.map(row => row.warehouseId)).size; }
  items: ItemResponse[] = [];
  warehouses: WarehouseResponse[] = [];

  loading = false;
  submitting = false;
  deleting = false;

  successMessage: string | null = null;
  errorMessage: string | null = null;
  errorFieldMap: Record<string, string> = {};

  formModalOpen = false;
  editingReceipt: StockReceiptResponse | null = null;
  viewingReceipt: StockReceiptResponse | null = null;
  receiptToDelete: StockReceiptResponse | null = null;

  readonly receiptForm = this.fb.group({
    receiptNumber: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(50)]],
    itemId: [null as number | null, [Validators.required, Validators.min(1)]],
    warehouseId: [null as number | null, [Validators.required, Validators.min(1)]],
    receiptDate: [todayIsoDate(), [Validators.required, validDateValidator()]],
    quantity: [null as number | null, [Validators.required, Validators.min(0.01), decimalDigitsValidator()]],
    referenceNumber: ['', [Validators.maxLength(100)]],
    remarks: ['', [Validators.maxLength(500)]]
  });

  searchTerm = '';
  get filteredReceipts(): StockReceiptResponse[] {
    const term = this.searchTerm.trim().toLowerCase();
    return this.receipts.filter(record =>
      [record.receiptNumber, record.itemCode, record.itemName, record.warehouseName, record.referenceNumber, record.receiptDate].some(value => String(value ?? '').toLowerCase().includes(term)));
  }

  ngOnInit(): void {
    this.loadData();
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = null;

    forkJoin({
      receipts: this.receiptService.getAll(),
      items: this.itemService.getAll(),
      warehouses: this.warehouseService.getAll()
    }).subscribe({
      next: ({ receipts, items, warehouses }) => {
        this.receipts = receipts;
        this.items = items;
        this.warehouses = warehouses;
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

  openCreateModal(): void {
    this.editingReceipt = null;
    this.errorFieldMap = {};
    this.receiptForm.reset({
      receiptNumber: '',
      itemId: null,
      warehouseId: null,
      receiptDate: todayIsoDate(),
      quantity: null,
      referenceNumber: '',
      remarks: ''
    });
    this.errorMessage = null;
    this.receiptForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  openEditModal(receipt: StockReceiptResponse): void {
    this.editingReceipt = receipt;
    this.errorFieldMap = {};
    this.receiptForm.reset({
      receiptNumber: receipt.receiptNumber,
      itemId: receipt.itemId,
      warehouseId: receipt.warehouseId,
      receiptDate: receipt.receiptDate,
      quantity: receipt.quantity,
      referenceNumber: receipt.referenceNumber ?? '',
      remarks: receipt.remarks ?? ''
    });
    this.errorMessage = null;
    this.receiptForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  closeFormModal(): void {
    if (!this.submitting) {
      this.formModalOpen = false;
      this.editingReceipt = null;
    }
  }

  saveReceipt(): void {
    if (this.submitting) return;
    if (this.receiptForm.invalid) {
      this.receiptForm.markAllAsTouched();
      return;
    }

    const raw = this.receiptForm.getRawValue();
    const payload: StockReceiptRequest = {
      receiptNumber: (raw.receiptNumber ?? '').trim(),
      itemId: Number(raw.itemId),
      warehouseId: Number(raw.warehouseId),
      receiptDate: raw.receiptDate ?? todayIsoDate(),
      quantity: Number(raw.quantity),
      referenceNumber: raw.referenceNumber && raw.referenceNumber.trim().length > 0 ? raw.referenceNumber.trim() : null,
      remarks: raw.remarks && raw.remarks.trim().length > 0 ? raw.remarks.trim() : null
    };

    this.submitting = true;
    this.clearAlerts();

    const request$ = this.editingReceipt
      ? this.receiptService.update(this.editingReceipt.receiptId, payload)
      : this.receiptService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting = false;
        this.formModalOpen = false;
        this.successMessage = this.editingReceipt
          ? `Stock receipt "${saved.receiptNumber}" updated successfully.`
          : `Stock receipt "${saved.receiptNumber}" recorded successfully.`;
        this.editingReceipt = null;
        this.refreshReceipts();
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

  requestDelete(receipt: StockReceiptResponse): void {
    this.receiptToDelete = receipt;
  }

  confirmDelete(): void {
    if (!this.receiptToDelete) {
      return;
    }
    const target = this.receiptToDelete;
    this.deleting = true;
    this.clearAlerts();

    this.receiptService.delete(target.receiptId).subscribe({
      next: () => {
        this.deleting = false;
        this.receiptToDelete = null;
        this.successMessage = `Stock receipt "${target.receiptNumber}" deleted successfully.`;
        this.refreshReceipts();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.deleting = false;
        this.receiptToDelete = null;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  clearFieldError(controlName: string): void {
    if (this.errorFieldMap[controlName]) {
      const remaining = { ...this.errorFieldMap };
      delete remaining[controlName];
      this.errorFieldMap = remaining;
    }
  }

  hasError(controlName: string): boolean {
    const control = this.receiptForm.get(controlName);
    return Boolean((control && control.invalid && (control.dirty || control.touched)) || this.errorFieldMap[controlName]);
  }

  getErrorText(controlName: string): string {
    if (this.errorFieldMap[controlName]) {
      return this.errorFieldMap[controlName];
    }
    const control = this.receiptForm.get(controlName);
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

  private refreshReceipts(): void {
    this.receiptService.getAll().subscribe({
      next: (data) => {
        this.receipts = data;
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
