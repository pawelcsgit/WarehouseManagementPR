import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { IssueStockResponseDto, ProductResponseDto } from '../../models/dto';
import { ProductApiService, StockApiService } from '../../services/api';

@Component({
  selector: 'app-barcode-scanner-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Skaner operatora</span>
        <span class="page-subtitle">// szybkie przyjecie i wydanie po kodzie</span>
      </div>
      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }
        @if (success()) { <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div> }

        <div class="form-card scanner-panel">
          <div class="form-grid">
            <div class="form-group">
              <label>Tryb</label>
              <select [(ngModel)]="mode">
                <option value="RECEIVE">Przyjecie</option>
                <option value="ISSUE">Wydanie</option>
              </select>
            </div>
            <div class="form-group">
              <label>Skanuj kod</label>
              <input class="scanner-input" [(ngModel)]="barcode" (keyup.enter)="lookupProduct()" autofocus placeholder="Zeskanuj i nacisnij Enter" />
            </div>
            <div class="form-group">
              <label>BatchNo</label>
              <input [(ngModel)]="batchNo" placeholder="Partia, opcjonalnie dla wydania" />
            </div>
            <div class="form-group">
              <label>Ilosc</label>
              <input type="number" min="1" [(ngModel)]="quantity" />
            </div>
            @if (mode === 'RECEIVE') {
              <div class="form-group"><label>Data waznosci</label><input type="date" [(ngModel)]="expiryDate" /></div>
              <div class="form-group"><label>Cena zakupu</label><input type="number" min="0" step="0.01" [(ngModel)]="purchasePrice" /></div>
              <div class="form-group"><label>Dostawca</label><input [(ngModel)]="supplier" /></div>
            }
            @if (mode === 'ISSUE') {
              <div class="form-group"><label>Powod</label><input [(ngModel)]="reason" placeholder="np. ORDER:..." /></div>
            }
          </div>

          @if (product(); as p) {
            <div class="form-card" style="margin-top:14px">
              <div class="report-card-label">Znaleziony produkt</div>
              <div><strong>{{ p.name }}</strong></div>
              <div class="mono dim">{{ p.barcode }} / {{ p.categoryName }}</div>
            </div>
          }

          @if (issueResult(); as r) {
            <div class="form-card" style="margin-top:14px">
              <div class="report-card-label">Wydanie</div>
              <div class="mono">Operacja: {{ r.operationId }}</div>
              <div class="mono">Wydano: {{ r.issuedQuantity }}</div>
              <div class="mono">Pozostalo: {{ r.remainingQuantity }}</div>
            </div>
          }

          <div class="btn-row" style="margin-top:14px">
            <button class="btn btn-ghost" (click)="lookupProduct()">Wyszukaj produkt</button>
            <button class="btn btn-primary" [disabled]="loading()" (click)="execute()">Wykonaj operacje</button>
          </div>
        </div>
      </div>
    </div>
  `
})
export class BarcodeScannerViewComponent {
  private readonly productApi = inject(ProductApiService);
  private readonly stockApi = inject(StockApiService);

  readonly product = signal<ProductResponseDto | null>(null);
  readonly issueResult = signal<IssueStockResponseDto | null>(null);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);

  mode: 'RECEIVE' | 'ISSUE' = 'RECEIVE';
  barcode = '';
  batchNo = '';
  quantity = 1;
  expiryDate = '';
  purchasePrice = 0;
  supplier = '';
  reason = '';

  lookupProduct(): void {
    const code = this.barcode.trim();
    if (!code) return;
    this.productApi.getByBarcode(code).subscribe({ next: (product) => this.product.set(product), error: () => this.error.set('Nie znaleziono produktu dla kodu') });
  }

  execute(): void {
    const code = this.barcode.trim();
    if (!code) {
      this.error.set('Zeskanuj kod kreskowy');
      return;
    }
    this.loading.set(true);
    this.error.set(null);
    this.success.set(null);
    this.issueResult.set(null);

    if (this.mode === 'RECEIVE') {
      this.stockApi.receiveByBarcode({ barcode: code, batchNo: this.batchNo || null, quantity: Number(this.quantity), expiryDate: this.expiryDate, receivedDate: new Date().toISOString().slice(0, 10), supplier: this.supplier || null, purchasePrice: Number(this.purchasePrice) })
        .subscribe({ next: () => this.success.set('Przyjeto towar po skanie'), error: () => this.error.set('Nie udalo sie przyjac po skanie'), complete: () => this.loading.set(false) });
      return;
    }

    const key = crypto?.randomUUID ? crypto.randomUUID() : `${Date.now()}-${Math.random()}`;
    const request$ = this.batchNo.trim()
      ? this.stockApi.issueByBatch({ barcode: code, batchNo: this.batchNo.trim(), quantity: Number(this.quantity), reason: this.reason || null }, key)
      : this.stockApi.issueByBarcode({ barcode: code, quantity: Number(this.quantity), reason: this.reason || null }, key);
    request$.subscribe({ next: (result) => { this.issueResult.set(result); this.success.set('Wydano towar po skanie'); }, error: () => this.error.set('Nie udalo sie wydac po skanie'), complete: () => this.loading.set(false) });
  }
}