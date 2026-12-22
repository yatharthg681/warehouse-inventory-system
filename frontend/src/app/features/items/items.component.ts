import { DecimalPipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ParsedApiError } from '../../core/models/api-error.model';
import { ItemRequest, ItemResponse } from '../../core/models/item.model';
import { ItemService } from '../../core/services/item.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { ConfirmationDialogComponent } from '../../shared/components/confirmation-dialog/confirmation-dialog.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { StatusBadgeComponent } from '../../shared/components/status-badge/status-badge.component';
import { notBlankValidator, decimalDigitsValidator } from '../../shared/utils/form-validation.util';

@Component({
  selector: 'app-items',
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
  templateUrl: './items.component.html'
})
export class ItemsComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder);
  private readonly itemService = inject(ItemService);

  items: ItemResponse[] = [];
  get activeCount(): number { return this.items.filter(item => item.active).length; }
  get inactiveCount(): number { return this.items.length - this.activeCount; }
  searchTerm = '';
  loading = false;
  submitting = false;

  successMessage: string | null = null;
  errorMessage: string | null = null;
  errorFieldMap: Record<string, string> = {};

  formModalOpen = false;
  editingItem: ItemResponse | null = null;
  viewingItem: ItemResponse | null = null;
  itemToDelete: ItemResponse | null = null;
  deleting = false;

  readonly itemForm = this.fb.group({
    itemCode: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(50)]],
    itemName: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(150)]],
    category: ['', [Validators.maxLength(100)]],
    unit: ['', [Validators.required, notBlankValidator(), Validators.minLength(1), Validators.maxLength(50)]],
    reorderLevel: [0, [Validators.required, Validators.min(0), decimalDigitsValidator()]],
    active: [true]
  });

  ngOnInit(): void {
    this.loadItems();
  }

  loadItems(): void {
    this.loading = true;
    this.errorMessage = null;

    this.itemService.getAll(this.searchTerm).subscribe({
      next: (data) => {
        this.items = data;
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
    this.loadItems();
  }

  openCreateModal(): void {
    this.editingItem = null;
    this.clearFormErrors();
    this.itemForm.reset({
      itemCode: '',
      itemName: '',
      category: '',
      unit: '',
      reorderLevel: 0,
      active: true
    });
    this.errorMessage = null;
    this.itemForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  openEditModal(item: ItemResponse): void {
    this.editingItem = item;
    this.clearFormErrors();
    this.itemForm.reset({
      itemCode: item.itemCode,
      itemName: item.itemName,
      category: item.category ?? '',
      unit: item.unit,
      reorderLevel: item.reorderLevel,
      active: item.active
    });
    this.errorMessage = null;
    this.itemForm.markAllAsTouched();
    this.formModalOpen = true;
  }

  closeFormModal(): void {
    if (!this.submitting) {
      this.formModalOpen = false;
      this.editingItem = null;
    }
  }

  confirmEditDeactivation = false;

  saveItem(confirmed = false): void {
    if (this.submitting) return;
    if (this.itemForm.invalid) {
      this.itemForm.markAllAsTouched();
      return;
    }

    const raw = this.itemForm.getRawValue();
    if (this.editingItem?.active && raw.active === false && !confirmed) {
      this.confirmEditDeactivation = true;
      return;
    }
    this.confirmEditDeactivation = false;
    const payload: ItemRequest = {
      itemCode: (raw.itemCode ?? '').trim(),
      itemName: (raw.itemName ?? '').trim(),
      category: raw.category && raw.category.trim().length > 0 ? raw.category.trim() : null,
      unit: (raw.unit ?? '').trim(),
      reorderLevel: Number(raw.reorderLevel ?? 0),
      active: Boolean(raw.active ?? true)
    };

    this.submitting = true;
    this.clearAlerts();

    const request$ = this.editingItem
      ? this.itemService.update(this.editingItem.itemId, payload)
      : this.itemService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting = false;
        this.formModalOpen = false;
        this.successMessage = this.editingItem
          ? `Item "${saved.itemCode}" updated successfully.`
          : `Item "${saved.itemCode}" created successfully.`;
        this.editingItem = null;
        this.loadItems();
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

  activeChangeTarget: ItemResponse | null = null;
  activeUpdating = false;

  requestActiveChange(record: ItemResponse): void {
    this.activeChangeTarget = record;
  }

  confirmActiveChange(): void {
    if (!this.activeChangeTarget || this.activeUpdating) return;
    this.toggleActive(this.activeChangeTarget);
  }

  private toggleActive(item: ItemResponse): void {
    this.activeUpdating = true;
    this.clearAlerts();
    this.itemService.setActive(item.itemId, !item.active).subscribe({
      next: (updated) => {
        this.activeUpdating = false;
        this.activeChangeTarget = null;
        this.successMessage = `Item "${updated.itemCode}" is now ${updated.active ? 'active' : 'inactive'}.`;
        this.loadItems();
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

  openViewModal(item: ItemResponse): void {
    this.viewingItem = item;
  }

  requestDelete(item: ItemResponse): void {
    this.itemToDelete = item;
  }

  confirmDelete(): void {
    if (!this.itemToDelete) {
      return;
    }
    const target = this.itemToDelete;
    this.deleting = true;
    this.clearAlerts();

    this.itemService.delete(target.itemId).subscribe({
      next: () => {
        this.deleting = false;
        this.itemToDelete = null;
        this.successMessage = `Item "${target.itemCode}" deleted successfully.`;
        this.loadItems();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.deleting = false;
        this.itemToDelete = null;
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
    const control = this.itemForm.get(controlName);
    return Boolean((control && control.invalid && (control.dirty || control.touched)) || this.errorFieldMap[controlName]);
  }

  getErrorText(controlName: string): string {
    if (this.errorFieldMap[controlName]) {
      return this.errorFieldMap[controlName];
    }
    const control = this.itemForm.get(controlName);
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
      return 'Value must be zero or greater.';
    }
    return 'Invalid value.';
  }

  clearAlerts(): void {
    this.successMessage = null;
    this.errorMessage = null;
    this.errorFieldMap = {};
  }

  private clearFormErrors(): void {
    this.errorFieldMap = {};
  }
}
