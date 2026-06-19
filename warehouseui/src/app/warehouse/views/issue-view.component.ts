import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';

import { IssueStockByBarcodeRequestDto, IssueStockResponseDto, ProductResponseDto } from '../../models/dto';
import { ProductApiService, StockApiService } from '../../services/api';

const EAN_13_REGEXP = /^\d{13}$/;

@Component({
  selector: 'app-issue-view',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Wydanie towaru - detal </span>
        <span class="page-subtitle">// Wydanie towaru fifo</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }
        @if (result()) {
          <div class="form-card" style="margin-bottom:12px">
            <div class="report-card-label">Operacja</div>
            <div class="mono">{{ result()?.operationId }}</div>
            <div class="mono">Wydano: {{ result()?.issuedQuantity }} / {{ result()?.requestedQuantity }}</div>
            <div class="mono">Pozostalo: {{ result()?.remainingQuantity }}</div>
          </div>
        }
        <div class="form-card">
          <form [formGroup]="form" (ngSubmit)="submit()">
            <div class="form-group" style="margin-bottom:14px">
              <label>Produkt</label>
              <select formControlName="productId">
                <option value="">Wybierz produkt</option>
                @for (product of products(); track product.id) {
                  <option [value]="product.id">{{ product.name }}</option>
                }
              </select>
            </div>
            <div class="form-group" style="margin-bottom:14px">
              <label>Kod kreskowy</label>
              <input type="text" formControlName="barcode" placeholder="Skanuj kod albo wybierz produkt" />
              @if (selectedProductBarcode()) {
                <div class="mono dim" style="margin-top:6px">EAN-13 produktu: {{ selectedProductBarcode() }}</div>
              }
            </div>
            <div class="form-group" style="margin-bottom:14px">
              <label>Ilosc do wydania</label>
              <input type="number" min="1" formControlName="quantity" />
            </div>
            <div class="form-group" style="margin-bottom:14px">
              <label>Powod (opcjonalnie)</label>
              <input type="text" formControlName="reason" />
            </div>
            <div class="btn-row">
              <button class="btn btn-primary" [disabled]="form.invalid || loading()" type="submit">
                {{ loading() ? 'Wydawanie...' : 'Wydaj towar' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `
})
export class IssueViewComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly destroyRef = inject(DestroyRef);
  private readonly productApi = inject(ProductApiService);
  private readonly stockApi = inject(StockApiService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly result = signal<IssueStockResponseDto | null>(null);
  readonly selectedProductBarcode = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    productId: [''],
    barcode: [''],
    quantity: [1, [Validators.required, Validators.min(1)]],
    reason: ['']
  });

  ngOnInit(): void {
    this.productApi.getAll({ page: 0, size: 500 }).subscribe({
      next: (response) => this.products.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac listy produktow')
    });

    this.form.controls.productId.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((productId) => this.applySelectedProductBarcode(productId));
  }

  private applySelectedProductBarcode(productId: string): void {
    const selectedId = Number(productId);
    const product = this.products().find((item) => item.id === selectedId);
    const barcode = product?.barcode ?? '';

    this.selectedProductBarcode.set(barcode || null);
    this.form.controls.barcode.setValue(barcode, { emitEvent: false });
  }

  submit(): void {
    if (this.form.invalid || this.loading()) {
      return;
    }

    this.error.set(null);
    this.loading.set(true);

    const raw = this.form.getRawValue();
    const barcode = raw.barcode.trim();
    if (!raw.productId && !barcode) {
      this.error.set('Wybierz produkt albo zeskanuj kod kreskowy');
      this.loading.set(false);
      return;
    }
    if (barcode && !EAN_13_REGEXP.test(barcode)) {
      this.error.set('Kod kreskowy musi mieć dokładnie 13 cyfr EAN-13');
      this.loading.set(false);
      return;
    }

    const idempotencyKey = typeof crypto !== 'undefined' && crypto.randomUUID
      ? crypto.randomUUID()
      : `${Date.now()}-${Math.random()}`;

    const request$ = barcode
      ? this.stockApi.issueByBarcode({
          barcode,
          quantity: raw.quantity,
          reason: raw.reason || null
        } satisfies IssueStockByBarcodeRequestDto, idempotencyKey)
      : this.stockApi.issue({
          productId: Number(raw.productId),
          quantity: raw.quantity,
          reason: raw.reason || null
        }, idempotencyKey);

    request$.subscribe({
      next: (response) => this.result.set(response),
      error: () => this.error.set('Nie udalo sie wydac towaru'),
      complete: () => this.loading.set(false)
    });
  }
}
