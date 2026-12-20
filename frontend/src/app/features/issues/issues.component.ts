import { DecimalPipe } from '@angular/common';
import { ChangeDetectorRef, Component, OnInit, inject } from '@angular/core';
import { FormBuilder, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ParsedApiError } from '../../core/models/api-error.model';
import { ItemResponse } from '../../core/models/item.model';
import { StockIssueRequest, StockIssueResponse } from '../../core/models/stock-issue.model';
import { WarehouseResponse } from '../../core/models/warehouse.model';
import { ItemService } from '../../core/services/item.service';
import { StockIssueService } from '../../core/services/stock-issue.service';
import { WarehouseService } from '../../core/services/warehouse.service';
import { AlertBannerComponent } from '../../shared/components/alert-banner/alert-banner.component';
import { ConfirmationDialogComponent } from '../../shared/components/confirmation-dialog/confirmation-dialog.component';
import { LoadingIndicatorComponent } from '../../shared/components/loading-indicator/loading-indicator.component';
import { notBlankValidator, todayIsoDate } from '../../shared/utils/form-validation.util';

@Component({
  selector: 'app-issues',
  standalone: true,
  imports: [
    DecimalPipe,
    FormsModule,
    ReactiveFormsModule,
    AlertBannerComponent,
    ConfirmationDialogComponent,
    LoadingIndicatorComponent
  ],
  templateUrl: './issues.component.html'
})
export class IssuesComponent implements OnInit {
  private readonly cdr = inject(ChangeDetectorRef);
  private readonly fb = inject(FormBuilder);
  private readonly issueService = inject(StockIssueService);
  private readonly itemService = inject(ItemService);
  private readonly warehouseService = inject(WarehouseService);

  issues: StockIssueResponse[] = [];
  items: ItemResponse[] = [];
  warehouses: WarehouseResponse[] = [];
  searchTerm = '';

  loading = false;
  submitting = false;
  deleting = false;

  successMessage: string | null = null;
  errorMessage: string | null = null;
  errorFieldMap: Record<string, string> = {};

  formModalOpen = false;
  editingIssue: StockIssueResponse | null = null;
  viewingIssue: StockIssueResponse | null = null;
  issueToDelete: StockIssueResponse | null = null;

  readonly issueForm = this.fb.group({
    issueNumber: ['', [Validators.required, notBlankValidator(), Validators.maxLength(50)]],
    itemId: [null as number | null, [Validators.required]],
    warehouseId: [null as number | null, [Validators.required]],
    issueDate: [todayIsoDate(), [Validators.required]],
    quantity: [null as number | null, [Validators.required, Validators.min(0.01)]],
    issuedTo: ['', [Validators.required, notBlankValidator(), Validators.maxLength(150)]],
    purpose: ['', [Validators.maxLength(500)]]
  });

  ngOnInit(): void {
    this.loadData();
  }

  get filteredIssues(): StockIssueResponse[] {
    const term = this.searchTerm.trim().toLowerCase();
    if (!term) {
      return this.issues;
    }
    return this.issues.filter((issue) =>
      issue.issueNumber.toLowerCase().includes(term) ||
      issue.itemCode.toLowerCase().includes(term) ||
      issue.itemName.toLowerCase().includes(term) ||
      issue.warehouseName.toLowerCase().includes(term) ||
      issue.issuedTo.toLowerCase().includes(term)
    );
  }

  loadData(): void {
    this.loading = true;
    this.errorMessage = null;

    forkJoin({
      issues: this.issueService.getAll(),
      items: this.itemService.getAll(),
      warehouses: this.warehouseService.getAll()
    }).subscribe({
      next: ({ issues, items, warehouses }) => {
        this.issues = issues;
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
    this.editingIssue = null;
    this.errorFieldMap = {};
    this.issueForm.reset({
      issueNumber: '',
      itemId: null,
      warehouseId: null,
      issueDate: todayIsoDate(),
      quantity: null,
      issuedTo: '',
      purpose: ''
    });
    this.formModalOpen = true;
  }

  openEditModal(issue: StockIssueResponse): void {
    this.editingIssue = issue;
    this.errorFieldMap = {};
    this.issueForm.reset({
      issueNumber: issue.issueNumber,
      itemId: issue.itemId,
      warehouseId: issue.warehouseId,
      issueDate: issue.issueDate,
      quantity: issue.quantity,
      issuedTo: issue.issuedTo,
      purpose: issue.purpose ?? ''
    });
    this.formModalOpen = true;
  }

  closeFormModal(): void {
    if (!this.submitting) {
      this.formModalOpen = false;
      this.editingIssue = null;
    }
  }

  saveIssue(): void {
    if (this.issueForm.invalid) {
      this.issueForm.markAllAsTouched();
      return;
    }

    const raw = this.issueForm.getRawValue();
    const payload: StockIssueRequest = {
      issueNumber: (raw.issueNumber ?? '').trim(),
      itemId: Number(raw.itemId),
      warehouseId: Number(raw.warehouseId),
      issueDate: raw.issueDate ?? todayIsoDate(),
      quantity: Number(raw.quantity),
      issuedTo: (raw.issuedTo ?? '').trim(),
      purpose: raw.purpose && raw.purpose.trim().length > 0 ? raw.purpose.trim() : null
    };

    this.submitting = true;
    this.clearAlerts();

    const request$ = this.editingIssue
      ? this.issueService.update(this.editingIssue.issueId, payload)
      : this.issueService.create(payload);

    request$.subscribe({
      next: (saved) => {
        this.submitting = false;
        this.formModalOpen = false;
        this.successMessage = this.editingIssue
          ? `Stock issue "${saved.issueNumber}" updated successfully.`
          : `Stock issue "${saved.issueNumber}" recorded successfully.`;
        this.editingIssue = null;
        this.refreshIssues();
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

  requestDelete(issue: StockIssueResponse): void {
    this.issueToDelete = issue;
  }

  confirmDelete(): void {
    if (!this.issueToDelete) {
      return;
    }
    const target = this.issueToDelete;
    this.deleting = true;
    this.clearAlerts();

    this.issueService.delete(target.issueId).subscribe({
      next: () => {
        this.deleting = false;
        this.issueToDelete = null;
        this.successMessage = `Stock issue "${target.issueNumber}" deleted and stock restored.`;
        this.refreshIssues();
        this.cdr.markForCheck();
      },
      error: (err: ParsedApiError) => {
        this.deleting = false;
        this.issueToDelete = null;
        this.errorMessage = err.message;
        this.errorFieldMap = err.fieldErrors;
        this.cdr.markForCheck();
      }
    });
  }

  hasError(controlName: string): boolean {
    const control = this.issueForm.get(controlName);
    return Boolean((control && control.invalid && (control.dirty || control.touched)) || this.errorFieldMap[controlName]);
  }

  getErrorText(controlName: string): string {
    if (this.errorFieldMap[controlName]) {
      return this.errorFieldMap[controlName];
    }
    const control = this.issueForm.get(controlName);
    if (!control || !control.errors) {
      return '';
    }
    if (control.errors['required'] || control.errors['whitespace']) {
      return 'This field is required.';
    }
    if (control.errors['maxlength']) {
      return `Maximum length is ${control.errors['maxlength'].requiredLength} characters.`;
    }
    if (control.errors['min']) {
      return 'Quantity must be greater than zero.';
    }
    return 'Invalid value.';
  }

  private refreshIssues(): void {
    this.issueService.getAll().subscribe({
      next: (data) => {
        this.issues = data;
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
