import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { DisposalReason, DisposalResponseDto, DisposalStatus } from '../../models/dto';
import { DisposalApiService } from '../../services/api/disposal-api.service';

@Component({
  selector: 'app-disposals-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Likwidacja</span>
        <span class="page-subtitle">// przeterminowane i wycofane partie</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="filter-bar">
          <select class="filter-select" [(ngModel)]="status" (change)="page = 0; load()">
            <option value="ALL">Wszystkie statusy</option>
            <option value="PENDING">Oczekuje</option>
            <option value="EXECUTED">Wykonana</option>
            <option value="CANCELLED">Anulowana</option>
          </select>
          <input class="filter-input" type="text" placeholder="Szukaj produktu, partii lub numeru..." [(ngModel)]="search" />
          <input class="filter-input" type="text" placeholder="Operator decyzji" [(ngModel)]="decidedBy" />
          <select class="filter-select" [(ngModel)]="pageSize" (change)="page = 0; load()">
            <option [ngValue]="10">10 / strona</option>
            <option [ngValue]="25">25 / strona</option>
            <option [ngValue]="50">50 / strona</option>
          </select>
        </div>

        <div class="invoices-layout">
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Numer</th>
                  <th>Produkt</th>
                  <th>Partia</th>
                  <th>Ilosc</th>
                  <th>Wazna do</th>
                  <th>Powod</th>
                  <th>Status</th>
                  <th>Akcje</th>
                </tr>
              </thead>
              <tbody>
                @for (item of filteredDisposals(); track item.id) {
                  <tr [class.row-selected]="selected()?.id === item.id" (click)="select(item)">
                    <td class="mono">{{ item.disposalNo }}</td>
                    <td>{{ item.productName }}</td>
                    <td class="mono">{{ item.batchNo || '-' }}</td>
                    <td class="mono">{{ item.quantity }}</td>
                    <td class="mono danger-text">{{ item.expiryDate }}</td>
                    <td><span class="badge badge-danger">{{ reasonLabel(item.reason) }}</span></td>
                    <td><span class="badge" [ngClass]="statusClass(item.status)">{{ statusLabel(item.status) }}</span></td>
                    <td class="action-cell">
                      <button class="btn btn-ghost btn-sm" [disabled]="item.status !== 'PENDING'" (click)="execute(item, $event)">Wykonaj</button>
                      <button class="btn btn-ghost btn-sm" [disabled]="item.status !== 'PENDING'" (click)="cancel(item, $event)">Anuluj</button>
                    </td>
                  </tr>
                }
                @if (filteredDisposals().length === 0) {
                  <tr><td colspan="8" class="dim">Brak pozycji likwidacji do wyswietlenia.</td></tr>
                }
              </tbody>
            </table>

            <div class="pager">
              <button class="btn btn-ghost btn-sm" [disabled]="page === 0" (click)="previousPage()">Poprzednia</button>
              <span class="mono">Strona {{ page + 1 }} / {{ totalPages() }}</span>
              <button class="btn btn-ghost btn-sm" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
            </div>
          </div>

          @if (selected(); as item) {
            <aside class="form-card invoice-details-card">
              <div class="report-card-label">Szczegoly likwidacji</div>
              <div class="order-details-title mono">{{ item.disposalNo }}</div>
              <div class="dim">{{ item.productName }} / {{ item.batchNo || '-' }}</div>

              <div class="invoice-details-grid">
                <div><span>Status</span><strong>{{ statusLabel(item.status) }}</strong></div>
                <div><span>Powod</span><strong>{{ reasonLabel(item.reason) }}</strong></div>
                <div><span>Partia ID</span><strong>{{ item.stockEntryId }}</strong></div>
                <div><span>Ilosc</span><strong>{{ item.quantity }}</strong></div>
                <div><span>Wazna do</span><strong>{{ item.expiryDate }}</strong></div>
                <div><span>Zrodlo</span><strong>{{ item.source || '-' }}</strong></div>
                <div><span>Wykonano</span><strong>{{ item.executedAt ? (item.executedAt | date: 'yyyy-MM-dd HH:mm') : '-' }}</strong></div>
                <div><span>Operator</span><strong>{{ item.executedBy || item.cancelledBy || '-' }}</strong></div>
              </div>

              <label class="form-label">Operator</label>
              <input class="filter-input" [(ngModel)]="decidedBy" placeholder="np. specialist" />

              <label class="form-label">Notatka</label>
              <textarea class="filter-input textarea-input" [(ngModel)]="notes" placeholder="Uzasadnienie likwidacji"></textarea>

              <div class="action-row">
                <button class="btn" [disabled]="item.status !== 'PENDING'" (click)="execute(item)">Wykonaj likwidacje</button>
                <button class="btn btn-ghost" [disabled]="item.status !== 'PENDING'" (click)="cancel(item)">Anuluj</button>
              </div>
            </aside>
          }
        </div>
      </div>
    </div>
  `
})
export class DisposalsViewComponent implements OnInit {
  private readonly api = inject(DisposalApiService);

  readonly disposals = signal<DisposalResponseDto[]>([]);
  readonly selected = signal<DisposalResponseDto | null>(null);
  readonly error = signal<string | null>(null);

  search = '';
  status: DisposalStatus | 'ALL' = 'PENDING';
  page = 0;
  pageSize = 10;
  totalElements = 0;
  notes = '';
  decidedBy = '';

  ngOnInit(): void {
    this.load();
  }

  filteredDisposals(): DisposalResponseDto[] {
    const phrase = this.search.trim().toLowerCase();
    if (!phrase) {
      return this.disposals();
    }
    return this.disposals().filter((item) => [item.disposalNo, item.productName, item.batchNo, item.reason, item.status]
      .some((value) => (value ?? '').toLowerCase().includes(phrase)));
  }

  select(item: DisposalResponseDto): void {
    this.selected.set(item);
    this.notes = item.notes ?? '';
    this.decidedBy = item.executedBy ?? item.cancelledBy ?? '';
  }

  execute(item: DisposalResponseDto, event?: Event): void {
    event?.stopPropagation();
    this.api.execute(item.id, this.decisionRequest()).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nie udalo sie wykonac likwidacji')
    });
  }

  cancel(item: DisposalResponseDto, event?: Event): void {
    event?.stopPropagation();
    this.api.cancel(item.id, this.decisionRequest()).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nie udalo sie anulowac likwidacji')
    });
  }

  previousPage(): void {
    this.page = Math.max(0, this.page - 1);
    this.load();
  }

  nextPage(): void {
    this.page += 1;
    this.load();
  }

  totalPages(): number {
    return Math.max(1, Math.ceil(this.totalElements / this.pageSize));
  }

  statusLabel(status: DisposalStatus): string {
    const labels: Record<DisposalStatus, string> = {
      PENDING: 'Oczekuje',
      EXECUTED: 'Wykonana',
      CANCELLED: 'Anulowana'
    };
    return labels[status];
  }

  statusClass(status: DisposalStatus): string {
    if (status === 'EXECUTED') return 'badge-ok';
    if (status === 'CANCELLED') return 'badge-danger';
    return 'badge-warn';
  }

  reasonLabel(reason: DisposalReason): string {
    const labels: Record<DisposalReason, string> = {
      EXPIRED: 'Przeterminowany',
      DAMAGED: 'Uszkodzony',
      QUALITY_REJECTED: 'Odrzucony QC',
      INVENTORY_LOSS: 'Strata inwent.',
      OTHER: 'Inny'
    };
    return labels[reason];
  }

  load(): void {
    const status = this.status === 'ALL' ? undefined : this.status;
    this.api.getAll({ page: this.page, size: this.pageSize, sort: 'createdAt,desc', status }).subscribe({
      next: (response) => {
        this.disposals.set(response.content);
        this.totalElements = response.totalElements;
        this.selected.set(response.content[0] ?? null);
        if (response.content[0]) {
          this.notes = response.content[0].notes ?? '';
          this.decidedBy = response.content[0].executedBy ?? response.content[0].cancelledBy ?? '';
        }
      },
      error: () => this.error.set('Nie udalo sie pobrac likwidacji')
    });
  }

  private decisionRequest() {
    return {
      notes: this.notes.trim() || null,
      decidedBy: this.decidedBy.trim() || null
    };
  }
}