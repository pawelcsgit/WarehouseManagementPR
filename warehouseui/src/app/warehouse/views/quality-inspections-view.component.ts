import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { QualityInspectionResponseDto, QualityInspectionStatus } from '../../models/dto';
import { QualityInspectionApiService } from '../../services/api';
import { AuthSessionService } from '../../identity/auth/auth-session.service';

@Component({
  selector: 'app-quality-inspections-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Kontrola jakosci</span>
        <span class="page-subtitle">// reklamacje i decyzje po zwrotach</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="filter-bar">
          <input class="filter-input" type="text" placeholder="Szukaj produktu, partii lub zwrotu..." [(ngModel)]="search" />
          <select class="filter-select" [(ngModel)]="status" (change)="load()">
            <option value="ALL">Wszystkie statusy</option>
            <option value="PENDING">Oczekuje</option>
            <option value="APPROVED">Zatwierdzona</option>
            <option value="REJECTED">Odrzucona</option>
            <option value="DISPOSED">Zutylizowana</option>
          </select>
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
                  <th>Zwrot</th>
                  <th>Produkt</th>
                  <th>Partia</th>
                  <th>Ilosc</th>
                  <th>Jakosc zwrotu</th>
                  <th>Status</th>
                  <th>Decyzja</th>
                  <th>Akcje</th>
                </tr>
              </thead>
              <tbody>
                @for (inspection of filteredInspections(); track inspection.id) {
                  <tr [class.row-selected]="selected()?.id === inspection.id" (click)="select(inspection)">
                    <td class="mono">{{ inspection.returnNo }}</td>
                    <td>{{ inspection.productName }}</td>
                    <td class="mono">{{ inspection.batchNo || '-' }}</td>
                    <td class="mono">{{ inspection.quantity }}</td>
                    <td><span class="badge" [class.badge-ok]="inspection.returnQuality === 'OK'" [class.badge-warn]="inspection.returnQuality !== 'OK'">{{ inspection.returnQuality }}</span></td>
                    <td><span class="badge" [ngClass]="statusClass(inspection.status)">{{ statusLabel(inspection.status) }}</span></td>
                    <td class="mono">{{ inspection.decisionAt ? (inspection.decisionAt | date: 'yyyy-MM-dd HH:mm') : '-' }}</td>
                    <td class="action-cell">
                      <button class="btn btn-ghost btn-sm" [disabled]="inspection.status !== 'PENDING'" (click)="approve(inspection, $event)">Zatwierdz</button>
                      <button class="btn btn-ghost btn-sm" [disabled]="inspection.status !== 'PENDING'" (click)="reject(inspection, $event)">Odrzuc</button>
                      <button class="btn btn-ghost btn-sm" [disabled]="inspection.status !== 'PENDING'" (click)="dispose(inspection, $event)">Utylizuj</button>
                    </td>
                  </tr>
                }
                @if (filteredInspections().length === 0) {
                  <tr><td colspan="8" class="dim">Brak inspekcji do wyswietlenia.</td></tr>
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
              <div class="report-card-label">Decyzja jakosciowa</div>
              <div class="order-details-title mono">{{ item.returnNo }}</div>
              <div class="dim">{{ item.productName }} / {{ item.batchNo || '-' }}</div>

              <div class="invoice-details-grid">
                <div><span>Status</span><strong>{{ statusLabel(item.status) }}</strong></div>
                <div><span>Jakosc zwrotu</span><strong>{{ item.returnQuality }}</strong></div>
                <div><span>Ilosc</span><strong>{{ item.quantity }}</strong></div>
                <div><span>Partia</span><strong>{{ item.stockEntryId }}</strong></div>
                <div><span>Decyzja</span><strong>{{ item.decisionAt ? (item.decisionAt | date: 'yyyy-MM-dd HH:mm') : '-' }}</strong></div>
                <div><span>Operator</span><strong>{{ item.decisionBy || '-' }}</strong></div>
              </div>

              <label class="form-label">Operator</label>
              <div class="decision-operator-field mono">{{ currentOperator() }}</div>

              <label class="form-label">Notatka</label>
              <textarea class="filter-input textarea-input decision-textarea" [(ngModel)]="notes" placeholder="Uzasadnienie decyzji"></textarea>

              <div class="action-row">
                <button class="btn" [disabled]="item.status !== 'PENDING'" (click)="approve(item)">Przywroc do sprzedazy</button>
                <button class="btn btn-ghost" [disabled]="item.status !== 'PENDING'" (click)="reject(item)">Zablokuj</button>
                <button class="btn btn-ghost" [disabled]="item.status !== 'PENDING'" (click)="dispose(item)">Zutylizuj</button>
              </div>
            </aside>
          }
        </div>
      </div>
    </div>
  `
})
export class QualityInspectionsViewComponent implements OnInit {
  private readonly api = inject(QualityInspectionApiService);
  private readonly authSession = inject(AuthSessionService);

  readonly inspections = signal<QualityInspectionResponseDto[]>([]);
  readonly selected = signal<QualityInspectionResponseDto | null>(null);
  readonly error = signal<string | null>(null);

  search = '';
  status: QualityInspectionStatus | 'ALL' = 'PENDING';
  page = 0;
  pageSize = 10;
  totalElements = 0;

  totalPages(): number {
    return Math.max(1, Math.ceil(this.totalElements / this.pageSize));
  }

  ngOnInit(): void {
    this.load();
  }

  filteredInspections(): QualityInspectionResponseDto[] {
    const phrase = this.search.trim().toLowerCase();
    if (!phrase) {
      return this.inspections();
    }
    return this.inspections().filter((item) => [item.returnNo, item.productName, item.batchNo, item.status, item.returnQuality]
      .some((value) => (value ?? '').toLowerCase().includes(phrase)));
  }

  select(item: QualityInspectionResponseDto): void {
    this.selected.set(item);
    this.notes = item.notes ?? '';
  }

  notes = '';

  approve(item: QualityInspectionResponseDto, event?: Event): void {
    event?.stopPropagation();
    this.api.approve(item.id, this.decisionRequest()).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie zatwierdzic kontroli jakosci') });
  }

  reject(item: QualityInspectionResponseDto, event?: Event): void {
    event?.stopPropagation();
    this.api.reject(item.id, this.decisionRequest()).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie odrzucic kontroli jakosci') });
  }

  dispose(item: QualityInspectionResponseDto, event?: Event): void {
    event?.stopPropagation();
    this.api.dispose(item.id, this.decisionRequest()).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie zutylizowac partii') });
  }

  previousPage(): void {
    this.page = Math.max(0, this.page - 1);
    this.load();
  }

  nextPage(): void {
    this.page += 1;
    this.load();
  }

  statusLabel(status: QualityInspectionStatus): string {
    const labels: Record<QualityInspectionStatus, string> = {
      PENDING: 'Oczekuje',
      APPROVED: 'Zatwierdzona',
      REJECTED: 'Odrzucona',
      DISPOSED: 'Zutylizowana'
    };
    return labels[status];
  }

  statusClass(status: QualityInspectionStatus): string {
    if (status === 'APPROVED') return 'badge-ok';
    if (status === 'REJECTED' || status === 'DISPOSED') return 'badge-danger';
    return 'badge-warn';
  }

  load(): void {
    const status = this.status === 'ALL' ? undefined : this.status;
    this.api.getAll({ page: this.page, size: this.pageSize, sort: 'createdAt,desc', status }).subscribe({
      next: (response) => {
        this.inspections.set(response.content);
        this.totalElements = response.totalElements;
        this.selected.set(response.content[0] ?? null);
        if (response.content[0]) {
          this.notes = response.content[0].notes ?? '';
        }
      },
      error: () => this.error.set('Nie udalo sie pobrac kontroli jakosci')
    });
  }

  private decisionRequest() {
    return {
      notes: this.notes.trim() || null,
      decisionBy: this.currentOperator()
    };
  }

  currentOperator(): string {
    return this.authSession.username ?? 'unknown';
  }
}
