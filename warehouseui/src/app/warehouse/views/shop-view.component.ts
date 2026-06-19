import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { ProductResponseDto } from '../../models/dto';
import { OrderApiService, ProductApiService } from '../../services/api';
import { AuthSessionService } from '../../identity/auth/auth-session.service';
import { CartService } from '../cart.service';

@Component({
  selector: 'app-shop-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block shop-view">
      <div class="page-header">
        <span class="page-title">Produkty do zamowienia</span>
        <span class="page-subtitle">// wybierz produkty i zloz zamowienie</span>
      </div>

      <div class="content-pad shop-layout">
        <section>
          @if (error()) {
            <div class="login-error">{{ error() }}</div>
          }
          @if (message()) {
            <div class="form-card data-message">{{ message() }}</div>
          }

          <div class="filter-bar shop-filter">
            <input class="filter-input" type="text" placeholder="Szukaj produktu lub kodu..." [ngModel]="searchTerm()" (ngModelChange)="searchTerm.set($event)" />
            <select class="filter-select" [ngModel]="categoryFilter()" (ngModelChange)="categoryFilter.set($event)">
              <option value="ALL">Wszystkie kategorie</option>
              @for (category of categories(); track category) {
                <option [value]="category">{{ category }}</option>
              }
            </select>
          </div>

          <div class="shop-grid">
            @for (product of visibleProducts(); track product.id) {
              <article class="shop-card">
                <div>
                  <div class="shop-card-category">{{ product.categoryName }}</div>
                  <h3>{{ product.name }}</h3>
                </div>
                <div class="shop-card-stock">
                  <span>Dostepne</span>
                  <strong>{{ product.quantityAvailable }} {{ unitLabel(product.unit) }}</strong>
                </div>
                <div class="shop-card-actions">
                  <div class="quantity-with-unit">
                    <input class="filter-input shop-qty" type="number" min="1" [max]="product.quantityAvailable" [(ngModel)]="quantities[product.id]" />
                    <span class="quantity-unit">{{ unitLabel(product.unit) }}</span>
                  </div>
                  <button class="btn btn-primary" [disabled]="product.quantityAvailable <= 0" (click)="addToCart(product)">Dodaj</button>
                </div>
              </article>
            }
          </div>
        </section>

        <aside class="form-card cart-panel">
          <div class="cart-panel-header">
            <h2>Koszyk</h2>
            <span class="topbar-alert-badge">{{ cart.count() }}</span>
          </div>

          @if (cart.items().length === 0) {
            <p class="dim">Koszyk jest pusty.</p>
          } @else {
            <div class="cart-items">
              @for (item of cart.items(); track item.product.id) {
                <div class="cart-item">
                  <div>
                    <strong>{{ item.product.name }}</strong>
                    <div class="mono dim">{{ item.product.quantityAvailable }} {{ unitLabel(item.product.unit) }} dostepne</div>
                  </div>
                  <div class="quantity-with-unit cart-quantity-with-unit">
                    <input class="filter-input cart-qty" type="number" min="1" [max]="item.product.quantityAvailable" [ngModel]="item.quantity" (ngModelChange)="cart.updateQuantity(item.product.id, $event)" />
                    <span class="quantity-unit">{{ unitLabel(item.product.unit) }}</span>
                  </div>
                  <button class="btn btn-ghost btn-sm" (click)="cart.remove(item.product.id)">Usun</button>
                </div>
              }
            </div>

            <button class="btn btn-primary cart-submit" [disabled]="submitting()" (click)="submitOrder()">
              {{ submitting() ? 'Skladanie...' : 'Zloz zamowienie' }}
            </button>
          }
        </aside>
      </div>
    </div>
  `
})
export class ShopViewComponent implements OnInit {
  private readonly productApi = inject(ProductApiService);
  private readonly orderApi = inject(OrderApiService);
  private readonly authSession = inject(AuthSessionService);
  readonly cart = inject(CartService);

  readonly products = signal<ProductResponseDto[]>([]);
  readonly searchTerm = signal('');
  readonly categoryFilter = signal('ALL');
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly submitting = signal(false);
  readonly quantities: Record<number, number> = {};

  readonly categories = computed(() => Array.from(new Set(this.products().map((p) => p.categoryName))).sort());

  readonly visibleProducts = computed(() => {
    const phrase = this.searchTerm().trim().toLowerCase();
    return this.products().filter((product) => {
      const available = (product.quantityAvailable ?? 0) > 0;
      const textMatch = !phrase || product.name.toLowerCase().includes(phrase) || product.barcode.toLowerCase().includes(phrase);
      const categoryMatch = this.categoryFilter() === 'ALL' || product.categoryName === this.categoryFilter();
      return available && textMatch && categoryMatch;
    });
  });

  ngOnInit(): void {
    this.loadProducts();
  }

  addToCart(product: ProductResponseDto): void {
    this.cart.add(product, this.quantities[product.id] || 1);
    this.quantities[product.id] = 1;
  }

  submitOrder(): void {
    const items = this.cart.items();
    if (items.length === 0) {
      return;
    }

    this.submitting.set(true);
    this.error.set(null);
    this.message.set(null);

    this.orderApi.create({
      customerName: this.authSession.username ?? 'Klient',
      items: items.map((item) => ({ productId: item.product.id, quantity: item.quantity }))
    }).subscribe({
      next: (order) => {
        this.cart.clear();
        this.message.set('Zamowienie zostalo zlozone.');
        this.loadProducts();
      },
      error: (err) => {
        this.error.set(err?.error?.message ?? 'Nie udalo sie zlozyc zamowienia');
        this.submitting.set(false);
      },
      complete: () => this.submitting.set(false)
    });
  }

  unitLabel(unit: string): string {
    if (unit === 'KG') return 'kg';
    if (unit === 'L') return 'l';
    return 'szt.';
  }

  private loadProducts(): void {
    this.productApi.getAll({ page: 0, size: 100, sort: 'name,asc' }).subscribe({
      next: (response) => {
        this.products.set(response.content);
        for (const product of response.content) {
          this.quantities[product.id] ??= 1;
        }
      },
      error: () => this.error.set('Nie udalo sie pobrac produktow')
    });
  }
}
