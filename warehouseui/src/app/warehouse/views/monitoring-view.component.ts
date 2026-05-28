import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { ActuatorApiService, ActuatorInfoResponseDto, ActuatorMetricResponseDto } from '../../services/api';

interface MetricCard {
  label: string;
  name: string;
  value: number | null;
  css: 'ok' | 'warn' | 'danger' | 'info';
}

@Component({
  selector: 'app-monitoring-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Monitoring</span>
        <span class="page-subtitle">// healthcheck i metryki aplikacji</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="metrics reports-metrics">
          <div class="metric" [class.ok]="healthStatus() === 'UP'" [class.danger]="healthStatus() !== 'UP'">
            <div class="metric-label">Health</div>
            <div class="metric-value">{{ healthStatus() || '-' }}</div>
            <div class="metric-unit">/actuator/health</div>
          </div>

          @for (metric of metricCards(); track metric.name) {
            <div class="metric" [class.ok]="metric.css === 'ok'" [class.warn]="metric.css === 'warn'" [class.danger]="metric.css === 'danger'" [class.info]="metric.css === 'info'">
              <div class="metric-label">{{ metric.label }}</div>
              <div class="metric-value">{{ metric.value ?? '-' }}</div>
              <div class="metric-unit">{{ metric.name }}</div>
            </div>
          }
        </div>

        <div class="data-grid">
          <section class="form-card">
            <div class="section-title">Informacje aplikacji</div>
            <div class="monitor-row"><span>Nazwa</span><strong>{{ appInfo()?.app?.name || 'warehouse' }}</strong></div>
            <div class="monitor-row"><span>Opis</span><strong>{{ appInfo()?.app?.description || '-' }}</strong></div>
            <div class="monitor-row"><span>Wersja</span><strong>{{ appInfo()?.app?.version || '-' }}</strong></div>
          </section>

          <section class="form-card">
            <div class="section-title">Endpointy techniczne</div>
            <div class="monitor-row"><span>Health</span><code>/actuator/health</code></div>
            <div class="monitor-row"><span>Info</span><code>/actuator/info</code></div>
            <div class="monitor-row"><span>Metrics</span><code>/actuator/metrics</code></div>
          </section>
        </div>

        <div class="btn-row data-actions">
          <button class="btn btn-primary" (click)="load()">Odswiez monitoring</button>
        </div>
      </div>
    </div>
  `
})
export class MonitoringViewComponent implements OnInit {
  private readonly actuatorApi = inject(ActuatorApiService);

  readonly healthStatus = signal<string | null>(null);
  readonly appInfo = signal<ActuatorInfoResponseDto | null>(null);
  readonly metricCards = signal<MetricCard[]>([]);
  readonly error = signal<string | null>(null);

  ngOnInit(): void {
    this.load();
  }

  load(): void {
    this.error.set(null);
    forkJoin({
      health: this.actuatorApi.health().pipe(catchError(() => of(null))),
      info: this.actuatorApi.info().pipe(catchError(() => of(null))),
      activeAlerts: this.safeMetric('warehouse.alerts.active'),
      expiring: this.safeMetric('warehouse.stock.expiring_7_days'),
      pendingOrders: this.safeMetric('warehouse.orders.pending')
    }).subscribe({
      next: (response) => {
        this.healthStatus.set(response.health?.status ?? 'DOWN');
        this.appInfo.set(response.info);
        this.metricCards.set([
          { label: 'Aktywne alerty', name: 'warehouse.alerts.active', value: this.metricValue(response.activeAlerts), css: 'danger' },
          { label: 'Wygasa w 7 dni', name: 'warehouse.stock.expiring_7_days', value: this.metricValue(response.expiring), css: 'warn' },
          { label: 'Zamowienia oczekujace', name: 'warehouse.orders.pending', value: this.metricValue(response.pendingOrders), css: 'info' }
        ]);
      },
      error: () => this.error.set('Nie udalo sie pobrac monitoringu')
    });
  }

  private safeMetric(name: string) {
    return this.actuatorApi.metric(name).pipe(catchError(() => of(null)));
  }

  private metricValue(metric: ActuatorMetricResponseDto | null): number | null {
    return metric?.measurements?.[0]?.value ?? null;
  }
}