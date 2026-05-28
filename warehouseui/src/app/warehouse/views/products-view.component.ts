import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';

import { ProductResponseDto } from '../../models/dto';
import { ProductApiService } from '../../services/api';

@Component({
  selector: 'app-products-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Produkty</span>
        <span class="page-subtitle">// {{ totalElements() }} SKU</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="filter-bar">
          <input class="filter-input" type="text" placeholder="Szukaj produktu lub kodu..." [value]="searchTerm()" (input)="onSearch($event)" />
          <select class="filter-select" [value]="categoryFilter()" (change)="onCategoryChange($event)">
            <option value="ALL">Wszystkie kategorie</option>
            @for (category of categories(); track category) {
              <option [value]="category">{{ category }}</option>
            }
          </select>
          <select class="filter-select" [value]="pageSize()" (change)="onPageSizeChange($event)">
            <option [value]="10">10 / strona</option>
            <option [value]="25">25 / strona</option>
            <option [value]="50">50 / strona</option>
          </select>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th><button class="th-button" (click)="sortBy('name')">Produkt</button></th>
                <th><button class="th-button" (click)="sortBy('category.name')">Kategoria</button></th>
                <th>Jednostka</th>
                <th>Kod kreskowy</th>
                <th>Obecna ilość</th>
                <th>Min. stan</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (product of filteredProducts(); track product.id) {
                <tr>
                  <td>{{ product.name }}</td>
                  <td class="dim">{{ product.categoryName }}</td>
                  <td class="mono">{{ product.unit }}</td>
                  <td class="mono">{{ product.barcode }}</td>
                  <td class="mono">{{ product.quantityAvailable }} {{ product.unit }}</td>
                  <td class="mono">{{ product.minStockLevel }} {{ product.unit }}</td>
                  <td><span class="badge" [class.badge-ok]="product.active" [class.badge-danger]="!product.active">{{ product.active ? 'Aktywny' : 'Nieaktywny' }}</span></td>
                </tr>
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
export class ProductsViewComponent implements OnInit {
  private readonly productApi = inject(ProductApiService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(1);
  readonly sort = signal('name,asc');
  readonly searchTerm = signal('');
  readonly categoryFilter = signal('ALL');

  readonly categories = computed(() => Array.from(new Set(this.products().map((p) => p.categoryName))).sort());

  readonly filteredProducts = computed(() => {
    const phrase = this.searchTerm().trim().toLowerCase();
    return this.products().filter((product) => {
      const textMatch = !phrase || product.name.toLowerCase().includes(phrase) || product.barcode.toLowerCase().includes(phrase);
      const categoryMatch = this.categoryFilter() === 'ALL' || product.categoryName === this.categoryFilter();
      return textMatch && categoryMatch;
    });
  });

  ngOnInit(): void {
    this.load();
  }

  onSearch(event: Event): void {
    this.searchTerm.set((event.target as HTMLInputElement).value);
  }

  onCategoryChange(event: Event): void {
    this.categoryFilter.set((event.target as HTMLSelectElement).value);
  }

  onPageSizeChange(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(0);
    this.load();
  }

  sortBy(field: string): void {
    const [currentField, direction] = this.sort().split(',');
    const nextDirection = currentField === field && direction === 'asc' ? 'desc' : 'asc';
    this.sort.set(`${field},${nextDirection}`);
    this.load();
  }

  previousPage(): void {
    this.page.update((page) => Math.max(0, page - 1));
    this.load();
  }

  nextPage(): void {
    this.page.update((page) => page + 1);
    this.load();
  }

  private load(): void {
    this.productApi.getAll({ page: this.page(), size: this.pageSize(), sort: this.sort() }).subscribe({
      next: (response) => {
        this.products.set(response.content);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(Math.max(1, response.totalPages));
      },
      error: () => this.error.set('Nie udało się pobrać produktów')
    });
  }
}
