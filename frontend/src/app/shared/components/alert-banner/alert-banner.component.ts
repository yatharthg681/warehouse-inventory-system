import { KeyValuePipe } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

@Component({
  selector: 'app-alert-banner',
  standalone: true,
  imports: [KeyValuePipe],
  templateUrl: './alert-banner.component.html'
})
export class AlertBannerComponent {
  @Input() type: 'success' | 'danger' | 'warning' | 'info' = 'info';
  @Input() message: string | null = null;
  @Input() fieldErrors: Record<string, string> = {};
  @Output() dismissed = new EventEmitter<void>();

  get alertClass(): string {
    return `alert alert-${this.type} alert-dismissible fade show`;
  }

  get hasFieldErrors(): boolean {
    return Object.keys(this.fieldErrors ?? {}).length > 0;
  }

  dismiss(): void {
    this.dismissed.emit();
  }
}
