import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';

import { PurchaseOrderResponseDto } from '../../models/dto';
import { PurchaseOrderApiService } from '../../services/api';

@Component({
  selector: 'app-purchase-orders-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Zamowienia zakupowe</span><span class="page-subtitle">// dostawy od dostawcow</span></div>
      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }
        <div class="table-wrap">
          <table>
            <thead><tr><th>Numer</th><th>Dostawca</th><th>Status</th><th>Termin</th><th>Pozycji</th><th>Akcje</th></tr></thead>
            <tbody>
              @for (order of orders(); track order.id) {
                <tr [class.row-selected]="selected()?.id === order.id" (click)="selected.set(order)">
                  <td class="mono">{{ order.orderNo }}</td>
                  <td>{{ order.supplierName }}</td>
                  <td><span class="badge badge-warn">{{ order.status }}</span></td>
                  <td class="mono">{{ order.expectedDate || '-' }}</td>
                  <td class="mono">{{ order.items.length }}</td>
                  <td class="action-cell">
                    <button class="btn btn-ghost btn-sm" (click)="markOrdered(order.id); $event.stopPropagation()">Zamow</button>
                    <button class="btn btn-ghost btn-sm" (click)="cancel(order.id); $event.stopPropagation()">Anuluj</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        @if (selected(); as order) {
          <div class="form-card wide-card">
            <div class="report-card-label">Pozycje {{ order.orderNo }}</div>
            <div class="table-wrap order-items-table">
              <table>
                <thead><tr><th>Produkt</th><th>Zamowiono</th><th>Przyjeto</th><th>Cena</th></tr></thead>
                <tbody>
                  @for (item of order.items; track item.id) {
                    <tr>
                      <td>{{ item.productName }}</td>
                      <td class="mono">{{ item.orderedQuantity }}</td>
                      <td class="mono">{{ item.receivedQuantity }}</td>
                      <td class="mono">{{ (item.unitPrice ?? 0) | number: '1.2-2' }} zl</td>
                    </tr>
                  }
                </tbody>
              </table>
            </div>
          </div>
        }
      </div>
    </div>
  `
})
export class PurchaseOrdersViewComponent implements OnInit {
  private readonly api = inject(PurchaseOrderApiService);
  readonly orders = signal<PurchaseOrderResponseDto[]>([]);
  readonly selected = signal<PurchaseOrderResponseDto | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  markOrdered(id: number): void { this.api.order(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie zmienic statusu') }); }
  cancel(id: number): void { this.api.cancel(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie anulowac zamowienia') }); }

  private load(): void {
    this.api.getAll({ page: 0, size: 50, sort: 'createdAt,desc' }).subscribe({
      next: (response) => { this.orders.set(response.content); this.selected.set(response.content[0] ?? null); },
      error: () => this.error.set('Nie udalo sie pobrac zamowien zakupowych')
    });
  }
}