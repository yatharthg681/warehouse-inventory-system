import { Component, Input } from '@angular/core';

@Component({
  selector: 'app-loading-indicator',
  standalone: true,
  template: `
    @if (loading) {
      <div class="d-flex align-items-center justify-content-center gap-2 py-4 text-secondary">
        <div class="spinner-border spinner-border-sm text-primary" role="status" aria-hidden="true"></div>
        <span class="small fw-medium">{{ message }}</span>
      </div>
    }
  `
})
export class LoadingIndicatorComponent {
  @Input() loading = false;
  @Input() message = 'Loading...';
}
