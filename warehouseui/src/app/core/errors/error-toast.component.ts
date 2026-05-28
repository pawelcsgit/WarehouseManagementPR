import { Component, inject } from '@angular/core';

import { ErrorToastService } from './error-toast.service';

@Component({
  selector: 'app-error-toast',
  standalone: true,
  template: `
    @if (toast.message(); as message) {
      <div class="error-toast">
        <span>{{ message }}</span>
        <button type="button" (click)="toast.clear()">×</button>
      </div>
    }
  `
})
export class ErrorToastComponent {
  readonly toast = inject(ErrorToastService);
}
