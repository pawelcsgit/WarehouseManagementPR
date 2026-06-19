import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { StockEntryResponseDto } from '../../models/dto';
import { AlertApiService, ProductApiService, StockApiService } from '../../services/api';
import { DashboardSummary } from '../warehouse.models';
import { formatDate } from '../warehouse-view-utils';

interface ExpiringBatchRow {
  productName: string;
  batchNo: string;
  quantity: number;
  expiryDate: string;
  daysLeft: number;
}

@Component({
  selector: 'app-dashboard-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Dashboard</span>
        <span class="page-subtitle">// stan na dzis</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }
        <div class="metrics">
          <div class="metric info">
            <div class="metric-label">Produkty</div>
            <div class="metric-value">{{ summary().products }}</div>
            <div class="metric-unit">aktywnych SKU</div>
          </div>
          <div class="metric ok">
            <div class="metric-label">Partie aktywne</div>
            <div class="metric-value">{{ summary().activeBatches }}</div>
            <div class="metric-unit">na stanie</div>
          </div>
          <div class="metric warn">
            <div class="metric-label">Wygasajace (7 dni)</div>
            <div class="metric-value">{{ summary().expiringSoon }}</div>
            <div class="metric-unit">partii do rotacji</div>
          </div>
          <div class="metric danger">
            <div class="metric-label">Przeterminowane</div>
            <div class="metric-value">{{ summary().expired }}</div>
            <div class="metric-unit">wymaga reakcji</div>
          </div>
        </div>

        <section class="dashboard-section">
          <h2 class="section-title">Partie wygasające niedługo</h2>
          <div class="table-wrap dashboard-expiry-table">
            <table>
              <thead>
                <tr>
                  <th>Produkt</th>
                  <th>Numer partii</th>
                  <th>Ilość</th>
                  <th>Ważna do</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                @for (batch of expiringBatches(); track batch.batchNo + batch.productName) {
                  <tr>
                    <td class="alert-product">{{ batch.productName }}</td>
                    <td class="mono dim">{{ batch.batchNo }}</td>
                    <td class="mono">{{ batch.quantity }}</td>
                    <td class="mono">{{ batch.expiryDate }}</td>
                    <td>
                      <span class="badge badge-warn">
                        {{ expiryStatusLabel(batch.daysLeft) }}
                      </span>
                    </td>
                  </tr>
                } @empty {
                  <tr>
                    <td colspan="5" class="dim">Brak partii wygasających w ciągu 7 dni.</td>
                  </tr>
                }
              </tbody>
            </table>
          </div>
        </section>
      </div>
    </div>
  `
})
export class DashboardViewComponent implements OnInit {
  private readonly productApi = inject(ProductApiService);
  private readonly stockApi = inject(StockApiService);
  private readonly alertApi = inject(AlertApiService);

  readonly summary = signal<DashboardSummary>({
    products: 0,
    activeBatches: 0,
    expiringSoon: 0,
    expired: 0
  });
  readonly expiringBatches = signal<ExpiringBatchRow[]>([]);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    forkJoin({
      products: this.productApi.getAll({ page: 0, size: 1 }),
      stockEntries: this.stockApi.getEntries({ page: 0, size: 500 }),
      alertStats: this.alertApi.getCountByType()
    }).subscribe({
      next: ({ products, stockEntries, alertStats }) => {
        this.summary.set({
          products: products.totalElements,
          activeBatches: stockEntries.totalElements,
          expiringSoon: alertStats['EXPIRING_SOON'] ?? 0,
          expired: alertStats['EXPIRED'] ?? 0
        });
        this.expiringBatches.set(this.mapExpiringBatches(stockEntries.content));
      },
      error: () => this.error.set('Nie udalo sie pobrac danych dashboardu')
    });
  }

  private mapExpiringBatches(entries: StockEntryResponseDto[]): ExpiringBatchRow[] {
    const today = this.onlyDate(new Date());
    const threshold = new Date(today);
    threshold.setDate(threshold.getDate() + 7);

    return entries
      .filter((entry) => (entry.quantityCurrent ?? 0) > 0)
      .map((entry) => ({
        entry,
        expiry: this.onlyDate(new Date(entry.expiryDate))
      }))
      .filter(({ expiry }) => expiry >= today && expiry <= threshold)
      .sort((a, b) => a.expiry.getTime() - b.expiry.getTime())
      .map(({ entry, expiry }) => ({
        productName: entry.productName,
        batchNo: entry.batchNo ?? '-',
        quantity: entry.quantityCurrent,
        expiryDate: formatDate(entry.expiryDate),
        daysLeft: this.daysBetween(today, expiry)
      }));
  }

  private onlyDate(date: Date): Date {
    return new Date(date.getFullYear(), date.getMonth(), date.getDate());
  }

  expiryStatusLabel(daysLeft: number): string {
    if (daysLeft <= 0) {
      return 'Wygasa za mniej niz dzien';
    }
    return `Wygasa za ${daysLeft} dni`;
  }

  private daysBetween(start: Date, end: Date): number {
    const millisInDay = 24 * 60 * 60 * 1000;
    return Math.ceil((end.getTime() - start.getTime()) / millisInDay);
  }
}
