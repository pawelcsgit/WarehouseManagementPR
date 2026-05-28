import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';

import { InventoryCountResponseDto } from '../../models/dto';
import { InventoryCountApiService } from '../../services/api';

@Component({
  selector: 'app-inventory-counts-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Inwentaryzacja</span><span class="page-subtitle">// liczenie stanow</span></div>
      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }
        <div class="table-wrap">
          <table>
            <thead><tr><th>Numer</th><th>Status</th><th>Policzono</th><th>Zatwierdzono</th><th>Pozycji</th><th>Akcje</th></tr></thead>
            <tbody>
              @for (count of counts(); track count.id) {
                <tr [class.row-selected]="selected()?.id === count.id" (click)="selected.set(count)">
                  <td class="mono">{{ count.countNo }}</td>
                  <td><span class="badge badge-warn">{{ count.status }}</span></td>
                  <td class="mono">{{ count.countedAt || '-' }}</td>
                  <td class="mono">{{ count.approvedAt || '-' }}</td>
                  <td class="mono">{{ count.items.length }}</td>
                  <td class="action-cell">
                    <button class="btn btn-ghost btn-sm" (click)="approve(count.id); $event.stopPropagation()">Zatwierdz</button>
                    <button class="btn btn-ghost btn-sm" (click)="cancel(count.id); $event.stopPropagation()">Anuluj</button>
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (selected(); as count) {
          <div class="form-card wide-card">
            <div class="report-card-label">Pozycje {{ count.countNo }}</div>
            <div class="table-wrap order-items-table">
              <table>
                <thead><tr><th>Produkt</th><th>Partia</th><th>System</th><th>Policzone</th><th>Roznica</th></tr></thead>
                <tbody>
                  @for (item of count.items; track item.id) {
                    <tr><td>{{ item.productName }}</td><td class="mono">{{ item.batchNo || '-' }}</td><td class="mono">{{ item.systemQuantity }}</td><td class="mono">{{ item.countedQuantity ?? '-' }}</td><td class="mono">{{ item.difference ?? '-' }}</td></tr>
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
export class InventoryCountsViewComponent implements OnInit {
  private readonly api = inject(InventoryCountApiService);
  readonly counts = signal<InventoryCountResponseDto[]>([]);
  readonly selected = signal<InventoryCountResponseDto | null>(null);
  readonly error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }
  approve(id: number): void { this.api.approve(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie zatwierdzic inwentaryzacji') }); }
  cancel(id: number): void { this.api.cancel(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie anulowac inwentaryzacji') }); }

  private load(): void {
    this.api.getAll({ page: 0, size: 50, sort: 'id,desc' }).subscribe({
      next: (response) => { this.counts.set(response.content); this.selected.set(response.content[0] ?? null); },
      error: () => this.error.set('Nie udalo sie pobrac inwentaryzacji')
    });
  }
}