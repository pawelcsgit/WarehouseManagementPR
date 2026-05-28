import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { ProductApiService, StockApiService } from '../../services/api';
import { ProductResponseDto, UnitType } from '../../models/dto';
import { StockRow } from '../warehouse.models';
import { formatDate, formatPln } from '../warehouse-view-utils';

interface StockAggregate {
  productId: number;
  productName: string;
  category: string;
  totalQuantity: number;
  reservedQuantity: number;
  availableQuantity: number;
  batches: number;
  oldestBatchDate: string;
  valuePln: number;
  status: 'OK' | 'UWAGA' | 'KRYTYCZNY';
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
            placeholder="Szukaj produktu lub kodu..."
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

          <select class="stock-select filter-select" [value]="pageSize()" (change)="onPageSizeChange($event)">
            <option [value]="10">10 / strona</option>
            <option [value]="25">25 / strona</option>
            <option [value]="50">50 / strona</option>
          </select>
        </div>

        <div class="table-wrap">
          <table>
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
              @for (row of pagedRows(); track row.product) {
                <tr>
                  <td>{{ row.product }}</td>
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
              }
            </tbody>
          </table>
        </div>
        <div class="pager">
          <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
          <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
        </div>
      </div>
    </div>
  `
})
export class StockViewComponent implements OnInit {
  private readonly stockApi = inject(StockApiService);
  private readonly productApi = inject(ProductApiService);

  readonly rows = signal<StockRow[]>([]);
  readonly error = signal<string | null>(null);
  readonly totalBatches = signal(0);

  readonly searchTerm = signal('');
  readonly categoryFilter = signal('ALL');
  readonly statusFilter = signal<'ALL' | 'OK' | 'UWAGA' | 'KRYTYCZNY'>('ALL');
  readonly page = signal(0);
  readonly pageSize = signal(10);

  readonly categories = computed(() => {
    const set = new Set(this.rows().map((row) => row.category));
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  });

  readonly filteredRows = computed(() => {
    const phrase = this.searchTerm().trim().toLowerCase();

    return this.rows().filter((row) => {
      const matchesText = phrase.length === 0
        || row.product.toLowerCase().includes(phrase)
        || row.category.toLowerCase().includes(phrase);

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
    this.statusFilter.set(select.value as 'ALL' | 'OK' | 'UWAGA' | 'KRYTYCZNY');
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

  private load(): void {
    forkJoin({
      entries: this.stockApi.getEntries({ page: 0, size: 1000 }),
      products: this.productApi.getAll({ page: 0, size: 1000 })
    }).subscribe({
      next: ({ entries, products }) => {
        this.totalBatches.set(entries.totalElements);

        const productsById = new Map<number, ProductResponseDto>(
          products.content.map((p) => [p.id, p])
        );

        const grouped = new Map<number, StockAggregate>();
        const today = new Date();

        for (const entry of entries.content) {
          const currentQty = entry.quantityCurrent ?? 0;
          const reservedQty = entry.quantityReserved ?? 0;
          const availableQty = entry.quantityAvailable ?? Math.max(0, currentQty - reservedQty);
          if (currentQty <= 0 && reservedQty <= 0) {
            continue;
          }

          const product = productsById.get(entry.productId);
          const current = grouped.get(entry.productId);
          const expiryDate = entry.expiryDate;
          const category = product?.categoryName ?? '-';
          const value = currentQty * (entry.purchasePrice ?? 0);

          if (!current) {
            grouped.set(entry.productId, {
              productId: entry.productId,
              productName: entry.productName,
              category,
              totalQuantity: currentQty,
              reservedQuantity: reservedQty,
              availableQuantity: availableQty,
              batches: 1,
              oldestBatchDate: expiryDate,
              valuePln: value,
              status: this.resolveStatus(expiryDate, today)
            });
            continue;
          }

          current.totalQuantity += currentQty;
          current.reservedQuantity += reservedQty;
          current.availableQuantity += availableQty;
          current.batches += 1;
          current.valuePln += value;

          if (new Date(expiryDate) < new Date(current.oldestBatchDate)) {
            current.oldestBatchDate = expiryDate;
          }

          const status = this.resolveStatus(expiryDate, today);
          current.status = this.maxSeverity(current.status, status);
        }

        const mapped = Array.from(grouped.values())
          .map((item) => {
            const product = productsById.get(item.productId);
            return {
              product: item.productName,
              category: item.category,
              totalQuantity: `${item.totalQuantity} ${this.unitLabel(product?.unit)}`,
              reservedQuantity: `${item.reservedQuantity} ${this.unitLabel(product?.unit)}`,
              availableQuantity: `${item.availableQuantity} ${this.unitLabel(product?.unit)}`,
              batches: item.batches,
              oldestBatchDate: formatDate(item.oldestBatchDate),
              valuePln: formatPln(item.valuePln),
              status: item.status
            } satisfies StockRow;
          })
          .sort((a, b) => a.product.localeCompare(b.product));

        this.rows.set(mapped);
      },
      error: () => this.error.set('Nie udało się pobrać stanu magazynu')
    });
  }

  private resolveStatus(expiryDateRaw: string, today: Date): 'OK' | 'UWAGA' | 'KRYTYCZNY' {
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

  private maxSeverity(
    left: 'OK' | 'UWAGA' | 'KRYTYCZNY',
    right: 'OK' | 'UWAGA' | 'KRYTYCZNY'
  ): 'OK' | 'UWAGA' | 'KRYTYCZNY' {
    const weight: Record<'OK' | 'UWAGA' | 'KRYTYCZNY', number> = {
      OK: 1,
      UWAGA: 2,
      KRYTYCZNY: 3
    };

    return weight[left] >= weight[right] ? left : right;
  }

  statusLabel(status: 'OK' | 'UWAGA' | 'KRYTYCZNY'): string {
    if (status === 'KRYTYCZNY') {
      return 'Krytyczny';
    }
    if (status === 'UWAGA') {
      return 'Uwaga';
    }
    return 'OK';
  }

  oldestDateColor(status: 'OK' | 'UWAGA' | 'KRYTYCZNY'): string {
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
