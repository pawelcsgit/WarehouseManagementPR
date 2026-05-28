import { CommonModule } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, inject, signal } from '@angular/core';

import { ImportResultResponseDto, InvoiceImportResultResponseDto } from '../../models/dto';
import { DataExchangeApiService, InvoiceApiService } from '../../services/api';

@Component({
  selector: 'app-data-exchange-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Import / Eksport</span>
        <span class="page-subtitle">// CSV dla danych magazynowych</span>
      </div>

      <div class="content-pad">
        @if (message()) {
          <div class="form-card data-message">{{ message() }}</div>
        }
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="data-grid">
          <section class="form-card">
            <div class="section-title">Import produktow</div>
            <p class="dim">CSV z produktami, kategoriami, jednostkami i kodami kreskowymi.</p>
            <input type="file" accept=".csv,text/csv" (change)="selectProductsFile($event)" />
            <div class="btn-row data-actions">
              <button class="btn btn-primary" [disabled]="!productsFile" (click)="importProducts()">Importuj produkty</button>
            </div>
            @if (lastProductsImport()) {
              <div class="mono dim">{{ formatImportResult(lastProductsImport()!) }}</div>
            }
          </section>

          <section class="form-card">
            <div class="section-title">Import dostaw</div>
            <p class="dim">CSV z partiami towaru, ilosciami, dostawca i datami waznosci.</p>
            <input type="file" accept=".csv,text/csv" (change)="selectDeliveriesFile($event)" />
            <div class="btn-row data-actions">
              <button class="btn btn-primary" [disabled]="!deliveriesFile" (click)="importDeliveries()">Importuj dostawy</button>
            </div>
            @if (lastDeliveriesImport()) {
              <div class="mono dim">{{ formatImportResult(lastDeliveriesImport()!) }}</div>
            }
          </section>

          <section class="form-card">
            <div class="section-title">Import faktur</div>
            <p class="dim">CSV z fakturami: invoiceNo, orderNo, daty, kontrahenci i pozycje.</p>
            <input type="file" accept=".csv,text/csv" (change)="selectInvoicesFile($event)" />
            <div class="btn-row data-actions">
              <button class="btn btn-primary" [disabled]="!invoicesFile" (click)="importInvoices()">Importuj faktury</button>
            </div>
            @if (lastInvoicesImport()) {
              <div class="mono dim">{{ formatInvoiceImportResult(lastInvoicesImport()!) }}</div>
            }
          </section>
        </div>

        <section class="form-card data-export-card">
          <div class="section-title">Eksport danych</div>
          <div class="export-grid">
            <button class="btn btn-ghost" (click)="download('stock', 'warehouse-stock.csv')">Stan magazynu</button>
            <button class="btn btn-ghost" (click)="download('stock-value', 'warehouse-stock-value.csv')">Wartosc magazynu</button>
            <button class="btn btn-ghost" (click)="download('alerts', 'warehouse-alerts.csv')">Alerty</button>
            <button class="btn btn-ghost" (click)="download('movements', 'warehouse-movements.csv')">Ruchy magazynowe</button>
          </div>
        </section>
      </div>
    </div>
  `
})
export class DataExchangeViewComponent {
  private readonly dataExchangeApi = inject(DataExchangeApiService);
  private readonly invoiceApi = inject(InvoiceApiService);

  readonly message = signal<string | null>(null);
  readonly error = signal<string | null>(null);
  readonly lastProductsImport = signal<ImportResultResponseDto | null>(null);
  readonly lastDeliveriesImport = signal<ImportResultResponseDto | null>(null);
  readonly lastInvoicesImport = signal<InvoiceImportResultResponseDto | null>(null);

  productsFile: File | null = null;
  deliveriesFile: File | null = null;
  invoicesFile: File | null = null;

  selectProductsFile(event: Event): void {
    this.productsFile = this.selectedFile(event);
  }

  selectDeliveriesFile(event: Event): void {
    this.deliveriesFile = this.selectedFile(event);
  }

  selectInvoicesFile(event: Event): void {
    this.invoicesFile = this.selectedFile(event);
  }

  importProducts(): void {
    if (!this.productsFile) {
      return;
    }
    this.clearStatus();
    this.dataExchangeApi.importProducts(this.productsFile).subscribe({
      next: (result) => {
        this.lastProductsImport.set(result);
        this.message.set('Import produktow zakonczony');
      },
      error: (err) => this.error.set(this.importError('Nie udalo sie zaimportowac produktow', err))
    });
  }

  importDeliveries(): void {
    if (!this.deliveriesFile) {
      return;
    }
    this.clearStatus();
    this.dataExchangeApi.importDeliveries(this.deliveriesFile).subscribe({
      next: (result) => {
        this.lastDeliveriesImport.set(result);
        this.message.set('Import dostaw zakonczony');
      },
      error: (err) => this.error.set(this.importError('Nie udalo sie zaimportowac dostaw', err))
    });
  }

  importInvoices(): void {
    if (!this.invoicesFile) {
      return;
    }
    this.clearStatus();
    this.invoiceApi.importInvoices(this.invoicesFile).subscribe({
      next: (result) => {
        this.lastInvoicesImport.set(result);
        this.message.set('Import faktur zakonczony');
      },
      error: (err) => this.error.set(this.importError('Nie udalo sie zaimportowac faktur', err))
    });
  }

  download(kind: 'stock' | 'stock-value' | 'alerts' | 'movements', filename: string): void {
    this.clearStatus();
    this.dataExchangeApi.export(kind).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const anchor = document.createElement('a');
        anchor.href = url;
        anchor.download = filename;
        anchor.click();
        URL.revokeObjectURL(url);
        this.message.set(`Eksport ${filename} zakonczony`);
      },
      error: (err) => this.error.set(this.importError('Nie udalo sie wyeksportowac danych', err))
    });
  }

  formatImportResult(result: ImportResultResponseDto): string {
    return `Wczytano: ${result.imported}`;
  }

  formatInvoiceImportResult(result: InvoiceImportResultResponseDto): string {
    return `Wczytano faktur: ${result.imported}, pominieto: ${result.skipped}, wiersze: ${result.rowsRead}`;
  }

  private selectedFile(event: Event): File | null {
    const input = event.target as HTMLInputElement;
    return input.files?.item(0) ?? null;
  }

  private clearStatus(): void {
    this.message.set(null);
    this.error.set(null);
  }

  private importError(prefix: string, error: unknown): string {
    if (error instanceof HttpErrorResponse && typeof error.error?.message === 'string') {
      return `${prefix}: ${error.error.message}`;
    }
    return prefix;
  }
}