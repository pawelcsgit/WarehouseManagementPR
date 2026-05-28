import { CommonModule, DecimalPipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';

import { ReportApiService } from '../../services/api';
import { CategoryValueBar, ReportSummary, RiskByCategoryRow } from '../warehouse.models';
import { formatPln } from '../warehouse-view-utils';

@Component({
  selector: 'app-reports-view',
  standalone: true,
  imports: [CommonModule, DecimalPipe],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Raporty</span>
        <span class="page-subtitle">// analityka magazynu</span>
      </div>
      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="metrics reports-metrics">
          <div class="metric info">
            <div class="metric-label">Wartosc magazynu (PLN)</div>
            <div class="metric-value">{{ summary().totalPln | number: '1.2-2' }}</div>
          </div>
          <div class="metric info">
            <div class="metric-label">Wartosc (EUR)</div>
            <div class="metric-value">{{ summary().totalEur | number: '1.2-2' }}</div>
          </div>
          <div class="metric info">
            <div class="metric-label">Wartosc (USD)</div>
            <div class="metric-value">{{ summary().totalUsd | number: '1.2-2' }}</div>
          </div>
        </div>

        <div class="report-grid">
          <div class="report-card">
            <div class="report-card-label">Ryzyko odpadow</div>
            <div class="report-card-value">{{ summary().wasteRiskPln | number: '1.2-2' }} zl</div>
          </div>
          <div class="report-card">
            <div class="report-card-label">Srednia rotacja</div>
            <div class="report-card-value">{{ summary().avgRotationDays | number: '1.1-1' }} dni</div>
          </div>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Kategoria</th>
                <th>Wartosc (PLN)</th>
                <th>Wartosc (EUR)</th>
                <th>Partie zagrozone</th>
                <th>Ryzyko (PLN)</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (row of risks(); track row.category) {
                <tr>
                  <td>{{ row.category }}</td>
                  <td class="mono">{{ row.valuePln }}</td>
                  <td class="mono dim">{{ row.valueEur }}</td>
                  <td class="mono">{{ row.riskyBatches }}</td>
                  <td class="mono">{{ row.riskPln }}</td>
                  <td>
                    <span class="badge" [class.badge-danger]="row.status === 'WYSOKIE'" [class.badge-warn]="row.status === 'SREDNIE'" [class.badge-ok]="row.status === 'BRAK'">
                      {{ row.status }}
                    </span>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="form-card">
          <div class="bar-chart">
            @for (bar of bars(); track bar.label) {
              <div class="bar-row">
                <span class="bar-label">{{ bar.label }}</span>
                <div class="bar-track">
                  <div class="bar-fill" [class.ok]="bar.tone === 'ok'" [class.danger]="bar.tone === 'danger'" [style.width.%]="bar.percent"></div>
                </div>
                <span class="bar-val">{{ bar.value }}</span>
              </div>
            }
          </div>
        </div>
      </div>
    </div>
  `
})
export class ReportsViewComponent implements OnInit {
  private readonly reportApi = inject(ReportApiService);

  readonly error = signal<string | null>(null);
  readonly summary = signal<ReportSummary>({
    totalPln: 0,
    totalEur: 0,
    totalUsd: 0,
    wasteRiskPln: 0,
    avgRotationDays: 0
  });
  readonly risks = signal<RiskByCategoryRow[]>([]);
  readonly bars = signal<CategoryValueBar[]>([]);

  ngOnInit(): void {
    forkJoin({
      stockValue: this.reportApi.getStockValue(),
      wasteRisk: this.reportApi.getWasteRisk(7),
      rotation: this.reportApi.getRotation()
    }).subscribe({
      next: ({ stockValue, wasteRisk, rotation }) => {
        const eurRate = 4.25;
        const usdRate = 3.95;

        const totalPln = stockValue.reduce((sum, item) => sum + (item.totalValue ?? 0), 0);
        const wasteRiskPln = wasteRisk.reduce((sum, item) => sum + (item.estimatedLoss ?? 0), 0);

        const rotationValues = Object.values(rotation);
        const avgRotationDays = rotationValues.length === 0
          ? 0
          : rotationValues.reduce((sum, v) => sum + v, 0) / rotationValues.length;

        this.summary.set({
          totalPln,
          totalEur: totalPln / eurRate,
          totalUsd: totalPln / usdRate,
          wasteRiskPln,
          avgRotationDays
        });

        const wasteByCategory = new Map<string, { riskyBatches: number; riskPln: number }>();
        for (const item of wasteRisk) {
          const key = item.productName;
          const prev = wasteByCategory.get(key) ?? { riskyBatches: 0, riskPln: 0 };
          wasteByCategory.set(key, {
            riskyBatches: prev.riskyBatches + 1,
            riskPln: prev.riskPln + (item.estimatedLoss ?? 0)
          });
        }

        this.risks.set(
          stockValue.map((row) => {
            const risk = wasteByCategory.get(row.categoryName) ?? { riskyBatches: 0, riskPln: 0 };
            const status: 'BRAK' | 'SREDNIE' | 'WYSOKIE' = risk.riskPln === 0
              ? 'BRAK'
              : risk.riskPln > 500
                ? 'WYSOKIE'
                : 'SREDNIE';

            return {
              category: row.categoryName,
              valuePln: formatPln(row.totalValue ?? 0),
              valueEur: `${((row.totalValue ?? 0) / eurRate).toFixed(2)} EUR`,
              riskyBatches: risk.riskyBatches,
              riskPln: formatPln(risk.riskPln),
              status
            };
          })
        );

        const maxValue = Math.max(1, ...stockValue.map((s) => s.totalValue ?? 0));
        this.bars.set(
          stockValue.map((row) => ({
            label: row.categoryName,
            value: formatPln(row.totalValue ?? 0),
            percent: Math.round(((row.totalValue ?? 0) / maxValue) * 100),
            tone: 'accent'
          }))
        );
      },
      error: () => this.error.set('Nie udalo sie pobrac raportow')
    });
  }
}
