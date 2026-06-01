import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { MovementType, StockMovementResponseDto } from '../../models/dto';
import { StockApiService } from '../../services/api';

@Component({
  selector: 'app-movements-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Ruchy magazynowe</span>
        <span class="page-subtitle">// {{ totalElements() }} operacji</span>
      </div>

      <div class="content-pad">
        @if (error()) {
          <div class="login-error">{{ error() }}</div>
        }

        <div class="filter-bar">
          <select class="filter-select" [(ngModel)]="movementType" (change)="reload()">
            <option value="">Wszystkie typy</option>
            <option value="IN">Przyjecia</option>
            <option value="OUT">Wydania</option>
            <option value="DISPOSAL">Utylizacje</option>
          </select>
          <input class="filter-input" type="text" placeholder="Powod / reason..." [(ngModel)]="reason" (input)="reload()" />
          <input class="filter-input" type="datetime-local" [(ngModel)]="movedFrom" (change)="reload()" />
          <input class="filter-input" type="datetime-local" [(ngModel)]="movedTo" (change)="reload()" />
          <select class="filter-select" [(ngModel)]="pageSize" (change)="onPageSizeChange()">
            <option [ngValue]="10">10 / strona</option>
            <option [ngValue]="25">25 / strona</option>
            <option [ngValue]="50">50 / strona</option>
          </select>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr>
                <th><button class="th-button" (click)="sortBy('movedAt')">Data</button></th>
                <th>Typ</th>
                <th>Produkt ID</th>
                <th>Partia ID</th>
                <th>Ilosc</th>
                <th>Powod</th>
                <th>Operacja</th>
              </tr>
            </thead>
            <tbody>
              @for (movement of movements(); track movement.id) {
                <tr>
                  <td class="mono">{{ movement.movedAt | date: 'yyyy-MM-dd HH:mm' }}</td>
                  <td><span class="badge" [class.badge-ok]="movement.movementType === 'IN'" [class.badge-warn]="movement.movementType === 'OUT'" [class.badge-danger]="movement.movementType === 'DISPOSAL'">{{ movement.movementType }}</span></td>
                  <td class="mono">{{ movement.productId }}</td>
                  <td class="mono">{{ movement.stockEntryId }}</td>
                  <td class="mono">{{ movement.quantity }}</td>
                  <td>{{ reasonLabel(movement) }}</td>
                  <td class="mono dim">{{ movement.operationId }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>

        <div class="pager">
          <button class="btn btn-ghost btn-sm" [disabled]="page === 0" (click)="previousPage()">Poprzednia</button>
          <span class="mono">Strona {{ page + 1 }} / {{ totalPages() }}</span>
          <button class="btn btn-ghost btn-sm" [disabled]="page + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
        </div>
      </div>
    </div>
  `
})
export class MovementsViewComponent implements OnInit {
  private readonly stockApi = inject(StockApiService);

  readonly movements = signal<StockMovementResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly totalElements = signal(0);
  readonly totalPages = signal(1);

  page = 0;
  pageSize = 10;
  sort = 'movedAt,desc';
  movementType: MovementType | '' = '';
  reason = '';
  movedFrom = '';
  movedTo = '';

  ngOnInit(): void {
    this.load();
  }

  reload(): void {
    this.page = 0;
    this.load();
  }

  onPageSizeChange(): void {
    this.page = 0;
    this.load();
  }

  sortBy(field: string): void {
    const [currentField, direction] = this.sort.split(',');
    this.sort = `${field},${currentField === field && direction === 'asc' ? 'desc' : 'asc'}`;
    this.load();
  }

  previousPage(): void {
    this.page = Math.max(0, this.page - 1);
    this.load();
  }

  nextPage(): void {
    this.page++;
    this.load();
  }

  reasonLabel(movement: StockMovementResponseDto): string {
    const reason = movement.reason?.trim();
    if (reason) {
      return reason;
    }
    return movement.movementType === 'OUT' ? 'ISSUE' : '-';
  }

  private load(): void {
    this.stockApi.getMovements({
      page: this.page,
      size: this.pageSize,
      sort: this.sort,
      movementType: this.movementType || undefined,
      reason: this.reason || undefined,
      movedFrom: this.toIsoDateTime(this.movedFrom),
      movedTo: this.toIsoDateTime(this.movedTo)
    }).subscribe({
      next: (response) => {
        this.movements.set(response.content);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(Math.max(1, response.totalPages));
      },
      error: () => this.error.set('Nie udalo sie pobrac ruchow magazynowych')
    });
  }

  private toIsoDateTime(value: string): string | undefined {
    return value ? `${value}:00` : undefined;
  }
}
