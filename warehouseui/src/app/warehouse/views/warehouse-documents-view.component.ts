import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import {
  CreateWarehouseDocumentItemRequestDto,
  WarehouseDocumentResponseDto,
  WarehouseDocumentStatus,
  WarehouseDocumentType,
  WarehouseLocationResponseDto
} from '../../models/dto';
import { WarehouseDocumentApiService, WarehouseLocationApiService } from '../../services/api';

const EAN_13_REGEXP = /^\d{13}$/;

@Component({
  selector: 'app-warehouse-documents-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Dokumenty magazynowe</span>
        <span class="page-subtitle">// PZ WZ MM RW PW</span>
      </div>

      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }
        @if (success()) { <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div> }

        <div class="report-grid">
          <div class="form-card">
            <div class="report-card-label">Nowy dokument</div>
            <div class="form-grid" style="margin-top:12px">
              <div class="form-group">
                <label>Typ</label>
                <select [(ngModel)]="type">
                  <option value="PZ">PZ - przyjecie zewnetrzne</option>
                  <option value="WZ">WZ - wydanie zewnetrzne</option>
                  <option value="MM">MM - przesuniecie magazynowe</option>
                  <option value="RW">RW - rozchod wewnetrzny</option>
                  <option value="PW">PW - przychod wewnetrzny</option>
                </select>
              </div>
              <div class="form-group">
                <label>Kontrahent / powod</label>
                <input [(ngModel)]="counterparty" placeholder="np. Dostawca albo klient" />
              </div>
              <div class="form-group">
                <label>Lokalizacja docelowa</label>
                <select [(ngModel)]="targetLocationId">
                  <option [ngValue]="null">Brak</option>
                  @for (location of locations(); track location.id) {
                    <option [ngValue]="location.id">{{ location.code }}</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label>Notatka</label>
                <input [(ngModel)]="notes" placeholder="opis dokumentu" />
              </div>
            </div>

            <hr class="sidebar-divider" />
            <div class="report-card-label">Pozycje</div>
            <div class="filter-bar" style="margin-top:12px">
              <input class="filter-input" [(ngModel)]="itemBarcode" placeholder="Skanuj kod kreskowy" />
              <input class="filter-input" [(ngModel)]="itemBatchNo" placeholder="Nr partii" />
              <input class="filter-input" type="number" min="1" [(ngModel)]="itemQuantity" placeholder="Ilosc" />
              <input class="filter-input" type="date" [(ngModel)]="itemExpiryDate" />
              <input class="filter-input" type="number" min="0" step="0.01" [(ngModel)]="itemPurchasePrice" placeholder="Cena" />
              <input class="filter-input" type="number" [(ngModel)]="itemStockEntryId" placeholder="ID partii dla MM" />
              <button class="btn btn-ghost" (click)="addItem()">Dodaj</button>
            </div>

            <div class="table-wrap" style="margin-top:12px">
              <table>
                <thead><tr><th>Kod</th><th>Partia</th><th>Ilosc</th><th>Data wazn.</th><th>Cena</th><th>Partia ID</th><th></th></tr></thead>
                <tbody>
                  @for (item of draftItems; track $index) {
                    <tr>
                      <td class="mono">{{ item.barcode || '-' }}</td>
                      <td class="mono">{{ item.batchNo || '-' }}</td>
                      <td class="mono">{{ item.quantity }}</td>
                      <td class="mono">{{ item.expiryDate || '-' }}</td>
                      <td class="mono">{{ item.purchasePrice ?? '-' }}</td>
                      <td class="mono">{{ item.stockEntryId ?? '-' }}</td>
                      <td><button class="btn btn-ghost btn-sm" (click)="removeItem($index)">Usun</button></td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>

            <div class="btn-row" style="margin-top:14px">
              <button class="btn btn-primary" [disabled]="draftItems.length === 0 || loading()" (click)="create()">Utworz draft</button>
            </div>
          </div>
        </div>

        <div class="filter-bar">
          <select class="filter-select" [(ngModel)]="filterType" (change)="load()">
            <option value="ALL">Wszystkie typy</option>
            <option value="PZ">PZ</option><option value="WZ">WZ</option><option value="MM">MM</option><option value="RW">RW</option><option value="PW">PW</option>
          </select>
          <select class="filter-select" [(ngModel)]="filterStatus" (change)="load()">
            <option value="ALL">Wszystkie statusy</option>
            <option value="DRAFT">Szkic</option><option value="COMPLETED">Zakonczony</option><option value="CANCELLED">Anulowany</option>
          </select>
        </div>

        <div class="table-wrap">
          <table>
            <thead><tr><th>Numer</th><th>Typ</th><th>Status</th><th>Data</th><th>Pozycji</th><th>Kontrahent</th><th>Akcje</th></tr></thead>
            <tbody>
              @for (doc of documents(); track doc.id) {
                <tr>
                  <td class="mono">{{ doc.documentNo }}</td>
                  <td>{{ doc.type }}</td>
                  <td><span class="badge" [ngClass]="statusClass(doc.status)">{{ statusLabel(doc.status) }}</span></td>
                  <td class="mono">{{ doc.issuedAt | date:'yyyy-MM-dd HH:mm' }}</td>
                  <td class="mono">{{ doc.items.length }}</td>
                  <td>{{ doc.counterparty || '-' }}</td>
                  <td class="action-cell">
                    <button class="btn btn-ghost btn-sm" [disabled]="doc.status !== 'DRAFT'" (click)="complete(doc)">Zakoncz</button>
                    <button class="btn btn-ghost btn-sm" [disabled]="doc.status !== 'DRAFT'" (click)="cancel(doc)">Anuluj</button>
                    <button class="btn btn-ghost btn-sm" (click)="openPdf(doc)">PDF</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `
})
export class WarehouseDocumentsViewComponent implements OnInit {
  private readonly api = inject(WarehouseDocumentApiService);
  private readonly locationApi = inject(WarehouseLocationApiService);

  readonly documents = signal<WarehouseDocumentResponseDto[]>([]);
  readonly locations = signal<WarehouseLocationResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly loading = signal(false);

  type: WarehouseDocumentType = 'PZ';
  counterparty = '';
  notes = '';
  targetLocationId: number | null = null;
  filterType: WarehouseDocumentType | 'ALL' = 'ALL';
  filterStatus: WarehouseDocumentStatus | 'ALL' = 'ALL';

  draftItems: CreateWarehouseDocumentItemRequestDto[] = [];
  itemBarcode = '';
  itemBatchNo = '';
  itemQuantity = 1;
  itemExpiryDate = '';
  itemPurchasePrice = 0;
  itemStockEntryId: number | null = null;

  ngOnInit(): void {
    this.load();
    this.locationApi.getAll({ page: 0, size: 200 }).subscribe({ next: (response) => this.locations.set(response.content) });
  }

  load(): void {
    this.api.getAll({ page: 0, size: 50, sort: 'createdAt,desc', type: this.filterType === 'ALL' ? undefined : this.filterType, status: this.filterStatus === 'ALL' ? undefined : this.filterStatus })
      .subscribe({ next: (response) => this.documents.set(response.content), error: () => this.error.set('Nie udalo sie pobrac dokumentow') });
  }

  addItem(): void {
    const barcode = this.itemBarcode.trim();
    if (!barcode && !this.itemStockEntryId) {
      this.error.set('Podaj kod kreskowy albo ID partii');
      return;
    }
    if (barcode && !EAN_13_REGEXP.test(barcode)) {
      this.error.set('Kod kreskowy musi mieć dokładnie 13 cyfr EAN-13');
      return;
    }
    this.draftItems = [...this.draftItems, {
      barcode: barcode || null,
      batchNo: this.itemBatchNo.trim() || null,
      quantity: Number(this.itemQuantity),
      expiryDate: this.itemExpiryDate || null,
      purchasePrice: this.itemPurchasePrice || 0,
      stockEntryId: this.itemStockEntryId || null,
      targetLocationId: this.targetLocationId
    }];
    this.itemBarcode = '';
    this.itemBatchNo = '';
    this.itemQuantity = 1;
    this.itemExpiryDate = '';
    this.itemPurchasePrice = 0;
    this.itemStockEntryId = null;
  }

  removeItem(index: number): void {
    this.draftItems = this.draftItems.filter((_, i) => i !== index);
  }

  create(): void {
    this.loading.set(true);
    this.error.set(null);
    this.api.create({ type: this.type, counterparty: this.counterparty || null, targetLocationId: this.targetLocationId, notes: this.notes || null, items: this.draftItems })
      .subscribe({
        next: () => { this.success.set('Dokument utworzony jako draft'); this.draftItems = []; this.load(); },
        error: () => this.error.set('Nie udalo sie utworzyc dokumentu'),
        complete: () => this.loading.set(false)
      });
  }

  complete(doc: WarehouseDocumentResponseDto): void {
    this.api.complete(doc.id).subscribe({ next: () => { this.success.set('Dokument zakonczony'); this.load(); }, error: () => this.error.set('Nie udalo sie zakonczyc dokumentu') });
  }

  cancel(doc: WarehouseDocumentResponseDto): void {
    this.api.cancel(doc.id).subscribe({ next: () => { this.success.set('Dokument anulowany'); this.load(); }, error: () => this.error.set('Nie udalo sie anulowac dokumentu') });
  }

  openPdf(doc: WarehouseDocumentResponseDto): void {
    this.api.getPdf(doc.id).subscribe({
      next: (blob) => this.openBlob(blob),
      error: () => this.error.set('Nie udalo sie pobrac PDF dokumentu')
    });
  }

  statusLabel(status: WarehouseDocumentStatus): string {
    return status === 'DRAFT' ? 'Szkic' : status === 'COMPLETED' ? 'Zakonczony' : 'Anulowany';
  }

  statusClass(status: WarehouseDocumentStatus): string {
    return status === 'COMPLETED' ? 'badge-ok' : status === 'CANCELLED' ? 'badge-danger' : 'badge-warn';
  }

  private openBlob(blob: Blob): void {
    const url = URL.createObjectURL(blob);
    window.open(url, '_blank');
    setTimeout(() => URL.revokeObjectURL(url), 10_000);
  }
}
