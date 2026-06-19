import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  CreateDeliveryItemRequestDto,
  CreateDeliveryRequestDto,
  DeliveryResponseDto,
  ProductResponseDto,
  SupplierResponseDto
} from '../../models/dto';
import { DeliveryApiService, ProductApiService, SupplierApiService } from '../../services/api';

interface DeliveryItemForm {
  productName: string;
  barcode: string;
  batchNo: string;
  quantity: number;
  expiryDate: string;
  purchasePrice: number | null;
}

@Component({
  selector: 'app-deliveries-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Dostawy</span>
        <span class="page-subtitle">// reczne utworzenie dokumentu dostawy</span>
      </div>

      <div class="content-pad deliveries-layout">
        <section class="form-card delivery-form-card">
          <div class="section-title">Nowa dostawa</div>

          @if (error()) {
            <div class="login-error">{{ error() }}</div>
          }
          @if (success()) {
            <div class="badge badge-ok delivery-success">{{ success() }}</div>
          }

          <div class="form-grid">
            <div class="form-group">
              <label>Numer dostawy</label>
              <input class="filter-input" name="deliveryNo" [(ngModel)]="deliveryNo" placeholder="puste = numer automatyczny" />
            </div>
            <div class="form-group">
              <label>Dokument zewnetrzny</label>
              <input class="filter-input" name="externalDocumentNo" [(ngModel)]="externalDocumentNo" placeholder="np. WZ/2026/001" />
            </div>
            <div class="form-group">
              <label>Data dostawy</label>
              <input class="filter-input" type="date" name="receivedDate" [(ngModel)]="receivedDate" />
            </div>
            <div class="form-group">
              <label>Istniejacy dostawca</label>
              <select name="supplierId" [(ngModel)]="supplierId" (ngModelChange)="applySupplier()">
                <option [ngValue]="null">Nowy / wpisz recznie</option>
                @for (supplier of suppliers(); track supplier.id) {
                  <option [ngValue]="supplier.id">{{ supplier.name }}</option>
                }
              </select>
            </div>
            <div class="form-group">
              <label>Nazwa dostawcy</label>
              <input class="filter-input" name="supplierName" [(ngModel)]="supplierName" placeholder="np. Mlekovita SA" />
            </div>
            <div class="form-group">
              <label>NIP</label>
              <input class="filter-input" name="supplierTaxId" [(ngModel)]="supplierTaxId" />
            </div>
            <div class="form-group">
              <label>Email</label>
              <input class="filter-input" name="supplierEmail" [(ngModel)]="supplierEmail" />
            </div>
            <div class="form-group">
              <label>Telefon</label>
              <input class="filter-input" name="supplierPhone" [(ngModel)]="supplierPhone" />
            </div>
          </div>

          <div class="form-group">
            <label>Uwagi</label>
            <textarea class="filter-input delivery-notes" name="notes" [(ngModel)]="notes" placeholder="Opcjonalny opis dostawy"></textarea>
          </div>

          <div class="delivery-items-header">
            <div>
              <div class="section-title">Pozycje dostawy</div>
              <div class="dim">Nazwa produktu wystarczy, jesli produkt istnieje w bazie backend pobierze jego kod kreskowy.</div>
            </div>
            <button class="btn btn-ghost" type="button" (click)="addItem()">Dodaj pozycje</button>
          </div>

          <datalist id="delivery-products">
            @for (product of products(); track product.id) {
              <option [value]="product.name">{{ product.barcode }}</option>
            }
          </datalist>

          <div class="delivery-item-list">
            @for (item of items; track $index; let index = $index) {
              <div class="delivery-item-row">
                <div class="form-group">
                  <label>Produkt</label>
                  <input
                    class="filter-input"
                    [name]="'productName' + index"
                    list="delivery-products"
                    [(ngModel)]="item.productName"
                    (ngModelChange)="fillBarcodeFromProduct(item)"
                    placeholder="np. Mleko 3.2%"
                  />
                </div>
                <div class="form-group">
                  <label>Kod kreskowy</label>
                  <input
                    class="filter-input mono"
                    [name]="'barcode' + index"
                    maxlength="13"
                    inputmode="numeric"
                    [(ngModel)]="item.barcode"
                    placeholder="uzupelniany automatycznie"
                  />
                </div>
                <div class="form-group">
                  <label>Partia</label>
                  <input class="filter-input mono" [name]="'batchNo' + index" [(ngModel)]="item.batchNo" placeholder="np. B-2026-001" />
                </div>
                <div class="form-group">
                  <label>Ilosc</label>
                  <input class="filter-input mono" type="number" min="1" [name]="'quantity' + index" [(ngModel)]="item.quantity" />
                </div>
                <div class="form-group">
                  <label>Data waznosci</label>
                  <input class="filter-input mono" type="date" [name]="'expiryDate' + index" [(ngModel)]="item.expiryDate" />
                </div>
                <div class="form-group">
                  <label>Cena zakupu</label>
                  <input class="filter-input mono" type="number" min="0" step="0.01" [name]="'purchasePrice' + index" [(ngModel)]="item.purchasePrice" />
                </div>
                <button class="btn btn-ghost delivery-remove-btn" type="button" [disabled]="items.length === 1" (click)="removeItem(index)">
                  Usun
                </button>
              </div>
            }
          </div>

          <div class="btn-row delivery-submit-row">
            <button class="btn btn-primary" type="button" [disabled]="loading()" (click)="submit()">
              {{ loading() ? 'Zapisywanie...' : 'Utworz dostawe' }}
            </button>
          </div>
        </section>

        <aside class="table-wrap delivery-recent">
          <div class="section-title delivery-recent-title">Ostatnie dostawy</div>
          <table>
            <thead>
              <tr>
                <th>Numer</th>
                <th>Dostawca</th>
                <th>Data</th>
                <th>Pozycji</th>
                <th>Status</th>
                <th>Dokument</th>
              </tr>
            </thead>
            <tbody>
              @for (delivery of deliveries(); track delivery.id) {
                <tr>
                  <td class="mono">{{ delivery.deliveryNo }}</td>
                  <td>{{ delivery.supplierName }}</td>
                  <td class="mono">{{ delivery.receivedDate }}</td>
                  <td class="mono">{{ delivery.items.length }}</td>
                  <td><span class="badge badge-ok">{{ delivery.status }}</span></td>
                  <td>
                    <button class="btn btn-ghost btn-sm" type="button" (click)="downloadInvoiceExcel(delivery)">
                      Excel
                    </button>
                  </td>
                </tr>
              }
              @if (deliveries().length === 0) {
                <tr>
                  <td colspan="6" class="dim">Brak zapisanych dostaw</td>
                </tr>
              }
            </tbody>
          </table>
        </aside>
      </div>
    </div>
  `
})
export class DeliveriesViewComponent implements OnInit {
  private readonly deliveryApi = inject(DeliveryApiService);
  private readonly productApi = inject(ProductApiService);
  private readonly supplierApi = inject(SupplierApiService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly suppliers = signal<SupplierResponseDto[]>([]);
  readonly deliveries = signal<DeliveryResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly loading = signal(false);

  deliveryNo = '';
  externalDocumentNo = '';
  supplierId: number | null = null;
  supplierName = '';
  supplierTaxId = '';
  supplierEmail = '';
  supplierPhone = '';
  receivedDate = new Date().toISOString().slice(0, 10);
  notes = '';

  items: DeliveryItemForm[] = [this.emptyItem()];

  ngOnInit(): void {
    this.loadDictionaries();
    this.loadDeliveries();
  }

  addItem(): void {
    this.items.push(this.emptyItem());
  }

  removeItem(index: number): void {
    if (this.items.length > 1) {
      this.items.splice(index, 1);
    }
  }

  applySupplier(): void {
    const supplier = this.suppliers().find((item) => item.id === this.supplierId);
    if (!supplier) {
      return;
    }
    this.supplierName = supplier.name;
    this.supplierTaxId = supplier.taxId ?? '';
    this.supplierEmail = supplier.email ?? '';
    this.supplierPhone = supplier.phone ?? '';
  }

  fillBarcodeFromProduct(item: DeliveryItemForm): void {
    const product = this.products().find((candidate) => candidate.name.toLowerCase() === item.productName.trim().toLowerCase());
    if (product) {
      item.barcode = product.barcode;
    }
  }

  submit(): void {
    this.error.set(null);
    this.success.set(null);

    const request = this.toRequest();
    if (!request) {
      return;
    }

    this.loading.set(true);
    this.deliveryApi.create(request).subscribe({
      next: (delivery) => {
        this.success.set(`Dostawa ${delivery.deliveryNo} zostala utworzona`);
        this.resetForm();
        this.loadDeliveries();
      },
      error: (err) => this.error.set(err?.error?.message ?? 'Nie udalo sie utworzyc dostawy'),
      complete: () => this.loading.set(false)
    });
  }

  downloadInvoiceExcel(delivery: DeliveryResponseDto): void {
    this.deliveryApi.getInvoiceExcel(delivery.id).subscribe({
      next: (blob) => this.downloadBlob(blob, `delivery-invoice-${delivery.deliveryNo}.xlsx`),
      error: () => this.error.set('Nie udalo sie pobrac Excela z dostawy')
    });
  }

  private toRequest(): CreateDeliveryRequestDto | null {
    const supplierName = this.supplierName.trim();
    if (!this.supplierId && !supplierName) {
      this.error.set('Wybierz dostawce albo wpisz nazwe nowego dostawcy');
      return null;
    }

    const items: CreateDeliveryItemRequestDto[] = [];
    for (const item of this.items) {
      const mappedItem = this.toItemRequest(item);
      if (this.error()) {
        return null;
      }
      if (mappedItem) {
        items.push(mappedItem);
      }
    }

    if (items.length === 0) {
      this.error.set('Dodaj co najmniej jedna pozycje dostawy');
      return null;
    }

    return {
      deliveryNo: this.blankToNull(this.deliveryNo),
      externalDocumentNo: this.blankToNull(this.externalDocumentNo),
      supplierId: this.supplierId,
      supplierName: supplierName || null,
      supplierTaxId: this.blankToNull(this.supplierTaxId),
      supplierEmail: this.blankToNull(this.supplierEmail),
      supplierPhone: this.blankToNull(this.supplierPhone),
      receivedDate: this.receivedDate || null,
      notes: this.blankToNull(this.notes),
      items
    };
  }

  private toItemRequest(item: DeliveryItemForm): CreateDeliveryItemRequestDto | null {
    const productName = item.productName.trim();
    const batchNo = item.batchNo.trim();
    if (!productName || !batchNo || !item.quantity || item.quantity <= 0) {
      return null;
    }

    const barcode = item.barcode.trim();
    if (barcode && !/^\d{13}$/.test(barcode)) {
      this.error.set(`Kod kreskowy dla produktu ${productName} musi miec 13 cyfr EAN-13`);
      return null;
    }

    return {
      productName,
      barcode: barcode || null,
      batchNo,
      quantity: Number(item.quantity),
      expiryDate: item.expiryDate || null,
      purchasePrice: item.purchasePrice === null || item.purchasePrice === undefined ? null : Number(item.purchasePrice)
    };
  }

  private loadDictionaries(): void {
    this.productApi.getAll({ page: 0, size: 500, sort: 'name,asc' }).subscribe({
      next: (response) => this.products.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac produktow')
    });

    this.supplierApi.getAll({ page: 0, size: 500, sort: 'name,asc' }).subscribe({
      next: (response) => this.suppliers.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac dostawcow')
    });
  }

  private loadDeliveries(): void {
    this.deliveryApi.getAll({ page: 0, size: 10, sort: 'createdAt,desc' }).subscribe({
      next: (response) => this.deliveries.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac dostaw')
    });
  }

  private resetForm(): void {
    this.deliveryNo = '';
    this.externalDocumentNo = '';
    this.supplierId = null;
    this.supplierName = '';
    this.supplierTaxId = '';
    this.supplierEmail = '';
    this.supplierPhone = '';
    this.receivedDate = new Date().toISOString().slice(0, 10);
    this.notes = '';
    this.items = [this.emptyItem()];
  }

  private emptyItem(): DeliveryItemForm {
    return {
      productName: '',
      barcode: '',
      batchNo: '',
      quantity: 1,
      expiryDate: '',
      purchasePrice: null
    };
  }

  private blankToNull(value: string): string | null {
    const trimmed = value.trim();
    return trimmed ? trimmed : null;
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
