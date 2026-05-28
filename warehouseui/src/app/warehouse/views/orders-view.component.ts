import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { CreateCustomerOrderItemRequestDto, CustomerOrderResponseDto, CustomerOrderStatus, ProductResponseDto, StockEntryResponseDto } from '../../models/dto';
import { OrderApiService, ProductApiService, StockApiService } from '../../services/api';

interface OrderDraftItem extends CreateCustomerOrderItemRequestDto {
  productName: string;
}
@Component({
  selector: 'app-orders-view',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Zamówienia</span>
        <span class="page-subtitle">// kompletacja magazynowa</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="form-card orders-create-card">
          <form [formGroup]="form" (ngSubmit)="create()">
            <div class="form-grid">
              <div class="form-group">
                <label>Klient</label>
                <input type="text" formControlName="customerName" placeholder="np. Sklep Centrum" />
              </div>
              <div class="form-group">
                <label>Produkt</label>
                <select formControlName="productId">
                  <option value="">Wybierz produkt z dostępnego stanu</option>
                  @if (orderableProducts().length === 0) {
                    <option value="" disabled>Brak produktów z dostępnym stanem</option>
                  }
                  @for (product of orderableProducts(); track product.id) {
                    <option [value]="product.id">{{ product.name }} | dostępne: {{ availableToAdd(product.id) }}</option>
                  }
                </select>
              </div>
              <div class="form-group">
                <label>Ilość</label>
                <input type="number" min="1" formControlName="quantity" />
              </div>
            </div>

            <div class="btn-row">
              <button class="btn btn-ghost" type="button" [disabled]="!canAddItem()" (click)="addItem()">Dodaj pozycję</button>
              <button class="btn btn-primary" [disabled]="!canCreateOrder() || loading()" type="submit">
                Dodaj zamówienie
              </button>
            </div>

            <div class="table-wrap order-draft-table">
              <table>
                <thead>
                  <tr><th>Produkt</th><th>Ilość</th><th>Akcja</th></tr>
                </thead>
                <tbody>
                  @for (item of orderItems(); track item.productId) {
                    <tr>
                      <td>{{ item.productName }}</td>
                      <td class="mono">{{ item.quantity }}</td>
                      <td><button class="btn btn-ghost btn-sm" type="button" (click)="removeItem(item.productId)">Usuń</button></td>
                    </tr>
                  }
                  @if (orderItems().length === 0) {
                    <tr><td colspan="3" class="dim">Dodaj co najmniej jedną pozycję zamówienia.</td></tr>
                  }
                </tbody>
              </table>
            </div>
          </form>
        </div>

        <div class="orders-layout">
          <div class="table-wrap">
            <div class="filter-bar" style="margin-bottom:12px">
              <select class="filter-select" [value]="statusFilter()" (change)="onStatusFilterChange($event)">
                <option value="ALL">Wszystkie statusy</option>
                <option value="NEW">Nowe</option>
                <option value="RESERVED">Zarezerwowane</option>
                <option value="READY_FOR_PICKUP">Do odbioru</option>
                <option value="COMPLETED">Zakończone</option>
                <option value="CANCELLED">Anulowane</option>
              </select>
              <select class="filter-select" [value]="pageSize()" (change)="onPageSizeChange($event)">
                <option [value]="10">10 / strona</option>
                <option [value]="25">25 / strona</option>
                <option [value]="50">50 / strona</option>
              </select>
            </div>
            <table>
              <thead>
                <tr>
                  <th>Numer</th>
                  <th>Klient</th>
                  <th>Status</th>
                  <th>Pozycji</th>
                  <th>Akcje</th>
                </tr>
              </thead>
              <tbody>
                @for (order of filteredOrders(); track order.id) {
                  <tr [class.row-selected]="selectedOrder()?.id === order.id" (click)="select(order)">
                    <td class="mono">{{ order.orderNo }}</td>
                    <td>{{ order.customerName }}</td>
                    <td><span class="badge" [ngClass]="statusBadgeClass(order.status)">{{ statusLabel(order.status) }}</span></td>
                    <td class="mono">{{ order.items.length }}</td>
                    <td class="order-actions">
                      <button class="btn btn-ghost btn-sm" [disabled]="order.status !== 'NEW'" (click)="reserve(order, $event)">Rezerwuj</button>
                      <button class="btn btn-ghost btn-sm" [disabled]="order.status !== 'READY_FOR_PICKUP'" (click)="pickup(order, $event)">Odbierz</button>
                      <button class="btn btn-ghost btn-sm" [disabled]="order.status === 'COMPLETED' || order.status === 'CANCELLED'" (click)="cancel(order, $event)">Anuluj</button>
                    </td>
                  </tr>
                }
              </tbody>
            </table>
            <div class="pager">
              <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
              <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
              <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Następna</button>
            </div>
          </div>

          @if (selectedOrder(); as order) {
            <div class="form-card order-details">
              <div class="report-card-label">Szczegóły</div>
              <div class="order-details-title">{{ order.orderNo }}</div>
              <div class="dim">{{ order.customerName }}</div>

              <div class="table-wrap order-items-table">
                <table>
                  <thead>
                    <tr>
                      <th>Produkt</th>
                      <th>Zamówiono</th>
                      <th>Zarezerwowano</th>
                      <th>Wydano</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (item of order.items; track item.id) {
                      <tr>
                        <td>{{ item.productName }}</td>
                        <td class="mono">{{ item.requestedQuantity }}</td>
                        <td class="mono">{{ item.reservedQuantity }}</td>
                        <td class="mono">{{ item.issuedQuantity }}</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            </div>
          }
        </div>
      </div>
    </div>
  `
})
export class OrdersViewComponent implements OnInit {
  private readonly fb = inject(FormBuilder);
  private readonly orderApi = inject(OrderApiService);
  private readonly productApi = inject(ProductApiService);
  private readonly stockApi = inject(StockApiService);

  readonly orders = signal<CustomerOrderResponseDto[]>([]);
  readonly selectedOrder = signal<CustomerOrderResponseDto | null>(null);
  readonly products = signal<ProductResponseDto[]>([]);
  readonly availableQuantityByProductId = signal(new Map<number, number>());
  readonly orderItems = signal<OrderDraftItem[]>([]);
  readonly loading = signal(false);
  readonly error = signal<string | null>(null);
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalPages = signal(1);
  readonly statusFilter = signal<CustomerOrderStatus | 'ALL'>('ALL');

  readonly filteredOrders = computed(() => {
    const status = this.statusFilter();
    return status === 'ALL'
      ? this.orders()
      : this.orders().filter((order) => order.status === status);
  });

  readonly orderableProducts = computed(() =>
    this.products().filter((product) => this.availableToAdd(product.id) > 0)
  );

  readonly form = this.fb.nonNullable.group({
    customerName: ['', Validators.required],
    productId: [''],
    quantity: [1, [Validators.required, Validators.min(1)]]
  });

  ngOnInit(): void {
    this.load();
  }

  addItem(): void {
    if (!this.canAddItem()) {
      return;
    }

    const raw = this.form.getRawValue();
    const productId = Number(raw.productId);
    const quantity = Number(raw.quantity);
    const product = this.products().find((item) => item.id === productId);
    const available = this.availableToAdd(productId);
    if (!product) {
      this.error.set('Wybierz produkt z listy');
      return;
    }
    if (quantity > available) {
      this.error.set(`Brak dostępnego stanu produktu: ${product.name}`);
      return;
    }

    this.orderItems.update((items) => {
      const existing = items.find((item) => item.productId === productId);
      if (existing) {
        return items.map((item) => item.productId === productId
          ? { ...item, quantity: item.quantity + quantity }
          : item);
      }
      return [...items, { productId, productName: product.name, quantity }];
    });
    this.form.patchValue({ productId: '', quantity: 1 });
    this.error.set(null);
  }

  removeItem(productId: number): void {
    this.orderItems.update((items) => items.filter((item) => item.productId !== productId));
  }

  canAddItem(): boolean {
    const raw = this.form.getRawValue();
    const productId = Number(raw.productId);
    const quantity = Number(raw.quantity);
    return !!raw.productId && quantity > 0 && quantity <= this.availableToAdd(productId);
  }

  availableToAdd(productId: number): number {
    const available = this.availableQuantityByProductId().get(productId) ?? 0;
    const drafted = this.orderItems()
      .filter((item) => item.productId === productId)
      .reduce((sum, item) => sum + item.quantity, 0);
    return Math.max(0, available - drafted);
  }

  canCreateOrder(): boolean {
    return !!this.form.controls.customerName.value.trim() && this.orderItems().length > 0;
  }

  create(): void {
    if (!this.canCreateOrder() || this.loading()) {
      return;
    }

    const raw = this.form.getRawValue();
    this.loading.set(true);
    this.error.set(null);

    this.orderApi.create({
      customerName: raw.customerName.trim(),
      items: this.orderItems().map(({ productId, quantity }) => ({ productId, quantity }))
    }).subscribe({
      next: (order) => {
        this.orders.update((orders) => [order, ...orders]);
        this.selectedOrder.set(order);
        this.orderItems.set([]);
        this.form.patchValue({ customerName: '', productId: '', quantity: 1 });
      },
      error: (error: { error?: { message?: string } }) => this.error.set(error.error?.message ?? 'Nie udało się złożyć zamówienia'),
      complete: () => this.loading.set(false)
    });
  }

  select(order: CustomerOrderResponseDto): void {
    this.selectedOrder.set(order);
  }

  onStatusFilterChange(event: Event): void {
    this.statusFilter.set((event.target as HTMLSelectElement).value as CustomerOrderStatus | 'ALL');
  }

  onPageSizeChange(event: Event): void {
    this.pageSize.set(Number((event.target as HTMLSelectElement).value));
    this.page.set(0);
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

  reserve(order: CustomerOrderResponseDto, event: Event): void {
    event.stopPropagation();
    this.runOrderAction(order.id, () => this.orderApi.reserve(order.id), 'Nie udało się zarezerwować zamówienia');
  }

  pickup(order: CustomerOrderResponseDto, event: Event): void {
    event.stopPropagation();
    this.runOrderAction(order.id, () => this.orderApi.pickup(order.id), 'Nie udało się odebrać zamówienia');
  }

  cancel(order: CustomerOrderResponseDto, event: Event): void {
    event.stopPropagation();
    this.runOrderAction(order.id, () => this.orderApi.cancel(order.id), 'Nie udało się anulować zamówienia');
  }

  statusLabel(status: CustomerOrderStatus): string {
    const labels: Record<CustomerOrderStatus, string> = {
      NEW: 'Nowe',
      RESERVED: 'Zarezerwowane',
      READY_FOR_PICKUP: 'Do odbioru',
      COMPLETED: 'Zakończone',
      CANCELLED: 'Anulowane'
    };
    return labels[status];
  }

  statusBadgeClass(status: CustomerOrderStatus): string {
    if (status === 'COMPLETED') {
      return 'badge-ok';
    }
    if (status === 'CANCELLED') {
      return 'badge-danger';
    }
    if (status === 'READY_FOR_PICKUP' || status === 'RESERVED') {
      return 'badge-warn';
    }
    return 'badge-navy';
  }

  private load(): void {
    forkJoin({
      orders: this.orderApi.getAll({ page: this.page(), size: this.pageSize(), sort: 'createdAt,desc' }),
      products: this.productApi.getAll({ page: 0, size: 500 }),
      stockEntries: this.stockApi.getEntries({ page: 0, size: 100, sort: 'expiryDate,asc' })
    }).subscribe({
      next: ({ orders, products, stockEntries }) => {
        this.orders.set(orders.content);
        this.totalPages.set(Math.max(1, orders.totalPages));
        this.products.set(products.content);
        this.availableQuantityByProductId.set(this.buildAvailableQuantityMap(stockEntries.content));
        this.selectedOrder.set(orders.content[0] ?? null);
      },
      error: () => this.error.set('Nie udało się pobrać zamówień')
    });
  }

  private buildAvailableQuantityMap(entries: StockEntryResponseDto[]): Map<number, number> {
    const availableByProductId = new Map<number, number>();
    for (const entry of entries) {
      if (entry.status !== 'ACTIVE' && entry.status !== 'RESERVED') {
        continue;
      }
      const available = entry.quantityAvailable ?? Math.max(0, (entry.quantityCurrent ?? 0) - (entry.quantityReserved ?? 0));
      if (available <= 0) {
        continue;
      }
      availableByProductId.set(entry.productId, (availableByProductId.get(entry.productId) ?? 0) + available);
    }
    return availableByProductId;
  }

  private runOrderAction(
    orderId: number,
    action: () => ReturnType<OrderApiService['reserve']>,
    errorMessage: string
  ): void {
    this.error.set(null);
    action().subscribe({
      next: (updated) => {
        this.orders.update((orders) => orders.map((order) => order.id === orderId ? updated : order));
        this.selectedOrder.set(updated);
      },
      error: () => this.error.set(errorMessage)
    });
  }
}

