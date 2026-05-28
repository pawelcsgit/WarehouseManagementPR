import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { forkJoin } from 'rxjs';

import { PickTaskResponseDto, PutawayTaskResponseDto } from '../../models/dto';
import { PickTaskApiService, PutawayTaskApiService } from '../../services/api';

type OperatorTask =
  | { kind: 'PICK'; task: PickTaskResponseDto }
  | { kind: 'PUTAWAY'; task: PutawayTaskResponseDto };

@Component({
  selector: 'app-operator-panel-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="operator-shell">
      <section class="operator-hero">
        <div>
          <div class="operator-kicker">Tryb operatora</div>
          <h1>Nastepne zadanie magazynowe</h1>
          <p>Jedno pole skanowania, duze akcje, minimum klikniec.</p>
        </div>
        <button class="operator-refresh" [disabled]="loading()" (click)="loadNextTask()">Odswiez</button>
      </section>

      <section class="operator-grid">
        <aside class="operator-card operator-scan-card">
          <label>Operator</label>
          <input class="operator-input" [(ngModel)]="operatorName" placeholder="operator" />

          <label>Skanuj kod</label>
          <input
            class="operator-scan-input mono"
            [(ngModel)]="scanValue"
            (keyup.enter)="applyScan()"
            autofocus
            placeholder="lokacja / barcode / batchNo"
          />
          <button class="operator-button secondary" (click)="applyScan()">Uzyj skanu</button>

          <div class="scan-hints">
            <div><span>Lokacja</span><strong class="mono">{{ scannedLocationCode || '-' }}</strong></div>
            <div><span>Barcode</span><strong class="mono">{{ scannedBarcode || '-' }}</strong></div>
            <div><span>Partia</span><strong class="mono">{{ scannedBatchNo || '-' }}</strong></div>
          </div>
        </aside>

        <main class="operator-card operator-task-card">
          @if (loading()) {
            <div class="operator-empty">Ladowanie nastepnego zadania...</div>
          } @else if (currentTask(); as current) {
            <div class="task-topline">
              <span class="operator-badge" [class.pick]="current.kind === 'PICK'" [class.putaway]="current.kind === 'PUTAWAY'">
                {{ current.kind === 'PICK' ? 'PICKING' : 'PUTAWAY' }}
              </span>
              <span class="mono dim">{{ taskNo(current) }}</span>
            </div>

            <div class="task-title">{{ productName(current) }}</div>
            <div class="task-subtitle mono">{{ primaryInstruction(current) }}</div>

            <div class="task-facts">
              <div><span>Status</span><strong>{{ status(current) }}</strong></div>
              <div><span>Ilosc</span><strong class="mono">{{ quantityLabel(current) }}</strong></div>
              <div><span>Lokacja</span><strong class="mono">{{ locationLabel(current) }}</strong></div>
              <div><span>Partia</span><strong class="mono">{{ batchLabel(current) }}</strong></div>
            </div>

            @if (current.kind === 'PICK') {
              <div class="quantity-panel">
                <label>Ilosc pobrana</label>
                <input class="operator-input" type="number" min="0" [max]="requestedQuantity(current)" [(ngModel)]="pickedQuantity" />
              </div>
            }

            <div class="operator-actions">
              @if (canStart(current)) {
                <button class="operator-button secondary" [disabled]="busy()" (click)="startCurrentTask()">Start</button>
              }
              <button class="operator-button primary" [disabled]="busy() || !canConfirm(current)" (click)="confirmCurrentTask()">Potwierdz</button>
              <button class="operator-button danger" [disabled]="busy()" (click)="toggleProblemMode()">Problem</button>
            </div>

            @if (problemMode()) {
              <div class="problem-box">
                <label>Powod problemu</label>
                <input class="operator-input" [(ngModel)]="problemReason" placeholder="np. brak towaru, zla lokacja, uszkodzona partia" />
                <button class="operator-button danger" [disabled]="busy()" (click)="reportProblem()">Zglos problem</button>
              </div>
            }
          } @else {
            <div class="operator-empty">
              <strong>Brak otwartych zadan.</strong>
              <span>Nie ma aktualnie pickingu ani putaway do wykonania.</span>
            </div>
          }
        </main>
      </section>

      @if (message()) { <div class="operator-message ok">{{ message() }}</div> }
      @if (error()) { <div class="operator-message danger">{{ error() }}</div> }
    </div>
  `,
  styles: [`
    .operator-shell { padding: 28px; display: grid; gap: 18px; min-height: calc(100vh - 48px); background: radial-gradient(circle at top right, rgba(240, 192, 64, .09), transparent 34%), var(--bg); }
    .operator-hero { display: flex; justify-content: space-between; gap: 16px; align-items: center; border: 1px solid var(--border); background: linear-gradient(135deg, rgba(240, 192, 64, .10), rgba(255,255,255,.025)); padding: 22px; }
    .operator-kicker { color: var(--accent); text-transform: uppercase; letter-spacing: .16em; font-size: 12px; font-weight: 800; }
    .operator-hero h1 { margin: 6px 0; font-size: clamp(26px, 4vw, 46px); line-height: 1; }
    .operator-hero p { margin: 0; color: var(--text2); }
    .operator-grid { display: grid; grid-template-columns: minmax(280px, 360px) minmax(420px, 1fr); gap: 18px; align-items: stretch; }
    .operator-card { border: 1px solid var(--border); background: rgba(22, 24, 32, .92); padding: 20px; display: grid; gap: 14px; }
    .operator-scan-card { align-content: start; }
    .operator-input, .operator-scan-input { width: 100%; border-radius: 2px; border: 1px solid var(--border2); background: var(--bg3); color: var(--text); }
    .operator-input { min-height: 46px; font-size: 18px; }
    .operator-scan-input { min-height: 72px; font-size: clamp(22px, 4vw, 34px); font-weight: 800; letter-spacing: .05em; }
    .operator-button, .operator-refresh { border: 1px solid transparent; min-height: 58px; padding: 0 22px; font-weight: 900; text-transform: uppercase; letter-spacing: .08em; cursor: pointer; }
    .operator-button.primary { background: var(--accent); color: #111; }
    .operator-button.secondary, .operator-refresh { background: transparent; color: var(--text); border-color: var(--border2); }
    .operator-button.danger { background: rgba(224, 85, 85, .15); color: var(--danger); border-color: rgba(224, 85, 85, .35); }
    .operator-button:disabled, .operator-refresh:disabled { opacity: .45; cursor: not-allowed; }
    .scan-hints { display: grid; gap: 8px; margin-top: 8px; }
    .scan-hints div, .task-facts div { display: flex; justify-content: space-between; gap: 14px; border-bottom: 1px solid var(--border); padding: 10px 0; }
    .scan-hints span, .task-facts span { color: var(--text3); text-transform: uppercase; font-size: 11px; letter-spacing: .08em; }
    .operator-task-card { align-content: start; }
    .task-topline { display: flex; justify-content: space-between; align-items: center; gap: 14px; }
    .operator-badge { display: inline-flex; padding: 8px 12px; border: 1px solid var(--border2); font-size: 12px; font-weight: 900; letter-spacing: .1em; }
    .operator-badge.pick { color: var(--info); border-color: rgba(80, 144, 224, .4); background: rgba(80, 144, 224, .12); }
    .operator-badge.putaway { color: var(--ok); border-color: rgba(80, 200, 120, .4); background: rgba(80, 200, 120, .12); }
    .task-title { font-size: clamp(32px, 6vw, 68px); line-height: .95; font-weight: 900; }
    .task-subtitle { color: var(--accent); font-size: clamp(18px, 3vw, 30px); font-weight: 800; }
    .task-facts { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 0 20px; }
    .task-facts strong { font-size: 20px; text-align: right; }
    .quantity-panel { display: grid; gap: 6px; max-width: 260px; }
    .operator-actions { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; margin-top: 4px; }
    .problem-box { display: grid; gap: 10px; border: 1px solid rgba(224, 85, 85, .25); background: rgba(224, 85, 85, .06); padding: 14px; }
    .operator-empty { min-height: 360px; display: grid; place-content: center; gap: 8px; text-align: center; color: var(--text2); }
    .operator-empty strong { color: var(--text); font-size: 24px; }
    .operator-message { margin-top: -6px; border: 1px solid var(--border); padding: 12px 14px; font-weight: 700; }
    .operator-message.ok { border-color: rgba(80, 200, 120, .35); color: var(--ok); background: rgba(80, 200, 120, .08); }
    .operator-message.danger { border-color: rgba(224, 85, 85, .35); color: var(--danger); background: rgba(224, 85, 85, .08); }
    @media (max-width: 980px) { .operator-grid { grid-template-columns: 1fr; } .operator-actions { grid-template-columns: 1fr; } .task-facts { grid-template-columns: 1fr; } }
  `]
})
export class OperatorPanelViewComponent implements OnInit {
  private readonly pickApi = inject(PickTaskApiService);
  private readonly putawayApi = inject(PutawayTaskApiService);

  readonly currentTask = signal<OperatorTask | null>(null);
  readonly loading = signal(false);
  readonly busy = signal(false);
  readonly error = signal<string | null>(null);
  readonly message = signal<string | null>(null);
  readonly problemMode = signal(false);

  operatorName = 'operator';
  scanValue = '';
  scannedLocationCode = '';
  scannedBarcode = '';
  scannedBatchNo = '';
  pickedQuantity: number | null = null;
  problemReason = '';

  ngOnInit(): void {
    this.loadNextTask();
  }

  loadNextTask(): void {
    this.loading.set(true);
    this.error.set(null);
    forkJoin({
      pickInProgress: this.pickApi.getTasks({ page: 0, size: 1, sort: 'createdAt,asc', status: 'IN_PROGRESS' }),
      putawayInProgress: this.putawayApi.getTasks({ page: 0, size: 1, sort: 'createdAt,asc', status: 'IN_PROGRESS' }),
      pickOpen: this.pickApi.getTasks({ page: 0, size: 1, sort: 'createdAt,asc', status: 'OPEN' }),
      putawayOpen: this.putawayApi.getTasks({ page: 0, size: 1, sort: 'createdAt,asc', status: 'OPEN' })
    }).subscribe({
      next: (result) => {
        const next = this.selectNextTask(result.pickInProgress.content[0], result.putawayInProgress.content[0], result.pickOpen.content[0], result.putawayOpen.content[0]);
        this.setCurrentTask(next);
        this.loading.set(false);
      },
      error: () => {
        this.currentTask.set(null);
        this.loading.set(false);
        this.error.set('Nie udalo sie pobrac zadan operatora');
      }
    });
  }

  applyScan(): void {
    const value = this.scanValue.trim();
    const current = this.currentTask();
    if (!value || !current) return;

    if (current.kind === 'PICK') {
      if (value === current.task.barcode) {
        this.scannedBarcode = value;
      } else if (current.task.batchNo && value.toUpperCase() === current.task.batchNo.toUpperCase()) {
        this.scannedBatchNo = value;
      } else {
        this.scannedLocationCode = value.toUpperCase();
      }
    } else {
      this.scannedLocationCode = value.toUpperCase();
    }

    this.scanValue = '';
    this.message.set('Skan zapisany');
  }

  startCurrentTask(): void {
    const current = this.currentTask();
    if (!current || !this.canStart(current)) return;
    this.busy.set(true);
    this.error.set(null);

    if (current.kind === 'PICK') {
      this.pickApi.start(current.task.id).subscribe({
        next: (task) => {
          this.currentTask.set({ kind: 'PICK', task });
          this.message.set('Zadanie rozpoczete');
          this.busy.set(false);
        },
        error: () => this.fail('Nie udalo sie rozpoczac zadania')
      });
      return;
    }

    this.putawayApi.start(current.task.id).subscribe({
      next: (task) => {
        this.currentTask.set({ kind: 'PUTAWAY', task });
        this.message.set('Zadanie rozpoczete');
        this.busy.set(false);
      },
      error: () => this.fail('Nie udalo sie rozpoczac zadania')
    });
  }

  confirmCurrentTask(): void {
    const current = this.currentTask();
    if (!current || !this.canConfirm(current)) return;
    this.busy.set(true);
    this.error.set(null);

    if (current.kind === 'PICK') {
      this.pickApi.confirm(current.task.id, {
        pickedQuantity: this.pickedQuantity ?? current.task.quantityRequested,
        pickedBy: this.operatorName || 'operator',
        sourceLocationCode: this.scannedLocationCode || current.task.sourceLocationCode,
        barcode: this.scannedBarcode || current.task.barcode,
        batchNo: this.scannedBatchNo || current.task.batchNo
      }).subscribe({ next: () => this.afterTaskDone('Picking potwierdzony'), error: () => this.fail('Nie udalo sie potwierdzic pickingu') });
      return;
    }

    this.putawayApi.confirm(current.task.id, {
      locationCode: this.scannedLocationCode || current.task.targetLocationCode,
      completedBy: this.operatorName || 'operator'
    }).subscribe({ next: () => this.afterTaskDone('Putaway potwierdzony'), error: () => this.fail('Nie udalo sie potwierdzic putaway') });
  }

  reportProblem(): void {
    const current = this.currentTask();
    if (!current) return;
    const reason = this.problemReason.trim() || 'Problem zgloszony przez operatora';
    this.busy.set(true);
    this.error.set(null);

    if (current.kind === 'PICK') {
      this.pickApi.confirm(current.task.id, {
        pickedQuantity: 0,
        pickedBy: this.operatorName || 'operator',
        sourceLocationCode: this.scannedLocationCode || current.task.sourceLocationCode,
        barcode: this.scannedBarcode || current.task.barcode,
        batchNo: this.scannedBatchNo || current.task.batchNo,
        shortageReason: reason
      }).subscribe({ next: () => this.afterTaskDone('Problem pickingu zapisany'), error: () => this.fail('Nie udalo sie zglosic problemu') });
      return;
    }

    this.putawayApi.cancel(current.task.id).subscribe({ next: () => this.afterTaskDone('Problem putaway zapisany'), error: () => this.fail('Nie udalo sie zglosic problemu') });
  }

  toggleProblemMode(): void {
    this.problemMode.update(value => !value);
  }

  canStart(current: OperatorTask): boolean {
    return current.task.status === 'OPEN';
  }

  canConfirm(current: OperatorTask): boolean {
    if (current.kind === 'PICK') {
      return current.task.status === 'OPEN' || current.task.status === 'IN_PROGRESS';
    }
    return (current.task.status === 'OPEN' || current.task.status === 'IN_PROGRESS') && !!(this.scannedLocationCode || current.task.targetLocationCode);
  }

  taskNo(current: OperatorTask): string {
    return current.task.taskNo;
  }

  productName(current: OperatorTask): string {
    return current.task.productName;
  }

  status(current: OperatorTask): string {
    return current.task.status;
  }

  batchLabel(current: OperatorTask): string {
    return current.task.batchNo || '-';
  }

  locationLabel(current: OperatorTask): string {
    return current.kind === 'PICK'
      ? current.task.sourceLocationCode || '-'
      : this.scannedLocationCode || current.task.targetLocationCode || 'zeskanuj lokacje';
  }

  quantityLabel(current: OperatorTask): string {
    return current.kind === 'PICK'
      ? `${current.task.quantityPicked}/${current.task.quantityRequested}`
      : `${current.task.quantity}`;
  }

  requestedQuantity(current: OperatorTask): number {
    return current.kind === 'PICK' ? current.task.quantityRequested : 0;
  }

  primaryInstruction(current: OperatorTask): string {
    if (current.kind === 'PICK') {
      return `Pobierz z ${current.task.sourceLocationCode || 'lokacji'} | ${current.task.quantityRequested} szt.`;
    }
    return `Odloz na ${current.task.targetLocationCode || 'zeskanowana lokacje'} | ${current.task.quantity} szt.`;
  }

  private selectNextTask(pickInProgress?: PickTaskResponseDto, putawayInProgress?: PutawayTaskResponseDto, pickOpen?: PickTaskResponseDto, putawayOpen?: PutawayTaskResponseDto): OperatorTask | null {
    if (pickInProgress) return { kind: 'PICK', task: pickInProgress };
    if (putawayInProgress) return { kind: 'PUTAWAY', task: putawayInProgress };
    if (pickOpen) return { kind: 'PICK', task: pickOpen };
    if (putawayOpen) return { kind: 'PUTAWAY', task: putawayOpen };
    return null;
  }

  private setCurrentTask(task: OperatorTask | null): void {
    this.currentTask.set(task);
    this.problemMode.set(false);
    this.problemReason = '';
    this.scanValue = '';
    this.scannedLocationCode = '';
    this.scannedBarcode = '';
    this.scannedBatchNo = '';
    this.pickedQuantity = task?.kind === 'PICK' ? task.task.quantityRequested : null;
  }

  private afterTaskDone(message: string): void {
    this.busy.set(false);
    this.message.set(message);
    this.loadNextTask();
  }

  private fail(message: string): void {
    this.busy.set(false);
    this.error.set(message);
  }
}