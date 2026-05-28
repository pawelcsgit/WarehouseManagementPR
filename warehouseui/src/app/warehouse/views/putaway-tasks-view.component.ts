import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { PutawayTaskResponseDto, PutawayTaskStatus } from '../../models/dto';
import { PutawayTaskApiService } from '../../services/api';

@Component({
  selector: 'app-putaway-tasks-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Putaway</span><span class="page-subtitle">// odlozenie dostaw na lokacje</span></div>
      <div class="content-pad">
        <div class="filter-bar">
          <select [(ngModel)]="statusFilter" (change)="load()">
            <option [ngValue]="''">Wszystkie statusy</option>
            @for (status of statuses; track status) { <option [ngValue]="status">{{ status }}</option> }
          </select>
          <button class="btn ghost" (click)="load()">Odswiez</button>
        </div>

        <div class="table-wrap">
          <table>
            <thead>
              <tr><th>Task</th><th>Produkt</th><th>Partia</th><th>Ilosc</th><th>Docelowa lokacja</th><th>Status</th><th>Akcja</th></tr>
            </thead>
            <tbody>
              @for (task of tasks(); track task.id) {
                <tr>
                  <td class="mono">{{ task.taskNo }}</td>
                  <td>{{ task.productName }}</td>
                  <td class="mono dim">{{ task.batchNo || '-' }}</td>
                  <td class="mono">{{ task.quantity }}</td>
                  <td>
                    <input class="filter-input small-input" placeholder="Kod lokacji" [(ngModel)]="targetCodes[task.id]" [disabled]="task.status === 'COMPLETED' || task.status === 'CANCELLED'" />
                    <span class="dim">{{ task.targetLocationCode || '' }}</span>
                  </td>
                  <td><span class="badge" [ngClass]="statusClass(task.status)">{{ task.status }}</span></td>
                  <td class="action-cell">
                    @if (task.status === 'OPEN') { <button class="btn ghost" (click)="start(task.id)">Start</button> }
                    @if (task.status === 'OPEN' || task.status === 'IN_PROGRESS') { <button class="btn" (click)="confirm(task)">Potwierdz</button> }
                    @if (task.status !== 'COMPLETED' && task.status !== 'CANCELLED') { <button class="btn danger" (click)="cancel(task.id)">Anuluj</button> }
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
export class PutawayTasksViewComponent implements OnInit {
  private readonly putawayApi = inject(PutawayTaskApiService);
  readonly tasks = signal<PutawayTaskResponseDto[]>([]);
  readonly error = signal<string | null>(null);
  readonly statuses: PutawayTaskStatus[] = ['OPEN', 'IN_PROGRESS', 'COMPLETED', 'CANCELLED'];
  statusFilter: PutawayTaskStatus | '' = 'OPEN';
  targetCodes: Record<number, string> = {};

  ngOnInit(): void { this.load(); }

  load(): void {
    this.putawayApi.getTasks({ page: 0, size: 100, sort: 'createdAt,desc', status: this.statusFilter || null }).subscribe({
      next: (response) => { this.tasks.set(response.content); this.error.set(null); },
      error: () => this.error.set('Nie udalo sie pobrac putaway taskow')
    });
  }

  start(id: number): void {
    this.putawayApi.start(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie rozpoczac taska') });
  }

  confirm(task: PutawayTaskResponseDto): void {
    const locationCode = (this.targetCodes[task.id] || task.targetLocationCode || '').trim();
    this.putawayApi.confirm(task.id, { locationCode: locationCode || null, completedBy: 'operator' }).subscribe({
      next: () => this.load(),
      error: () => this.error.set('Nie udalo sie potwierdzic putaway')
    });
  }

  cancel(id: number): void {
    this.putawayApi.cancel(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie anulowac taska') });
  }

  statusClass(status: PutawayTaskStatus): string {
    if (status === 'COMPLETED') return 'badge-ok';
    if (status === 'CANCELLED') return 'badge-danger';
    if (status === 'IN_PROGRESS') return 'badge-warn';
    return '';
  }
}