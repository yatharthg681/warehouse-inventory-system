import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ParsedApiError } from '../../core/models/api-error.model';
import { WarehouseRequest, WarehouseResponse } from '../../core/models/warehouse.model';
import { WarehouseService } from '../../core/services/warehouse.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { ConfirmationDialogComponent } from '../../shared/components/confirmation-dialog/confirmation-dialog.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { notBlankValidator } from '../../shared/utils/form-validation.util';

@Component({
  selector: 'app-warehouses',
  standalone: true,
  imports: [
    FormsModule,
    ReactiveFormsModule,
    AlertBannerComponent,
    ConfirmationDialogComponent,
    LoadingIndicatorComponent,
    StatusBadgeComponent
  ],
  templateUrl: './warehouses.component.html'
})
export class WarehousesComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder);
  private readonly warehouseService = inject(WarehouseService);

  warehouses: WarehouseResponse[] = [];
  get activeCount(): number { return this.warehouses.filter(wh => wh.active).length; }
  get inactiveCount(): number { return this.warehouses.length - this.activeCount; }
  searchTerm = '';
  loading = false;
  submitting = false;

  successMessage: string | null = null;
  errorMessage: string | null = null;
  errorFieldMap: Record<string, string> = {};

  formModalOpen = false;
  editingWarehouse: WarehouseResponse | null = null;
  viewingWarehouse: WarehouseResponse | null = null;
  warehouseToDelete: WarehouseResponse | null = null;
  deleting = false;

  readonly warehouseForm = this.fb.group({
    warehouseCode: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(50)]],
    warehouseName: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(150)]],
    address: ['', [Validators.maxLength(255)]],
    city: ['', [Validators.maxLength(100)]],
    contactPerson: ['', [Validators.maxLength(100)]],
    active: [true]
  });

  ngOnInit(): void {
    this.loadWarehouses();
  }

  loadWarehouses(): void {
    this.loading = true;
    this.errorMessage = null;

    this.warehouseService.getAll(this.searchTerm).subscribe({
      next: (data) => {
        this.warehouses = data;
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

  clearSearch(): void {
    this.searchTerm = '';
    this.loadWarehouses();
  }

  openCreateModal(): void {
    this.editingWarehouse = null;
    this.errorFieldMap = {};
    this.warehouseForm.reset({
      warehouseCode: '',
      warehouseName: '',
      address: '',
      city: '',
      contactPerson: '',
      active: true
    });
    this.errorMessage = null;
    this.warehouseForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  openEditModal(warehouse: WarehouseResponse): void {
    this.editingWarehouse = warehouse;
    this.errorFieldMap = {};
    this.warehouseForm.reset({
      warehouseCode: warehouse.warehouseCode,
      warehouseName: warehouse.warehouseName,
      address: warehouse.address ?? '',
      city: warehouse.city ?? '',
      contactPerson: warehouse.contactPerson ?? '',
      active: warehouse.active
    });
    this.errorMessage = null;
    this.warehouseForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  closeFormModal(): void {
    if (!this.submitting) {
      this.formModalOpen = false;
      this.editingWarehouse = null;
    }
  }

  confirmEditDeactivation = false;

  saveWarehouse(confirmed = false): void {
    if (this.submitting) return;
    if (this.warehouseForm.invalid) {
      this.warehouseForm.markAllAsTouched();
      return;
    }

    const raw = this.warehouseForm.getRawValue();
    if (this.editingWarehouse?.active && raw.active === false && !confirmed) {
      this.confirmEditDeactivation = true;
      return;
    }
    this.confirmEditDeactivation = false;
    const payload: WarehouseRequest = {
      warehouseCode: (raw.warehouseCode ?? '').trim(),
      warehouseName: (raw.warehouseName ?? '').trim(),
      address: raw.address && raw.address.trim().length > 0 ? raw.address.trim() : null,
      city: raw.city && raw.city.trim().length > 0 ? raw.city.trim() : null,
      contactPerson: raw.contactPerson && raw.contactPerson.trim().length > 0 ? raw.contactPerson.trim() : null,
      active: Boolean(raw.active ?? true)
    };

    this.submitting = true;
    this.clearAlerts();

    const request$ = this.editingWarehouse
      ? this.warehouseService.update(this.editingWarehouse.warehouseId, payload)
      : this.warehouseService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting = false;
        this.formModalOpen = false;
        this.successMessage = this.editingWarehouse
          ? `Warehouse "${saved.warehouseCode}" updated successfully.`
          : `Warehouse "${saved.warehouseCode}" created successfully.`;
        this.editingWarehouse = null;
        this.loadWarehouses();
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

  activeChangeTarget: WarehouseResponse | null = null;
  activeUpdating = false;

  requestActiveChange(record: WarehouseResponse): void {
    this.activeChangeTarget = record;
  }

  confirmActiveChange(): void {
    if (!this.activeChangeTarget || this.activeUpdating) return;
    this.toggleActive(this.activeChangeTarget);
  }

  private toggleActive(warehouse: WarehouseResponse): void {
    this.activeUpdating = true;
    this.clearAlerts();
    this.warehouseService.setActive(warehouse.warehouseId, !warehouse.active).subscribe({
      next: (updated) => {
        this.activeUpdating = false;
        this.activeChangeTarget = null;
        this.successMessage = `Warehouse "${updated.warehouseCode}" is now ${updated.active ? 'active' : 'inactive'}.`;
        this.loadWarehouses();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.activeUpdating = false;
        this.activeChangeTarget = null;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  requestDelete(warehouse: WarehouseResponse): void {
    this.warehouseToDelete = warehouse;
  }

  confirmDelete(): void {
    if (!this.warehouseToDelete) {
      return;
    }
    const target = this.warehouseToDelete;
    this.deleting = true;
    this.clearAlerts();

    this.warehouseService.delete(target.warehouseId).subscribe({
      next: () => {
        this.deleting = false;
        this.warehouseToDelete = null;
        this.successMessage = `Warehouse "${target.warehouseCode}" deleted successfully.`;
        this.loadWarehouses();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.deleting = false;
        this.warehouseToDelete = null;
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
    const control = this.warehouseForm.get(controlName);
    return Boolean((control && control.invalid && (control.dirty || control.touched)) || this.errorFieldMap[controlName]);
  }

  getErrorText(controlName: string): string {
    if (this.errorFieldMap[controlName]) {
      return this.errorFieldMap[controlName];
    }
    const control = this.warehouseForm.get(controlName);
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
    return 'Invalid value.';
  }

  clearAlerts(): void {
    this.successMessage = null;
    this.errorMessage = null;
    this.errorFieldMap = {};
  }
}
