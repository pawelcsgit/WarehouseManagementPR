import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { catchError, forkJoin, of, switchMap } from 'rxjs';

import {
  AcknowledgeAlertRequestDto,
  AlertType,
  ProductResponseDto,
  StockEntryResponseDto,
  UnitType
} from '../../models/dto';
import { AdminExpiryApiService, AlertApiService, ProductApiService, StockApiService } from '../../services/api';
import { AuthSessionService } from '../../identity/auth/auth-session.service';
import { AlertRow, AlertSeverity } from '../warehouse.models';
import { formatDate } from '../warehouse-view-utils';

@Component({
  selector: 'app-alerts-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Alerty</span>
        <span class="page-subtitle">// {{ alerts().length }} aktywne</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }
        @if (success()) {
          <div class="badge badge-ok" style="margin-bottom:12px">{{ success() }}</div>
        }

        <div class="table-wrap alerts-table-wrap">
          <div class="filter-bar" style="margin-bottom:12px">
            <button class="btn btn-primary" [disabled]="refreshing()" (click)="refreshAlerts()">
              {{ refreshing() ? 'Odświeżanie...' : 'Odśwież alerty' }}
            </button>
            <select class="filter-select" [value]="typeFilter()" (change)="onTypeFilterChange($event)">
              <option value="">Wszystkie typy</option>
              <option value="EXPIRED">Przeterminowane</option>
              <option value="EXPIRING_SOON">Wygasa wkrotce</option>
              <option value="LOW_STOCK">Niski stan / brak</option>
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
                <th>Produkt</th>
                <th>Partia</th>
                <th>Typ</th>
                <th>Data ważności</th>
                <th>Ilość</th>
                <th>Akcja</th>
              </tr>
            </thead>
            <tbody>
              @for (alert of alerts(); track alert.id) {
                <tr>
                  <td class="alert-product">{{ alert.product }}</td>
                  <td class="mono">{{ alert.batch }}</td>
                  <td>
                    <span
                      class="badge alert-type-badge"
                      [class.badge-danger]="alert.severity === 'danger'"
                      [class.badge-warn]="alert.severity === 'warn'"
                      [class.badge-ok]="alert.severity === 'ok'"
                      [class.badge-navy]="alert.severity === 'navy'"
                    >
                      {{ alert.type }}
                    </span>
                  </td>
                  <td class="mono">{{ alert.expiryDate }}</td>
                  <td class="mono">{{ alert.quantity }}</td>
                  <td>
                    <button class="btn btn-ghost" (click)="acknowledge(alert.id)">Potwierdź</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
          <div class="pager">
            <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
            <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
            <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
          </div>
        </div>
      </div>
    </div>
  `
})
export class AlertsViewComponent implements OnInit {
  private readonly alertApi = inject(AlertApiService);
  private readonly adminExpiryApi = inject(AdminExpiryApiService);
  private readonly stockApi = inject(StockApiService);
  private readonly productApi = inject(ProductApiService);
  private readonly authSession = inject(AuthSessionService);

  readonly alerts = signal<AlertRow[]>([]);
  readonly error = signal<string | null>(null);
  readonly success = signal<string | null>(null);
  readonly refreshing = signal(false);
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalPages = signal(1);
  readonly typeFilter = signal<AlertType | ''>('');

  ngOnInit(): void {
    this.load();
  }

  refreshAlerts(): void {
    if (this.refreshing()) {
      return;
    }

    this.error.set(null);
    this.success.set(null);
    this.refreshing.set(true);

    this.adminExpiryApi.scanNow().subscribe({
      next: (result) => {
        this.success.set(`Skan zakończony. Dodane alerty: ${result.queuedAlerts}`);
        this.page.set(0);
        this.load();
      },
      error: () => {
        this.error.set('Nie udało się odświeżyć alertów');
      },
      complete: () => this.refreshing.set(false)
    });
  }

  acknowledge(alertId: number): void {
    const payload: AcknowledgeAlertRequestDto = {
      acknowledgedBy: this.authSession.username ?? 'warehouse-ui'
    };

    this.alertApi.acknowledge(alertId, payload).subscribe({
      next: () => this.alerts.update((rows) => rows.filter((row) => row.id !== alertId)),
      error: () => this.error.set('Nie udało się potwierdzić, alertu')
    });
  }

  onTypeFilterChange(event: Event): void {
    this.typeFilter.set((event.target as HTMLSelectElement).value as AlertType | '');
    this.page.set(0);
    this.load();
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

  private load(): void {
    this.alertApi.getActiveAlerts({ page: this.page(), size: this.pageSize(), type: this.typeFilter() || undefined }).pipe(
      switchMap((alerts) => forkJoin({
        alerts: of(alerts),
        stockEntries: this.stockApi.getEntries({ page: 0, size: 500 }).pipe(catchError(() => of(null))),
        products: this.productApi.getAll({ page: 0, size: 500 }).pipe(catchError(() => of(null)))
      }))
    ).subscribe({
      next: ({ alerts, stockEntries, products }) => {
        this.totalPages.set(Math.max(1, alerts.totalPages));
        const byEntryId = new Map<number, StockEntryResponseDto>(
          stockEntries?.content.map((entry) => [entry.id, entry]) ?? []
        );
        const productsById = new Map<number, ProductResponseDto>(
          products?.content.map((product) => [product.id, product]) ?? []
        );

        const mapped = alerts.content.map((alert) => {
          const entry = alert.stockEntryId == null ? undefined : byEntryId.get(alert.stockEntryId);
          const product = alert.productId == null ? undefined : productsById.get(alert.productId);
          const quantity = entry?.quantityCurrent ?? 0;

          return {
            id: alert.id,
            product: entry?.productName ?? (alert.productId == null ? 'Produkt' : `Produkt #${alert.productId}`),
            type: this.alertTypeLabel(alert.alertType, quantity),
            batch: alert.batchNo ?? entry?.batchNo ?? '-',
            expiryDate: formatDate(entry?.expiryDate),
            quantity: `${quantity} ${this.unitLabel(product?.unit)}`,
            value: '',
            severity: this.severity(alert.alertType, quantity)
          } satisfies AlertRow;
        });

        this.alerts.set(mapped);
      },
      error: () => this.error.set('Nie udało się pobrać alertów')
    });
  }

  private severity(type: AlertType, quantity: number): AlertSeverity {
    if (type === 'EXPIRED') {
      return 'danger';
    }
    if (type === 'EXPIRING_SOON') {
      return 'warn';
    }
    if (type === 'LOW_STOCK' && quantity === 0) {
      return 'navy';
    }
    return 'ok';
  }

  private alertTypeLabel(type: AlertType, quantity: number): string {
    if (type === 'EXPIRED') {
      return 'Przeterminowane';
    }
    if (type === 'EXPIRING_SOON') {
      return 'Wygasa wkrótce';
    }
    if (type === 'LOW_STOCK' && quantity === 0) {
      return 'Brak';
    }
    return 'Niski stan';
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
