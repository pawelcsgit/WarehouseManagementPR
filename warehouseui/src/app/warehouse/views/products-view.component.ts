import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { CategoryResponseDto, CreateProductRequestDto, ProductResponseDto, UnitType, WarehouseLocationResponseDto } from '../../models/dto';
import { CategoryApiService, ProductApiService, WarehouseLocationApiService } from '../../services/api';
import { AuthSessionService } from '../../identity/auth/auth-session.service';

const EAN_13_REGEXP = /^\d{13}$/;

@Component({
  selector: 'app-products-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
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
        @if (success()) {
          <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div>
        }

        <div class="filter-bar products-toolbar">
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
          @if (canCreateProduct()) {
            <button class="btn btn-primary" type="button" (click)="toggleCreateForm()">
              {{ showCreateForm() ? 'Ukryj formularz' : 'Dodaj produkt' }}
            </button>
          }
        </div>

        @if (showCreateForm()) {
          <section class="panel product-create-panel">
            <div class="section-title">Nowy produkt</div>
            <div class="form-grid">
              <div class="form-group">
                <label>Nazwa</label>
                <input class="filter-input" type="text" [(ngModel)]="newProduct.name" placeholder="np. Mleko 3.2%" />
              </div>
              <div class="form-group">
                <label>Kategoria</label>
                <select class="filter-select" [(ngModel)]="newProduct.categoryId">
                  <option [ngValue]="null">Wybierz kategoriÄ™</option>
                  @for (category of categoryOptions(); track category.id) {
                    <option [ngValue]="category.id">{{ category.name }}</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label>Jednostka</label>
                <select class="filter-select" [(ngModel)]="newProduct.unit">
                  @for (unit of unitOptions; track unit) {
                    <option [ngValue]="unit">{{ unit }}</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label>Kod kreskowy EAN-13</label>
                <input class="filter-input" type="text" inputmode="numeric" maxlength="13" [(ngModel)]="newProduct.barcode" placeholder="np. 5900000000999" />
              </div>
              <div class="form-group">
                <label>Minimalny stan</label>
                <input class="filter-input" type="number" min="0" [(ngModel)]="newProduct.minStockLevel" />
              </div>
              <div class="form-group">
                <label>Szerokosc 1 jedn. (cm)</label>
                <input class="filter-input" type="number" min="1" [(ngModel)]="newProduct.itemWidthCm" />
              </div>
              <div class="form-group">
                <label>Dlugosc 1 jedn. (cm)</label>
                <input class="filter-input" type="number" min="1" [(ngModel)]="newProduct.itemLengthCm" />
              </div>
              <div class="form-group">
                <label>DomyÅ›lna lokalizacja</label>
                <select class="filter-select" [(ngModel)]="newProduct.defaultLocationId">
                  <option [ngValue]="null">Brak domyÅ›lnej lokalizacji</option>
                  @for (location of locationOptions(); track location.id) {
                    <option [ngValue]="location.id">{{ location.code }} - {{ location.name }}</option>
                  }
                </select>
              </div>
              <label class="checkbox-row">
                <input type="checkbox" [(ngModel)]="newProduct.active" />
                Aktywny
              </label>
            </div>
            <div class="form-actions">
              <button class="btn btn-primary" type="button" [disabled]="creating()" (click)="createProduct()">
                {{ creating() ? 'Zapisywanie...' : 'Zapisz produkt' }}
              </button>
              <button class="btn btn-ghost" type="button" [disabled]="creating()" (click)="resetCreateForm()">WyczyÅ›Ä‡</button>
            </div>
          </section>
        }

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th><button class="th-button" (click)="sortBy('name')">Produkt</button></th>
                <th><button class="th-button" (click)="sortBy('category.name')">Kategoria</button></th>
                <th>Jednostka</th>
                <th>Kod kreskowy</th>
                <th>Obecna iloÅ›Ä‡</th>
                <th>Rozmiar</th>
                <th>Min. stan</th>
                <th>DomyÅ›lna lokacja</th>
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
                  <td class="mono">{{ productSizeLabel(product) }}</td>
                  <td class="mono">{{ product.minStockLevel }} {{ product.unit }}</td>
                  <td class="mono">{{ product.defaultLocationCode || '-' }}</td>
                  <td><span class="badge" [class.badge-ok]="product.active" [class.badge-danger]="!product.active">{{ product.active ? 'Aktywny' : 'Nieaktywny' }}</span></td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="pager">
          <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
          <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">NastÄ™pna</button>
        </div>
      </div>
    </div>
  `
})
export class ProductsViewComponent implements OnInit {
  private readonly productApi = inject(ProductApiService);
  private readonly categoryApi = inject(CategoryApiService);
  private readonly locationApi = inject(WarehouseLocationApiService);
  private readonly authSession = inject(AuthSessionService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly categoryOptions = signal<CategoryResponseDto[]>([]);
  readonly locationOptions = signal<WarehouseLocationResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(1);
  readonly sort = signal('name,asc');
  readonly searchTerm = signal('');
  readonly categoryFilter = signal('ALL');
  readonly showCreateForm = signal(false);
  readonly creating = signal(false);
  readonly canCreateProduct = computed(() => this.authSession.hasAnyRole(['ADMIN', 'WAREHOUSE_MANAGER']));
  readonly unitOptions: UnitType[] = ['SZT', 'KG', 'L'];

  newProduct: {
    name: string;
    categoryId: number | null;
    unit: UnitType;
    barcode: string;
    minStockLevel: number;
    active: boolean;
    defaultLocationId: number | null;
    itemWidthCm: number | null;
    itemLengthCm: number | null;
  } = this.emptyProductForm();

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
    this.loadCategories();
    if (this.canCreateProduct()) {
      this.loadLocations();
    }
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

  toggleCreateForm(): void {
    this.showCreateForm.update((visible) => !visible);
    this.error.set(null);
    this.success.set(null);
  }

  createProduct(): void {
    const request = this.buildCreateRequest();
    if (!request) {
      return;
    }

    this.error.set(null);
    this.success.set(null);
    this.creating.set(true);

    this.productApi.create(request).subscribe({
      next: (product) => {
        this.success.set(`Dodano produkt: ${product.name}`);
        this.resetCreateForm();
        this.page.set(0);
        this.load();
      },
      error: (err) => {
        this.error.set(err?.error?.message ?? 'Nie udaÅ‚o siÄ™ dodaÄ‡ produktu');
      },
      complete: () => this.creating.set(false)
    });
  }

  resetCreateForm(): void {
    this.newProduct = this.emptyProductForm();
  }

  productSizeLabel(product: ProductResponseDto): string {
    if (!product.itemWidthCm || !product.itemLengthCm) {
      return '-';
    }
    return `${product.itemWidthCm}x${product.itemLengthCm} cm`;
  }

  private load(): void {
    this.productApi.getAll({ page: this.page(), size: this.pageSize(), sort: this.sort() }).subscribe({
      next: (response) => {
        this.products.set(response.content);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(Math.max(1, response.totalPages));
      },
      error: () => this.error.set('Nie udaÅ‚o siÄ™ pobraÄ‡ produktÃ³w')
    });
  }

  private loadCategories(): void {
    this.categoryApi.getAll({ page: 0, size: 100, sort: 'name,asc' }).subscribe({
      next: (response) => this.categoryOptions.set(response.content),
      error: () => this.error.set('Nie udaÅ‚o siÄ™ pobraÄ‡ kategorii')
    });
  }

  private loadLocations(): void {
    this.locationApi.getAll({ page: 0, size: 200, sort: 'code,asc' }).subscribe({
      next: (response) => this.locationOptions.set(
        response.content.filter((location) => location.type === 'BULK' || location.type === 'PICKING' || location.type === 'SINGLE')
      ),
      error: () => this.error.set('Nie udaÅ‚o siÄ™ pobraÄ‡ lokalizacji magazynowych')
    });
  }

  private buildCreateRequest(): CreateProductRequestDto | null {
    const name = this.newProduct.name.trim();
    const barcode = this.newProduct.barcode.trim();
    const minStockLevel = Number(this.newProduct.minStockLevel);
    const itemWidthCm = this.toNullablePositiveInteger(this.newProduct.itemWidthCm);
    const itemLengthCm = this.toNullablePositiveInteger(this.newProduct.itemLengthCm);

    if (!name) {
      this.error.set('Podaj nazwÄ™ produktu');
      return null;
    }
    if (!this.newProduct.categoryId) {
      this.error.set('Wybierz kategoriÄ™ produktu');
      return null;
    }
    if (!EAN_13_REGEXP.test(barcode)) {
      this.error.set('Kod kreskowy musi mieÄ‡ dokÅ‚adnie 13 cyfr EAN-13');
      return null;
    }
    if (!Number.isInteger(minStockLevel) || minStockLevel < 0) {
      this.error.set('Minimalny stan musi byÄ‡ liczbÄ… caÅ‚kowitÄ… wiÄ™kszÄ… lub rÃ³wnÄ… 0');
      return null;
    }
    if ((this.newProduct.itemWidthCm !== null && itemWidthCm === null) || (this.newProduct.itemLengthCm !== null && itemLengthCm === null)) {
      this.error.set('Rozmiar jednej jednostki musi byc dodatnia liczba calkowita');
      return null;
    }

    return {
      name,
      categoryId: this.newProduct.categoryId,
      unit: this.newProduct.unit,
      barcode,
      minStockLevel,
      active: this.newProduct.active,
      defaultLocationId: this.newProduct.defaultLocationId,
      itemWidthCm,
      itemLengthCm
    };
  }

  private toNullablePositiveInteger(value: number | null): number | null {
    if (value === null || value === undefined || String(value).trim() === '') {
      return null;
    }
    const parsed = Number(value);
    return Number.isInteger(parsed) && parsed > 0 ? parsed : null;
  }

  private emptyProductForm() {
    return {
      name: '',
      categoryId: null,
      unit: 'SZT' as UnitType,
      barcode: '',
      minStockLevel: 0,
      active: true,
      defaultLocationId: null,
      itemWidthCm: null,
      itemLengthCm: null
    };
  }
}

