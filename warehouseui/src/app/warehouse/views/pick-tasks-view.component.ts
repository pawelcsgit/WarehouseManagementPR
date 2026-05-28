import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { PickTaskResponseDto, PickTaskStatus } from '../../models/dto';
import { PickTaskApiService } from '../../services/api';

@Component({
  selector: 'app-pick-tasks-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Picking</span><span class="page-subtitle">// kompletacja zamowien</span></div>
      <div class="content-pad">
        <div class="filter-bar">
          <select [(ngModel)]="statusFilter" (change)="load()">
            <option [ngValue]="''">Wszystkie statusy</option>
            @for (status of statuses; track status) { <option [ngValue]="status">{{ status }}</option> }
          </select>
          <input class="filter-input" type="number" placeholder="Order ID" [(ngModel)]="orderIdFilter" />
          <button class="btn ghost" (click)="load()">Odswiez</button>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Task</th><th>Zamowienie</th><th>Produkt</th><th>Lokacja</th><th>Partia</th><th>Ilosc</th><th>Status</th><th>Akcja</th></tr>
            </thead>
            <tbody>
              @for (task of tasks(); track task.id) {
                <tr>
                  <td class="mono">{{ task.taskNo }}</td>
                  <td class="mono dim">{{ task.orderNo }}</td>
                  <td>{{ task.productName }}</td>
                  <td class="mono">{{ task.sourceLocationCode || '-' }}</td>
                  <td class="mono dim">{{ task.batchNo || '-' }}</td>
                  <td class="mono">{{ task.quantityPicked }}/{{ task.quantityRequested }}</td>
                  <td><span class="badge" [ngClass]="statusClass(task.status)">{{ task.status }}</span></td>
                  <td class="action-cell pick-action">
                    @if (task.status === 'OPEN') { <button class="btn ghost" (click)="start(task.id)">Start</button> }
                    @if (task.status === 'OPEN' || task.status === 'IN_PROGRESS') {
                      <input class="filter-input small-input" type="number" min="0" [max]="task.quantityRequested" [(ngModel)]="pickedQuantities[task.id]" [placeholder]="task.quantityRequested + ''" />
                      <input class="filter-input small-input" placeholder="Lokacja" [(ngModel)]="sourceCodes[task.id]" />
                      <button class="btn" (click)="confirm(task)">Potwierdz</button>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </div>
        @if (error()) { <div class="login-error">{{ error() }}</div> }
      </div>
    </div>
  `
})
export class PickTasksViewComponent implements OnInit {
  private readonly pickApi = inject(PickTaskApiService);
  readonly tasks = signal<PickTaskResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly statuses: PickTaskStatus[] = ['OPEN', 'IN_PROGRESS', 'PICKED', 'SHORT_PICKED', 'CANCELLED'];
  statusFilter: PickTaskStatus | '' = 'OPEN';
  orderIdFilter: number | null = null;
  pickedQuantities: Record<number, number | null> = {};
  sourceCodes: Record<number, string> = {};

  ngOnInit(): void { this.load(); }

  load(): void {
    this.pickApi.getTasks({ page: 0, size: 100, sort: 'createdAt,desc', status: this.statusFilter || null, orderId: this.orderIdFilter || null }).subscribe({
      next: (response) => { this.tasks.set(response.content); this.error.set(null); },
      error: () => this.error.set('Nie udalo sie pobrac pick taskow')
    });
  }

  start(id: number): void {
    this.pickApi.start(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie rozpoczac taska') });
  }

  confirm(task: PickTaskResponseDto): void {
    const pickedQuantity = this.pickedQuantities[task.id] ?? task.quantityRequested;
    this.pickApi.confirm(task.id, {
      pickedQuantity,
      pickedBy: 'operator',
      sourceLocationCode: (this.sourceCodes[task.id] || task.sourceLocationCode || '').trim() || null,
      batchNo: task.batchNo,
      barcode: task.barcode
    }).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nie udalo sie potwierdzic pick taska')
    });
  }

  statusClass(status: PickTaskStatus): string {
    if (status === 'PICKED') return 'badge-ok';
    if (status === 'SHORT_PICKED' || status === 'IN_PROGRESS') return 'badge-warn';
    if (status === 'CANCELLED') return 'badge-danger';
    return '';
  }
}