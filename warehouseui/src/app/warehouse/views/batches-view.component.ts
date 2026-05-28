import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ProductResponseDto, StockEntryResponseDto } from '../../models/dto';
import { ProductApiService, StockApiService } from '../../services/api';

type BatchDisplayStatus = 'OK' | 'UWAGA' | 'KRYTYCZNY' | 'ZAREZERWOWANA';

interface BatchRow extends StockEntryResponseDto {
  categoryName: string;
  unit: string;
  barcode: string;
  displayStatus: BatchDisplayStatus;
}

@Component({
  selector: 'app-batches-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Partie magazynowe</span>
        <span class="page-subtitle">// {{ filteredRows().length }} partii po filtrach</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="filter-bar stock-toolbar batches-toolbar">
          <input class="stock-search" type="text" placeholder="Szukaj produktu, partii, dostawcy lub kodu..." [(ngModel)]="search" />
          <select class="stock-select" [(ngModel)]="category">
            <option value="">Wszystkie kategorie</option>
            @for (item of categories(); track item) {
              <option [value]="item">{{ item }}</option>
            }
          </select>
          <select class="stock-select" [(ngModel)]="status">
            <option value="">Wszystkie statusy</option>
            <option value="OK">OK</option>
            <option value="UWAGA">Uwaga</option>
            <option value="KRYTYCZNY">Krytyczny</option>
            <option value="ZAREZERWOWANA">Zarezerwowana</option>
          </select>
          <input class="stock-search" type="date" [(ngModel)]="expiryFrom" />
          <input class="stock-search" type="date" [(ngModel)]="expiryTo" />
          <select class="stock-select" [(ngModel)]="pageSize" (change)="page = 0">
            <option [ngValue]="10">10 / strona</option>
            <option [ngValue]="25">25 / strona</option>
            <option [ngValue]="50">50 / strona</option>
          </select>
        </div>

        <div class="table-wrap batches-table-wrap">
          <table class="batches-table">
            <thead>
              <tr>
                <th>Produkt</th>
                <th>Kategoria</th>
                <th>Partia</th>
                <th>Na stanie</th>
                <th>Zarezerwowane</th>
                <th>Dostepne</th>
                <th>Wazna do</th>
                <th>Dostawca</th>
                <th>Wartosc</th>
                <th>Status</th>
                <th>Akcja</th>
              </tr>
            </thead>
            <tbody>
              @for (row of pagedRows(); track row.id) {
                <tr>
                  <td class="batch-product-cell">
                    <strong>{{ row.productName }}</strong>
                    <div class="mono dim">{{ row.barcode || '-' }}</div>
                  </td>
                  <td class="dim">{{ row.categoryName }}</td>
                  <td class="mono">{{ row.batchNo || '-' }}</td>
                  <td class="mono">{{ row.quantityCurrent }} {{ row.unit }}</td>
                  <td class="mono">{{ row.quantityReserved }} {{ row.unit }}</td>
                  <td class="mono">{{ row.quantityAvailable }} {{ row.unit }}</td>
                  <td class="mono" [class.text-danger]="row.displayStatus === 'KRYTYCZNY'" [class.text-warn]="row.displayStatus === 'UWAGA'">{{ row.expiryDate }}</td>
                  <td>{{ row.supplier || '-' }}</td>
                  <td class="mono">{{ entryValue(row) | number: '1.2-2' }} zl</td>
                  <td>
                    <span class="badge" [class.badge-ok]="row.displayStatus === 'OK'" [class.badge-warn]="row.displayStatus === 'UWAGA'" [class.badge-danger]="row.displayStatus === 'KRYTYCZNY'" [class.badge-navy]="row.displayStatus === 'ZAREZERWOWANA'">
                      {{ row.displayStatus }}
                    </span>
                  </td>
                  <td>
                    <button class="btn btn-ghost btn-sm" [disabled]="!canDispose(row)" (click)="dispose(row)">Utylizuj</button>
                  </td>
                </tr>
              }
              @if (pagedRows().length === 0) {
                <tr>
                  <td colspan="11" class="dim">Brak partii do wyswietlenia.</td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="pager">
          <button class="btn btn-ghost btn-sm" [disabled]="page === 0" (click)="previousPage()">Poprzednia</button>
          <span class="mono">Strona {{ page + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-ghost btn-sm" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
        </div>
      </div>
    </div>
  `
})
export class BatchesViewComponent implements OnInit {
  private readonly stockApi = inject(StockApiService);
  private readonly productApi = inject(ProductApiService);

  readonly entries = signal<StockEntryResponseDto[]>([]);
  readonly products = signal<ProductResponseDto[]>([]);
  readonly error = signal<string | null>(null);

  search = '';
  category = '';
  status: BatchDisplayStatus | '' = '';
  expiryFrom = '';
  expiryTo = '';
  page = 0;
  pageSize = 10;

  readonly productById = computed(() => new Map(this.products().map((product) => [product.id, product])));

  readonly rows = computed<BatchRow[]>(() => this.entries().map((entry) => {
    const product = this.productById().get(entry.productId);
    return {
      ...entry,
      categoryName: product?.categoryName ?? '-',
      unit: product?.unit ?? '',
      barcode: product?.barcode ?? '',
      displayStatus: this.resolveStatus(entry)
    };
  }));

  readonly categories = computed(() => Array.from(new Set(this.rows().map((row) => row.categoryName).filter(Boolean))).sort());

  filteredRows(): BatchRow[] {
    const query = this.search.trim().toLowerCase();
    return this.rows().filter((row) => {
      const matchesSearch = !query || [row.productName, row.batchNo, row.supplier, row.barcode]
        .some((value) => (value ?? '').toLowerCase().includes(query));
      const matchesCategory = !this.category || row.categoryName === this.category;
      const matchesStatus = !this.status || row.displayStatus === this.status;
      const matchesFrom = !this.expiryFrom || row.expiryDate >= this.expiryFrom;
      const matchesTo = !this.expiryTo || row.expiryDate <= this.expiryTo;
      return matchesSearch && matchesCategory && matchesStatus && matchesFrom && matchesTo;
    });
  }

  pagedRows(): BatchRow[] {
    const start = this.page * this.pageSize;
    return this.filteredRows().slice(start, start + this.pageSize);
  }

  totalPages(): number {
    return Math.max(1, Math.ceil(this.filteredRows().length / this.pageSize));
  }

  ngOnInit(): void {
    this.load();
  }

  previousPage(): void {
    this.page = Math.max(0, this.page - 1);
  }

  nextPage(): void {
    this.page = Math.min(this.totalPages() - 1, this.page + 1);
  }

  entryValue(row: BatchRow): number {
    return row.quantityCurrent * row.purchasePrice;
  }

  canDispose(row: BatchRow): boolean {
    return this.isExpired(row.expiryDate) && row.quantityCurrent > 0 && row.quantityReserved === 0;
  }

  dispose(row: BatchRow): void {
    this.stockApi.disposeEntry(row.id, { reason: `Expired batch ${row.batchNo ?? row.id}` }).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nie udalo sie zutylizowac partii')
    });
  }

  private load(): void {
    this.error.set(null);
    this.stockApi.getEntries({ page: 0, size: 1000, sort: 'expiryDate,asc' }).subscribe({
      next: (response) => this.entries.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac partii')
    });
    this.productApi.getAll({ page: 0, size: 1000, sort: 'name,asc' }).subscribe({
      next: (response) => this.products.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac produktow')
    });
  }

  private resolveStatus(entry: StockEntryResponseDto): BatchDisplayStatus {
    if (entry.quantityReserved > 0) {
      return 'ZAREZERWOWANA';
    }
    if (this.isExpired(entry.expiryDate)) {
      return 'KRYTYCZNY';
    }
    if (this.daysToExpiry(entry.expiryDate) <= 7) {
      return 'UWAGA';
    }
    return 'OK';
  }

  private isExpired(date: string): boolean {
    return this.daysToExpiry(date) < 0;
  }

  private daysToExpiry(date: string): number {
    const today = new Date();
    today.setHours(0, 0, 0, 0);
    const expiry = new Date(`${date}T00:00:00`);
    return Math.ceil((expiry.getTime() - today.getTime()) / 86_400_000);
  }
}