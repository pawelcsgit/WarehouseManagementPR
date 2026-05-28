import { Injectable, signal } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ErrorToastService {
  private readonly messageSignal = signal<string | null>(null);
  readonly message = this.messageSignal.asReadonly();

  show(message: string): void {
    this.messageSignal.set(message);
    window.setTimeout(() => this.clear(), 5000);
  }

  clear(): void {
    this.messageSignal.set(null);
  }
}
