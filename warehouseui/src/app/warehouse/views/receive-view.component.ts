import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';

import { ProductResponseDto, ReceiveStockByBarcodeRequestDto, ReceiveStockRequestDto } from '../../models/dto';
import { ProductApiService, StockApiService } from '../../services/api';

const EAN_13_REGEXP = /^\d{13}$/;

@Component({
  selector: 'app-receive-view',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Przyjęcie towaru</span>
        <span class="page-subtitle">// ręcznie albo z pliku Excel</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }
        @if (success()) {
          <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div>
        }

        <div class="data-grid receive-grid">
          <div class="form-card">
            <div class="section-title">Ręczne przyjęcie partii</div>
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
                  <input type="text" inputmode="numeric" maxlength="13" formControlName="barcode" placeholder="Skanuj kod albo wybierz produkt" />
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
                  <label>Ilość</label>
                  <input type="number" min="1" formControlName="quantity" />
                </div>
                <div class="form-group">
                  <label>Cena zakupu</label>
                  <input type="number" step="0.01" min="0.01" formControlName="purchasePrice" />
                </div>
                <div class="form-group">
                  <label>Data ważności</label>
                  <input type="date" formControlName="expiryDate" />
                </div>
              </div>
              <div class="btn-row">
                <button class="btn btn-primary" [disabled]="form.invalid || loading()" type="submit">
                  {{ loading() ? 'Zapisywanie...' : 'Przyjmij partię' }}
                </button>
              </div>
            </form>
          </div>

          <div class="form-card">
            <div class="section-title">Odbiór dostawy z Excela</div>
            <p class="dim">
              Wgraj plik <span class="mono">.xlsx</span> z arkuszem <span class="mono">Deliveries</span>.
              Wymagane kolumny: <span class="mono">barcode</span>, <span class="mono">quantity</span>,
              <span class="mono">expiryDate</span>, <span class="mono">purchasePrice</span>.
            </p>
            <div class="btn-row data-actions">
              <button class="btn btn-ghost" type="button" [disabled]="templateLoading()" (click)="downloadTemplate()">
                {{ templateLoading() ? 'Pobieranie...' : 'Pobierz szablon Excel' }}
              </button>
              <label class="btn btn-primary file-button">
                {{ importLoading() ? 'Importowanie...' : 'Importuj dostawę' }}
                <input
                  type="file"
                  accept=".xlsx,application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                  [disabled]="importLoading()"
                  (change)="importExcel($event)"
                  hidden
                />
              </label>
            </div>
          </div>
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
  readonly importLoading = signal(false);
  readonly templateLoading = signal(false);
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
      error: () => this.error.set('Nie udało się pobrać listy produktów')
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
    const common = {
      supplier: raw.supplier || null,
      batchNo: raw.batchNo || null,
      quantity: raw.quantity,
      purchasePrice: raw.purchasePrice,
      expiryDate: raw.expiryDate,
      receivedDate: new Date().toISOString().slice(0, 10)
    };

    const request$ = barcode
      ? this.stockApi.receiveByBarcode({ ...common, barcode } satisfies ReceiveStockByBarcodeRequestDto)
      : this.stockApi.receive({ ...common, productId: Number(raw.productId) } satisfies ReceiveStockRequestDto);

    request$.subscribe({
      next: () => {
        this.success.set('Partia przyjęta pomyślnie');
        this.form.patchValue({
          quantity: 1,
          purchasePrice: 0.01,
          expiryDate: '',
          batchNo: ''
        });
      },
      error: (err) => this.error.set(err?.error?.message ?? 'Nie udało się przyjąć partii'),
      complete: () => this.loading.set(false)
    });
  }

  importExcel(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (!file) {
      return;
    }
    if (!file.name.toLowerCase().endsWith('.xlsx')) {
      this.error.set('Wybierz plik Excel w formacie .xlsx');
      return;
    }

    this.error.set(null);
    this.success.set(null);
    this.importLoading.set(true);

    this.stockApi.receiveExcel(file).subscribe({
      next: (result) => {
        this.success.set(`Import dostawy zakończony: przyjęto ${result.imported}, pominięto ${result.skipped}, wierszy ${result.rowsRead}`);
      },
      error: (err) => this.error.set(err?.error?.message ?? 'Nie udało się zaimportować dostawy z Excela'),
      complete: () => this.importLoading.set(false)
    });
  }

  downloadTemplate(): void {
    this.error.set(null);
    this.templateLoading.set(true);

    this.stockApi.getReceiveTemplate().subscribe({
      next: (blob) => this.downloadBlob(blob, 'stock-receive-template.xlsx'),
      error: () => this.error.set('Nie udało się pobrać szablonu Excel'),
      complete: () => this.templateLoading.set(false)
    });
  }

  private downloadBlob(blob: Blob, filename: string): void {
    const url = URL.createObjectURL(blob);
    const anchor = document.createElement('a');
    anchor.href = url;
    anchor.download = filename;
    anchor.click();
    URL.revokeObjectURL(url);
  }
}