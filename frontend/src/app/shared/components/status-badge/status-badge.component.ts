import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-status-badge',
  standalone: true,
  template: `<span class="badge rounded-pill" [class]="badgeClass" [attr.data-variant]="variant">{{ displayLabel }}</span>`
})
export class StatusBadgeComponent {
  @Input() variant = '';
  @Input() label?: string;

  get displayLabel(): string {
    if (this.label) {
      return this.label;
    }
    switch (this.variant) {
      case 'active':
        return 'Active';
      case 'inactive':
        return 'Inactive';
      case 'low-stock':
        return 'Low Stock';
      case 'in-stock':
        return 'In Stock';
      default:
        return this.variant;
    }
  }

  get badgeClass(): string {
    switch (this.variant) {
      case 'active':
      case 'COMPLETED':
      case 'in-stock':
      case 'POSTED':
        return 'text-bg-success';
      case 'PENDING':
      case 'low-stock':
        return 'text-bg-warning';
      case 'CANCELLED':
      case 'inactive':
      case 'ISSUE':
        return 'text-bg-secondary';
      case 'RECEIPT':
        return 'text-bg-primary';
      case 'TRANSFER':
        return 'text-bg-info';
      default:
        return 'text-bg-light text-dark border';
    }
  }
}
