import { CommonModule } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { CustomerOrderItemResponseDto, CustomerOrderResponseDto } from '../../models/dto';
import { OrderApiService } from '../../services/api';

@Component({
  selector: 'app-invoice-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Faktura</span>
        <span class="page-subtitle">// podglad dokumentu dla zamowienia</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="invoice-layout">
          <section class="form-card invoice-panel">
            <div class="section-title">Dane faktury</div>

            <div class="form-grid">
              <div class="form-group">
                <label>Zamowienie</label>
                <select [(ngModel)]="selectedOrderId" (change)="selectOrder()">
                  <option [ngValue]="null">Wybierz zamowienie</option>
                  @for (order of orders(); track order.id) {
                    <option [ngValue]="order.id">{{ order.orderNo }} - {{ order.customerName }}</option>
                  }
                </select>
              </div>

              <div class="form-group">
                <label>Numer faktury</label>
                <input type="text" [(ngModel)]="invoiceNo" />
              </div>

              <div class="form-group">
                <label>Data wystawienia</label>
                <input type="date" [(ngModel)]="issueDate" />
              </div>

              <div class="form-group">
                <label>Termin platnosci</label>
                <input type="date" [(ngModel)]="dueDate" />
              </div>

              <div class="form-group">
                <label>Sprzedawca</label>
                <input type="text" [(ngModel)]="sellerName" />
              </div>

              <div class="form-group">
                <label>NIP sprzedawcy</label>
                <input type="text" [(ngModel)]="sellerTaxId" />
              </div>

              <div class="form-group">
                <label>Nabywca</label>
                <input type="text" [(ngModel)]="buyerName" />
              </div>

              <div class="form-group">
                <label>NIP nabywcy</label>
                <input type="text" [(ngModel)]="buyerTaxId" />
              </div>
            </div>

            @if (selectedOrder(); as order) {
              <div class="section-title invoice-section-title">Ceny pozycji</div>
              <div class="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Produkt</th>
                      <th>Ilosc</th>
                      <th>Cena netto</th>
                      <th>VAT</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (item of order.items; track item.id) {
                      <tr>
                        <td>{{ item.productName }}</td>
                        <td class="mono">{{ invoiceQuantity(item) }}</td>
                        <td>
                          <input class="invoice-price-input" type="number" min="0" step="0.01" [ngModel]="unitPrices()[item.id] ?? 0" (ngModelChange)="setUnitPrice(item.id, $event)" />
                        </td>
                        <td>
                          <select [ngModel]="vatRates()[item.id] ?? 23" (ngModelChange)="setVatRate(item.id, $event)">
                            <option [ngValue]="23">23%</option>
                            <option [ngValue]="8">8%</option>
                            <option [ngValue]="5">5%</option>
                            <option [ngValue]="0">0%</option>
                          </select>
                        </td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>
            }

            <div class="btn-row data-actions">
              <button class="btn btn-primary" [disabled]="!selectedOrder()" (click)="print()">Drukuj / PDF</button>
              <button class="btn btn-ghost" [disabled]="!selectedOrder()" (click)="resetPrices()">Wyczysc ceny</button>
            </div>
          </section>

          <section class="invoice-document">
            @if (selectedOrder(); as order) {
              <div class="invoice-document-header">
                <div>
                  <div class="invoice-title">FAKTURA</div>
                  <div class="mono dim">{{ invoiceNo }}</div>
                </div>
                <div class="invoice-dates mono">
                  <div>Wystawiono: {{ issueDate }}</div>
                  <div>Termin: {{ dueDate }}</div>
                  <div>Zamowienie: {{ order.orderNo }}</div>
                </div>
              </div>

              <div class="invoice-parties">
                <div>
                  <div class="report-card-label">Sprzedawca</div>
                  <strong>{{ sellerName }}</strong>
                  <div class="mono dim">NIP: {{ sellerTaxId || '-' }}</div>
                </div>
                <div>
                  <div class="report-card-label">Nabywca</div>
                  <strong>{{ buyerName || order.customerName }}</strong>
                  <div class="mono dim">NIP: {{ buyerTaxId || '-' }}</div>
                </div>
              </div>

              <div class="table-wrap invoice-table">
                <table>
                  <thead>
                    <tr>
                      <th>Produkt</th>
                      <th>Ilosc</th>
                      <th>Cena netto</th>
                      <th>Netto</th>
                      <th>VAT</th>
                      <th>Brutto</th>
                    </tr>
                  </thead>
                  <tbody>
                    @for (item of order.items; track item.id) {
                      <tr>
                        <td>{{ item.productName }}</td>
                        <td class="mono">{{ invoiceQuantity(item) }}</td>
                        <td class="mono">{{ unitPrice(item.id) | number: '1.2-2' }} zl</td>
                        <td class="mono">{{ lineNet(item) | number: '1.2-2' }} zl</td>
                        <td class="mono">{{ vatRate(item.id) }}%</td>
                        <td class="mono">{{ lineGross(item) | number: '1.2-2' }} zl</td>
                      </tr>
                    }
                  </tbody>
                </table>
              </div>

              <div class="invoice-summary">
                <div><span>Netto</span><strong>{{ totalNet() | number: '1.2-2' }} zl</strong></div>
                <div><span>VAT</span><strong>{{ totalVat() | number: '1.2-2' }} zl</strong></div>
                <div class="invoice-total"><span>Brutto</span><strong>{{ totalGross() | number: '1.2-2' }} zl</strong></div>
              </div>
            } @else {
              <div class="invoice-empty">
                <div class="invoice-title">FAKTURA</div>
                <p class="dim">Wybierz zamowienie, aby wygenerowac podglad faktury.</p>
              </div>
            }
          </section>
        </div>
      </div>
    </div>
  `
})
export class InvoiceViewComponent implements OnInit {
  private readonly orderApi = inject(OrderApiService);

  readonly orders = signal<CustomerOrderResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly unitPrices = signal<Record<number, number>>({});
  readonly vatRates = signal<Record<number, number>>({});

  selectedOrderId: number | null = null;
  invoiceNo = this.generateInvoiceNo();
  issueDate = this.toDateInput(new Date());
  dueDate = this.toDateInput(this.addDays(new Date(), 14));
  sellerName = 'Warehouse Sp. z o.o.';
  sellerTaxId = '';
  buyerName = '';
  buyerTaxId = '';

  readonly selectedOrder = computed(() => this.orders().find((order) => order.id === this.selectedOrderId) ?? null);

  ngOnInit(): void {
    this.loadOrders();
  }

  selectOrder(): void {
    const order = this.selectedOrder();
    this.buyerName = order?.customerName ?? '';
    this.invoiceNo = order ? `FV/${new Date().getFullYear()}/${order.orderNo}` : this.generateInvoiceNo();
    this.resetPrices();
  }

  setUnitPrice(itemId: number, value: number | string): void {
    this.unitPrices.update((prices) => ({ ...prices, [itemId]: Number(value) || 0 }));
  }

  setVatRate(itemId: number, value: number | string): void {
    this.vatRates.update((rates) => ({ ...rates, [itemId]: Number(value) || 0 }));
  }

  resetPrices(): void {
    const order = this.selectedOrder();
    const prices: Record<number, number> = {};
    const rates: Record<number, number> = {};
    order?.items.forEach((item) => {
      prices[item.id] = 0;
      rates[item.id] = 23;
    });
    this.unitPrices.set(prices);
    this.vatRates.set(rates);
  }

  print(): void {
    window.print();
  }

  invoiceQuantity(item: CustomerOrderItemResponseDto): number {
    return item.issuedQuantity > 0 ? item.issuedQuantity : item.requestedQuantity;
  }

  unitPrice(itemId: number): number {
    return this.unitPrices()[itemId] ?? 0;
  }

  vatRate(itemId: number): number {
    return this.vatRates()[itemId] ?? 23;
  }

  lineNet(item: CustomerOrderItemResponseDto): number {
    return this.invoiceQuantity(item) * this.unitPrice(item.id);
  }

  lineVat(item: CustomerOrderItemResponseDto): number {
    return this.lineNet(item) * this.vatRate(item.id) / 100;
  }

  lineGross(item: CustomerOrderItemResponseDto): number {
    return this.lineNet(item) + this.lineVat(item);
  }

  totalNet(): number {
    return this.selectedOrder()?.items.reduce((sum, item) => sum + this.lineNet(item), 0) ?? 0;
  }

  totalVat(): number {
    return this.selectedOrder()?.items.reduce((sum, item) => sum + this.lineVat(item), 0) ?? 0;
  }

  totalGross(): number {
    return this.totalNet() + this.totalVat();
  }

  private loadOrders(): void {
    this.orderApi.getAll({ page: 0, size: 100, sort: 'createdAt,desc' }).subscribe({
      next: (response) => this.orders.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac zamowien')
    });
  }

  private generateInvoiceNo(): string {
    const now = new Date();
    const stamp = `${now.getFullYear()}${String(now.getMonth() + 1).padStart(2, '0')}${String(now.getDate()).padStart(2, '0')}`;
    return `FV/${stamp}/001`;
  }

  private toDateInput(date: Date): string {
    return date.toISOString().slice(0, 10);
  }

  private addDays(date: Date, days: number): Date {
    const copy = new Date(date);
    copy.setDate(copy.getDate() + days);
    return copy;
  }
}