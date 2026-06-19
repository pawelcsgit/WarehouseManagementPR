import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { ProductApiService, StockApiService } from '../../services/api';
import { ProductResponseDto, StockEntryResponseDto, UnitType } from '../../models/dto';
import { formatDate, formatPln } from '../warehouse-view-utils';

type StockStatus = 'OK' | 'UWAGA' | 'KRYTYCZNY';

interface StockBatchRow {
  id: number;
  batchNo: string;
  quantityInitial: string;
  quantityCurrent: string;
  quantityReserved: string;
  quantityAvailable: string;
  expiryDate: string;
  receivedDate: string;
  supplier: string;
  locationCode: string;
  status: string;
  purchasePrice: string;
  valuePln: string;
  rowStatus: StockStatus;
}

interface StockDisplayRow {
  productId: number;
  product: string;
  barcode: string;
  category: string;
  totalQuantity: string;
  reservedQuantity: string;
  availableQuantity: string;
  batches: number;
  oldestBatchDate: string;
  valuePln: string;
  status: StockStatus;
  batchRows: StockBatchRow[];
  searchText: string;
}

interface StockAggregate {
  productId: number;
  productName: string;
  barcode: string;
  category: string;
  unit: UnitType | undefined;
  totalQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  batches: number;
  oldestBatchDate: string;
  valuePln: number;
  status: StockStatus;
  batchRows: StockBatchRow[];
}

@Component({
  selector: 'app-stock-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Stan magazynu</span>
        <span class="page-subtitle">// {{ totalBatches() }} aktywnych partii</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="stock-toolbar filter-bar">
          <input
            class="stock-search filter-input"
            type="text"
            placeholder="Szukaj produktu, kodu, partii, dostawcy lub lokalizacji..."
            [value]="searchTerm()"
            (input)="onSearch($event)"
          />

          <select class="stock-select filter-select" [value]="categoryFilter()" (change)="onCategoryChange($event)">
            <option value="ALL">Wszystkie kategorie</option>
            @for (category of categories(); track category) {
              <option [value]="category">{{ category }}</option>
            }
          </select>

          <select class="stock-select filter-select" [value]="statusFilter()" (change)="onStatusChange($event)">
            <option value="ALL">Wszystkie statusy</option>
            <option value="OK">OK</option>
            <option value="UWAGA">Uwaga</option>
            <option value="KRYTYCZNY">Krytyczny</option>
          </select>

          <select class="stock-select stock-page-size-select filter-select" [value]="pageSize()" (change)="onPageSizeChange($event)">
            <option [value]="10">10 / strona</option>
            <option [value]="25">25 / strona</option>
            <option [value]="50">50 / strona</option>
          </select>
        </div>

        <div class="table-wrap stock-table-wrap">
          <table class="stock-table">
            <thead>
              <tr>
                <th>Produkt</th>
                <th>Kategoria</th>
                <th>Na stanie</th>
                <th>Zarezerwowane</th>
                <th>Dostępne</th>
                <th>Partii</th>
                <th>Najstarsza partia</th>
                <th>Wartość (PLN)</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (row of pagedRows(); track row.productId) {
                <tr class="stock-product-row" [class.row-expanded]="isExpanded(row.productId)">
                  <td>
                    <div class="stock-product-cell">
                      <button
                        class="stock-expand-btn"
                        type="button"
                        [class.expanded]="isExpanded(row.productId)"
                        [disabled]="row.batches === 0"
                        title="Pokaż partie produktu"
                        (click)="toggleExpanded(row.productId); $event.stopPropagation()"
                      >›</button>
                      <div class="stock-product-name">
                        <strong>{{ row.product }}</strong>
                        <div class="mono dim">{{ row.barcode }}</div>
                      </div>
                    </div>
                  </td>
                  <td class="dim">{{ row.category }}</td>
                  <td class="mono">{{ row.totalQuantity }}</td>
                  <td class="mono">{{ row.reservedQuantity }}</td>
                  <td class="mono">{{ row.availableQuantity }}</td>
                  <td class="mono dim">{{ row.batches }}</td>
                  <td class="mono" [style.color]="oldestDateColor(row.status)">{{ row.oldestBatchDate }}</td>
                  <td class="mono">{{ row.valuePln }}</td>
                  <td>
                    <span class="badge" [class.badge-danger]="row.status === 'KRYTYCZNY'" [class.badge-warn]="row.status === 'UWAGA'" [class.badge-ok]="row.status === 'OK'">
                      {{ statusLabel(row.status) }}
                    </span>
                  </td>
                </tr>

                @if (isExpanded(row.productId)) {
                  <tr class="stock-batches-row">
                    <td colspan="9">
                      <div class="stock-batches-panel">
                        <div class="stock-batches-header">
                          <strong>Partie produktu</strong>
                          <span class="mono dim">{{ row.batches }} partii</span>
                        </div>
                        <table class="stock-batches-detail">
                          <thead>
                            <tr>
                              <th>Partia</th>
                              <th>Na stanie</th>
                              <th>Zarezerwowane</th>
                              <th>Dostępne</th>
                              <th>Ważna do</th>
                              <th>Przyjęto</th>
                              <th>Dostawca</th>
                              <th>Lokalizacja</th>
                              <th>Status</th>
                              <th>Wartość</th>
                            </tr>
                          </thead>
                          <tbody>
                            @for (batch of row.batchRows; track batch.id) {
                              <tr>
                                <td class="mono">{{ batch.batchNo }}</td>
                                <td class="mono">{{ batch.quantityCurrent }}</td>
                                <td class="mono">{{ batch.quantityReserved }}</td>
                                <td class="mono">{{ batch.quantityAvailable }}</td>
                                <td class="mono" [style.color]="oldestDateColor(batch.rowStatus)">{{ batch.expiryDate }}</td>
                                <td class="mono dim">{{ batch.receivedDate }}</td>
                                <td>{{ batch.supplier }}</td>
                                <td class="mono">{{ batch.locationCode }}</td>
                                <td><span class="badge" [class.badge-danger]="batch.rowStatus === 'KRYTYCZNY'" [class.badge-warn]="batch.rowStatus === 'UWAGA'" [class.badge-ok]="batch.rowStatus === 'OK'">{{ batch.status }}</span></td>
                                <td class="mono">{{ batch.valuePln }}</td>
                              </tr>
                            }
                          </tbody>
                        </table>
                      </div>
                    </td>
                  </tr>
                }
              }
            </tbody>
          </table>
        </div>
        <div class="pager">
          <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
          <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Następna</button>
        </div>
      </div>
    </div>
  `
})
export class StockViewComponent implements OnInit {
  private readonly stockApi = inject(StockApiService);
  private readonly productApi = inject(ProductApiService);

  readonly rows = signal<StockDisplayRow[]>([]);
  readonly error = signal<string | null>(null);
  readonly totalBatches = signal(0);
  readonly expandedProductIds = signal<Set<number>>(new Set());

  readonly searchTerm = signal('');
  readonly categoryFilter = signal('ALL');
  readonly statusFilter = signal<'ALL' | StockStatus>('ALL');
  readonly page = signal(0);
  readonly pageSize = signal(10);

  readonly categories = computed(() => {
    const set = new Set(this.rows().map((row) => row.category));
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  });

  readonly filteredRows = computed(() => {
    const phrase = this.searchTerm().trim().toLowerCase();

    return this.rows().filter((row) => {
      const matchesText = phrase.length === 0 || row.searchText.includes(phrase);
      const matchesCategory = this.categoryFilter() === 'ALL' || row.category === this.categoryFilter();
      const matchesStatus = this.statusFilter() === 'ALL' || row.status === this.statusFilter();

      return matchesText && matchesCategory && matchesStatus;
    });
  });

  readonly totalPages = computed(() => Math.max(1, Math.ceil(this.filteredRows().length / this.pageSize())));

  readonly pagedRows = computed(() => {
    const start = this.page() * this.pageSize();
    return this.filteredRows().slice(start, start + this.pageSize());
  });

  ngOnInit(): void {
    this.load();
  }

  onSearch(event: Event): void {
    const input = event.target as HTMLInputElement;
    this.searchTerm.set(input.value);
    this.page.set(0);
  }

  onCategoryChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.categoryFilter.set(select.value);
    this.page.set(0);
  }

  onStatusChange(event: Event): void {
    const select = event.target as HTMLSelectElement;
    this.statusFilter.set(select.value as 'ALL' | StockStatus);
    this.page.set(0);
  }

  onPageSizeChange(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(0);
  }

  previousPage(): void {
    this.page.update((page) => Math.max(0, page - 1));
  }

  nextPage(): void {
    this.page.update((page) => page + 1);
  }

  toggleExpanded(productId: number): void {
    this.expandedProductIds.update((current) => {
      const next = new Set(current);
      if (next.has(productId)) {
        next.delete(productId);
      } else {
        next.add(productId);
      }
      return next;
    });
  }

  isExpanded(productId: number): boolean {
    return this.expandedProductIds().has(productId);
  }

  private load(): void {
    forkJoin({
      entries: this.stockApi.getEntries({ page: 0, size: 1000 }),
      products: this.productApi.getAll({ page: 0, size: 1000 })
    }).subscribe({
      next: ({ entries, products }) => {
        const productsById = new Map<number, ProductResponseDto>(
          products.content.map((p) => [p.id, p])
        );

        const activeEntries = entries.content.filter((entry) => this.hasPhysicalOrReservedStock(entry));
        this.totalBatches.set(activeEntries.length);

        const grouped = new Map<number, StockAggregate>();
        const today = new Date();

        for (const entry of activeEntries) {
          const product = productsById.get(entry.productId);
          const currentQty = entry.quantityCurrent ?? 0;
          const reservedQty = entry.quantityReserved ?? 0;
          const availableQty = entry.quantityAvailable ?? Math.max(0, currentQty - reservedQty);
          const expiryDate = entry.expiryDate;
          const category = product?.categoryName ?? '-';
          const unit = product?.unit;
          const value = currentQty * (entry.purchasePrice ?? 0);
          const batchStatus = this.resolveStatus(expiryDate, today);
          const batchRow = this.toBatchRow(entry, unit, value, batchStatus);

          const current = grouped.get(entry.productId);
          if (!current) {
            grouped.set(entry.productId, {
              productId: entry.productId,
              productName: entry.productName,
              barcode: product?.barcode ?? '-',
              category,
              unit,
              totalQuantity: currentQty,
              reservedQuantity: reservedQty,
              availableQuantity: availableQty,
              batches: 1,
              oldestBatchDate: expiryDate,
              valuePln: value,
              status: batchStatus,
              batchRows: [batchRow]
            });
            continue;
          }

          current.totalQuantity += currentQty;
          current.reservedQuantity += reservedQty;
          current.availableQuantity += availableQty;
          current.batches += 1;
          current.valuePln += value;
          current.batchRows.push(batchRow);

          if (new Date(expiryDate) < new Date(current.oldestBatchDate)) {
            current.oldestBatchDate = expiryDate;
          }

          current.status = this.maxSeverity(current.status, batchStatus);
        }

        const mapped = Array.from(grouped.values())
          .map((item) => this.toDisplayRow(item))
          .sort((a, b) => a.product.localeCompare(b.product));

        this.rows.set(mapped);
      },
      error: () => this.error.set('Nie udało się pobrać stanu magazynu')
    });
  }

  private hasPhysicalOrReservedStock(entry: StockEntryResponseDto): boolean {
    return (entry.quantityCurrent ?? 0) > 0 || (entry.quantityReserved ?? 0) > 0;
  }

  private toBatchRow(entry: StockEntryResponseDto, unit: UnitType | undefined, value: number, rowStatus: StockStatus): StockBatchRow {
    return {
      id: entry.id,
      batchNo: entry.batchNo ?? '-',
      quantityInitial: `${entry.quantityInitial ?? 0} ${this.unitLabel(unit)}`,
      quantityCurrent: `${entry.quantityCurrent ?? 0} ${this.unitLabel(unit)}`,
      quantityReserved: `${entry.quantityReserved ?? 0} ${this.unitLabel(unit)}`,
      quantityAvailable: `${entry.quantityAvailable ?? 0} ${this.unitLabel(unit)}`,
      expiryDate: formatDate(entry.expiryDate),
      receivedDate: formatDate(entry.receivedDate),
      supplier: entry.supplierName || entry.supplier || '-',
      locationCode: entry.locationCode || '-',
      status: entry.status ?? this.statusLabel(rowStatus),
      purchasePrice: formatPln(entry.purchasePrice ?? 0),
      valuePln: formatPln(value),
      rowStatus
    };
  }

  private toDisplayRow(item: StockAggregate): StockDisplayRow {
    item.batchRows.sort((a, b) => a.expiryDate.localeCompare(b.expiryDate));
    const unit = this.unitLabel(item.unit);
    const searchText = [
      item.productName,
      item.barcode,
      item.category,
      ...item.batchRows.flatMap((batch) => [batch.batchNo, batch.supplier, batch.locationCode, batch.status])
    ].join(' ').toLowerCase();

    return {
      productId: item.productId,
      product: item.productName,
      barcode: item.barcode,
      category: item.category,
      totalQuantity: `${item.totalQuantity} ${unit}`,
      reservedQuantity: `${item.reservedQuantity} ${unit}`,
      availableQuantity: `${item.availableQuantity} ${unit}`,
      batches: item.batches,
      oldestBatchDate: formatDate(item.oldestBatchDate),
      valuePln: formatPln(item.valuePln),
      status: item.status,
      batchRows: item.batchRows,
      searchText
    };
  }

  private resolveStatus(expiryDateRaw: string, today: Date): StockStatus {
    const expiry = new Date(expiryDateRaw);
    const millisInDay = 24 * 60 * 60 * 1000;
    const diffDays = Math.floor((expiry.getTime() - today.getTime()) / millisInDay);

    if (diffDays < 0) {
      return 'KRYTYCZNY';
    }

    if (diffDays <= 7) {
      return 'UWAGA';
    }

    return 'OK';
  }

  private maxSeverity(left: StockStatus, right: StockStatus): StockStatus {
    const weight: Record<StockStatus, number> = {
      OK: 1,
      UWAGA: 2,
      KRYTYCZNY: 3
    };

    return weight[left] >= weight[right] ? left : right;
  }

  statusLabel(status: StockStatus): string {
    if (status === 'KRYTYCZNY') {
      return 'Krytyczny';
    }
    if (status === 'UWAGA') {
      return 'Uwaga';
    }
    return 'OK';
  }

  oldestDateColor(status: StockStatus): string {
    if (status === 'KRYTYCZNY') {
      return 'var(--danger)';
    }
    if (status === 'UWAGA') {
      return 'var(--warn)';
    }
    return 'var(--ok)';
  }

  private unitLabel(unit: UnitType | undefined): string {
    if (unit === 'KG') {
      return 'kg';
    }
    if (unit === 'L') {
      return 'l';
    }
    return 'szt.';
  }
}