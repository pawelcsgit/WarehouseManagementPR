import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { ProductResponseDto, ReceiveStockByBarcodeRequestDto, ReceiveStockRequestDto } from '../../models/dto';
import { ProductApiService, StockApiService } from '../../services/api';

@Component({
  selector: 'app-receive-view',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Przyjecie towaru</span>
        <span class="page-subtitle">// nowa partia</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }
        @if (success()) {
          <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div>
        }
        <div class="form-card">
          <form [formGroup]="form" (ngSubmit)="submit()">
            <div class="form-grid">
              <div class="form-group">
                <label>Produkt</label>
                <select formControlName="productId">
                  <option value="">Wybierz produkt</option>
                  @for (product of products(); track product.id) {
                    <option [value]="product.id">{{ product.name }}</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label>Kod kreskowy</label>
                <input type="text" formControlName="barcode" placeholder="Skanuj kod albo wybierz produkt" />
              </div>
              <div class="form-group">
                <label>Dostawca</label>
                <input type="text" formControlName="supplier" placeholder="np. Mlekovita SA" />
              </div>
              <div class="form-group">
                <label>Partia</label>
                <input type="text" formControlName="batchNo" placeholder="np. B-2026-001" />
              </div>
              <div class="form-group">
                <label>Ilosc</label>
                <input type="number" min="1" formControlName="quantity" />
              </div>
              <div class="form-group">
                <label>Cena zakupu</label>
                <input type="number" step="0.01" min="0.01" formControlName="purchasePrice" />
              </div>
              <div class="form-group">
                <label>Data waznosci</label>
                <input type="date" formControlName="expiryDate" />
              </div>
            </div>
            <div class="btn-row">
              <button class="btn btn-primary" [disabled]="form.invalid || loading()" type="submit">
                {{ loading() ? 'Zapisywanie...' : 'Przyjmij partie' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  `
})
export class ReceiveViewComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly productApi = inject(ProductApiService);
  private readonly stockApi = inject(StockApiService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    productId: [''],
    barcode: [''],
    supplier: [''],
    batchNo: [''],
    quantity: [1, [Validators.required, Validators.min(1)]],
    purchasePrice: [0.01, [Validators.required, Validators.min(0.01)]],
    expiryDate: ['', Validators.required]
  });

  ngOnInit(): void {
    this.productApi.getAll({ page: 0, size: 500 }).subscribe({
      next: (response) => this.products.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac listy produktow')
    });
  }

  submit(): void {
    if (this.form.invalid || this.loading()) {
      return;
    }

    this.error.set(null);
    this.success.set(null);
    this.loading.set(true);

    const raw = this.form.getRawValue();
    if (!raw.productId && !raw.barcode) {
      this.error.set('Wybierz produkt albo zeskanuj kod kreskowy');
      this.loading.set(false);
      return;
    }
    const common = {
      supplier: raw.supplier || null,
      batchNo: raw.batchNo || null,
      quantity: raw.quantity,
      purchasePrice: raw.purchasePrice,
      expiryDate: raw.expiryDate,
      receivedDate: new Date().toISOString().slice(0, 10)
    };

    const request$ = raw.barcode
      ? this.stockApi.receiveByBarcode({ ...common, barcode: raw.barcode } satisfies ReceiveStockByBarcodeRequestDto)
      : this.stockApi.receive({ ...common, productId: Number(raw.productId) } satisfies ReceiveStockRequestDto);

    request$.subscribe({
      next: () => {
        this.success.set('Partia przyjeta pomyslnie');
        this.form.patchValue({
          quantity: 1,
          purchasePrice: 0.01,
          expiryDate: '',
          batchNo: ''
        });
      },
      error: () => this.error.set('Nie udalo sie przyjac partii'),
      complete: () => this.loading.set(false)
    });
  }
}
