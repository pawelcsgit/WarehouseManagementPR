import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { GenerateWarehouseLayoutResponseDto, WarehouseLocationResponseDto, WarehouseLocationType, WarehouseTopologyNodeResponseDto } from '../../models/dto';
import { WarehouseLocationApiService } from '../../services/api';

@Component({
  selector: 'app-locations-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Lokalizacje</span><span class="page-subtitle">// topologia i pojemnosc magazynu</span></div>
      <div class="content-pad two-column-layout">
        <section class="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Kod</th><th>Typ</th><th>Strefa</th><th>Adres</th><th>Zajete</th><th>Rezerw.</th><th>Dostepne</th><th>Pojemnosc</th><th>Status</th>
              </tr>
            </thead>
            <tbody>
              @for (location of locations(); track location.id) {
                <tr>
                  <td class="mono">{{ location.code }}</td>
                  <td>{{ location.type }}</td>
                  <td>{{ location.zone || '-' }}</td>
                  <td class="mono dim">{{ address(location) }}</td>
                  <td class="mono">{{ location.usedQuantity }}</td>
                  <td class="mono dim">{{ location.reservedQuantity }}</td>
                  <td class="mono">{{ availablePercentLabel(location) }}</td>
                  <td>
                    <div class="capacity-cell">
                      <span class="mono">{{ capacityLabel(location) }}</span>
                      <span class="capacity-bar"><span [ngClass]="capacityClass(location.occupancyPercent)" [style.width.%]="barWidth(location.occupancyPercent)"></span></span>
                    </div>
                  </td>
                  <td>
                    @if (location.blocked) {
                      <span class="badge badge-danger">Zablokowana</span>
                    } @else {
                      <span class="badge" [class.badge-ok]="location.active" [class.badge-warn]="!location.active">{{ location.active ? 'Aktywna' : 'Nieaktywna' }}</span>
                    }
                  </td>
                </tr>
              }
            </tbody>
          </table>
        </section>
        <aside class="form-card">
          <div class="report-card-label">Nowa lokalizacja</div>
          <input class="filter-input" placeholder="Kod, np. A-01-02" [(ngModel)]="code" />
          <input class="filter-input" placeholder="Nazwa" [(ngModel)]="name" />
          <select class="filter-input" [(ngModel)]="type">
            @for (item of locationTypes; track item) { <option [ngValue]="item">{{ item }}</option> }
          </select>
          <input class="filter-input" placeholder="Strefa" [(ngModel)]="zone" />
          <div class="filter-bar compact">
            <input class="filter-input" placeholder="Alejka" [(ngModel)]="aisle" />
            <input class="filter-input" placeholder="Regal" [(ngModel)]="rack" />
          </div>
          <div class="filter-bar compact">
            <input class="filter-input" placeholder="Polka" [(ngModel)]="shelf" />
            <input class="filter-input" placeholder="Bin" [(ngModel)]="bin" />
          </div>
          <div class="filter-bar compact">
            <input class="filter-input" type="number" min="1" placeholder="Szer. cm" [(ngModel)]="widthCm" />
            <input class="filter-input" type="number" min="1" placeholder="Dl. cm" [(ngModel)]="lengthCm" />
          </div>
          <input class="filter-input" type="number" min="0" placeholder="Pojemnosc" [(ngModel)]="capacityQuantity" />
          <label class="checkline"><input type="checkbox" [(ngModel)]="blocked" /> Zablokowana</label>
          @if (blocked) { <input class="filter-input" placeholder="Powod blokady" [(ngModel)]="blockedReason" /> }
          <button class="btn" [disabled]="!code.trim() || !name.trim()" (click)="create()">Dodaj</button>

          <hr class="form-divider" />
          <div class="report-card-label">Kreator magazynu</div>
          <input class="filter-input" placeholder="Prefiks kodu, np. WMS" [(ngModel)]="layoutCodePrefix" />
          <input class="filter-input" placeholder="Strefa, np. COLD" [(ngModel)]="layoutZone" />
          <input class="filter-input" placeholder="Nazwa bazowa" [(ngModel)]="layoutNamePrefix" />
          <select class="filter-input" [(ngModel)]="layoutType">
            @for (item of locationTypes; track item) { <option [ngValue]="item">{{ item }}</option> }
          </select>
          <div class="generator-grid">
            <label>Alejki<input class="filter-input" type="number" min="1" max="50" [(ngModel)]="layoutAisleCount" /></label>
            <label>Regaly<input class="filter-input" type="number" min="1" max="100" [(ngModel)]="layoutRacksPerAisle" /></label>
            <label>Polki<input class="filter-input" type="number" min="1" max="50" [(ngModel)]="layoutShelvesPerRack" /></label>
            <label>Biny<input class="filter-input" type="number" min="1" max="50" [(ngModel)]="layoutBinsPerShelf" /></label>
          </div>
          <div class="generator-grid">
            <label>Szer. polki cm<input class="filter-input" type="number" min="1" [(ngModel)]="layoutWidthCm" /></label>
            <label>Dl. polki cm<input class="filter-input" type="number" min="1" [(ngModel)]="layoutLengthCm" /></label>
          </div>
          <input class="filter-input" type="number" min="0" placeholder="Pojemnosc kazdej lokacji" [(ngModel)]="layoutCapacityQuantity" />
          <div class="layout-preview mono dim">Wygeneruje: {{ plannedLocationCount() }} lokacji</div>
          <button class="btn" [disabled]="!canGenerateLayout()" (click)="generateLayout()">Utworz topologie</button>
          @if (layoutResult()) {
            <div class="generator-result mono">
              Utworzono {{ layoutResult()?.createdLocations }}, pominieto {{ layoutResult()?.skippedExisting }} z {{ layoutResult()?.requestedLocations }}.
            </div>
          }
          @if (error()) { <div class="login-error">{{ error() }}</div> }
        </aside>
      </div>

      <div class="content-pad">
        <section class="topology-panel">
          <div class="report-card-label">Topologia magazynu</div>
          <div class="topology-tree">
            @for (zone of topology(); track zone.key) {
              <div class="topology-node zone-node">
                <div class="topology-row"><span>{{ zone.label }}</span><span class="mono dim">{{ nodeCapacityLabel(zone) }}</span></div>
                @for (aisle of zone.children; track aisle.key) {
                  <div class="topology-node aisle-node">
                    <div class="topology-row"><span>{{ aisle.label }}</span><span class="mono dim">{{ nodeCapacityLabel(aisle) }}</span></div>
                    @for (rack of aisle.children; track rack.key) {
                      <div class="topology-node rack-node">
                        <div class="topology-row"><span>{{ rack.label }}</span><span class="mono dim">{{ nodeCapacityLabel(rack) }}</span></div>
                        @for (shelf of rack.children; track shelf.key) {
                          <div class="topology-node shelf-node">
                            <div class="topology-row"><span>{{ shelf.label }}</span><span class="mono dim">{{ nodeCapacityLabel(shelf) }}</span></div>
                            <div class="location-grid">
                              @for (node of shelf.children; track node.key) {
                                <div class="location-tile" [class.full]="isFull(node)" [class.warn]="isAlmostFull(node)">
                                  <div class="location-code mono">{{ node.location?.code }}</div>
                                  <div class="dim">{{ node.location?.type }} | {{ node.location?.name }}</div>
                                  <div class="capacity-cell compact-cell">
                                    <span class="mono">{{ nodeCapacityLabel(node) }}</span>
                                    <span class="capacity-bar"><span [ngClass]="capacityClass(node.occupancyPercent)" [style.width.%]="barWidth(node.occupancyPercent)"></span></span>
                                  </div>
                                </div>
                              }
                            </div>
                          </div>
                        }
                      </div>
                    }
                  </div>
                }
              </div>
            }
          </div>
        </section>
      </div>
    </div>
  `,
  styles: [`
    .capacity-cell { display: grid; gap: 6px; min-width: 120px; }
    .capacity-cell.compact-cell { min-width: 0; }
    .capacity-bar { display: block; height: 6px; border: 1px solid var(--line); background: rgba(255,255,255,.04); overflow: hidden; }
    .capacity-bar span { display: block; height: 100%; background: var(--ok); }
    .capacity-bar span.warn { background: var(--warn); }
    .capacity-bar span.danger { background: var(--danger); }
    .form-divider { border: 0; border-top: 1px solid var(--line); margin: 16px 0; }
    .generator-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px; }
    .generator-grid label { display: grid; gap: 4px; color: var(--muted); font-size: 11px; text-transform: uppercase; letter-spacing: .08em; }
    .layout-preview, .generator-result { border: 1px solid var(--line); background: rgba(255,255,255,.03); padding: 8px; }
    .topology-panel { border: 1px solid var(--line); background: var(--panel); padding: 16px; }
    .topology-tree { display: grid; gap: 10px; margin-top: 12px; }
    .topology-node { border-left: 1px solid var(--line); padding-left: 12px; display: grid; gap: 8px; }
    .zone-node { border-left-color: var(--accent); }
    .topology-row { display: flex; justify-content: space-between; gap: 16px; padding: 8px 10px; background: rgba(255,255,255,.03); border: 1px solid var(--line); }
    .location-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(220px, 1fr)); gap: 8px; }
    .location-tile { border: 1px solid var(--line); background: rgba(0,0,0,.18); padding: 10px; display: grid; gap: 6px; }
    .location-tile.warn { border-color: color-mix(in srgb, var(--warn), transparent 50%); }
    .location-tile.full { border-color: color-mix(in srgb, var(--danger), transparent 35%); }
    .location-code { color: var(--accent); }
  `]
})
export class LocationsViewComponent implements OnInit {
  private readonly locationApi = inject(WarehouseLocationApiService);
  readonly locations = signal<WarehouseLocationResponseDto[]>([]);
  readonly topology = signal<WarehouseTopologyNodeResponseDto[]>([]);
  readonly layoutResult = signal<GenerateWarehouseLayoutResponseDto | null>(null);
  readonly error = signal<string | null>(null);
  readonly locationTypes: WarehouseLocationType[] = ['RECEIVING', 'PICKING', 'BULK', 'SINGLE', 'PACKING', 'SHIPPING', 'QUARANTINE', 'DAMAGED', 'RETURNS', 'DISPOSAL'];

  code = '';
  name = '';
  zone = '';
  type: WarehouseLocationType = 'BULK';
  aisle = '';
  rack = '';
  shelf = '';
  bin = '';
  capacityQuantity: number | null = null;
  widthCm: number | null = null;
  lengthCm: number | null = null;
  blocked = false;
  blockedReason = '';

  layoutCodePrefix = 'WMS';
  layoutZone = 'A';
  layoutNamePrefix = 'Lokacja';
  layoutType: WarehouseLocationType = 'BULK';
  layoutAisleCount = 1;
  layoutRacksPerAisle = 2;
  layoutShelvesPerRack = 3;
  layoutBinsPerShelf = 1;
  layoutCapacityQuantity: number | null = 100;
  layoutWidthCm: number | null = 1000;
  layoutLengthCm: number | null = 100;

  ngOnInit(): void { this.load(); }

  create(): void {
    this.locationApi.create({
      code: this.code,
      name: this.name,
      zone: this.zone || null,
      active: true,
      type: this.type,
      aisle: this.aisle || null,
      rack: this.rack || null,
      shelf: this.shelf || null,
      bin: this.bin || null,
      capacityQuantity: this.capacityQuantity,
      widthCm: this.widthCm,
      lengthCm: this.lengthCm,
      blocked: this.blocked,
      blockedReason: this.blocked ? this.blockedReason || null : null
    }).subscribe({
      next: () => { this.resetForm(); this.load(); },
      error: () => this.error.set('Nie udalo sie dodac lokalizacji')
    });
  }

  generateLayout(): void {
    this.locationApi.generateLayout({
      codePrefix: this.layoutCodePrefix,
      zone: this.layoutZone || null,
      namePrefix: this.layoutNamePrefix || null,
      type: this.layoutType,
      aisleCount: Number(this.layoutAisleCount),
      racksPerAisle: Number(this.layoutRacksPerAisle),
      shelvesPerRack: Number(this.layoutShelvesPerRack),
      binsPerShelf: Number(this.layoutBinsPerShelf),
      capacityQuantity: this.layoutCapacityQuantity === null ? null : Number(this.layoutCapacityQuantity),
      widthCm: this.layoutWidthCm === null ? null : Number(this.layoutWidthCm),
      lengthCm: this.layoutLengthCm === null ? null : Number(this.layoutLengthCm),
      active: true
    }).subscribe({
      next: (response) => { this.layoutResult.set(response); this.error.set(null); this.load(); },
      error: () => this.error.set('Nie udalo sie utworzyc topologii magazynu')
    });
  }

  plannedLocationCount(): number {
    const values = [
      Number(this.layoutAisleCount),
      Number(this.layoutRacksPerAisle),
      Number(this.layoutShelvesPerRack),
      Number(this.layoutBinsPerShelf)
    ];
    if (values.some(value => !Number.isFinite(value) || value < 1)) {
      return 0;
    }
    return values.reduce((total, value) => total * value, 1);
  }

  canGenerateLayout(): boolean {
    const planned = this.plannedLocationCount();
    return !!this.layoutCodePrefix.trim() && planned > 0 && planned <= 5000;
  }

  address(location: WarehouseLocationResponseDto): string {
    return [location.aisle, location.rack, location.shelf, location.bin].filter(Boolean).join('-') || '-';
  }

  capacityLabel(location: WarehouseLocationResponseDto): string {
    if (location.capacityAreaCm2 !== null && location.capacityAreaCm2 !== undefined) {
      return `${location.usedAreaCm2}/${location.capacityAreaCm2} cm2 (${location.occupancyPercent ?? 0}%)`;
    }
    if (location.capacityQuantity === null || location.capacityQuantity === undefined) {
      return `${location.usedQuantity}/bez limitu`;
    }
    return `${location.usedQuantity}/${location.capacityQuantity} (${location.occupancyPercent ?? 0}%)`;
  }

  availablePercentLabel(location: WarehouseLocationResponseDto): string {
    if (location.occupancyPercent === null || location.occupancyPercent === undefined) {
      return '100%';
    }
    const availablePercent = Math.max(0, Math.min(100, 100 - location.occupancyPercent));
    return `${this.roundPercent(availablePercent)}%`;
  }

  nodeCapacityLabel(node: WarehouseTopologyNodeResponseDto): string {
    if (node.capacityAreaCm2 !== null && node.capacityAreaCm2 !== undefined) {
      return `${node.usedAreaCm2}/${node.capacityAreaCm2} cm2 | wolne ${node.availableAreaCm2 ?? 0}`;
    }
    if (node.capacityQuantity === null || node.capacityQuantity === undefined) {
      return `${node.usedQuantity}/bez limitu`;
    }
    return `${node.usedQuantity}/${node.capacityQuantity} | wolne ${node.availableQuantity ?? 0}`;
  }

  barWidth(value: number | null): number {
    return Math.max(0, Math.min(100, value ?? 0));
  }

  capacityClass(value: number | null): string {
    if ((value ?? 0) >= 100) return 'danger';
    if ((value ?? 0) >= 80) return 'warn';
    return '';
  }

  private roundPercent(value: number): number {
    return Math.round(value * 100) / 100;
  }

  isFull(node: WarehouseTopologyNodeResponseDto): boolean {
    return (node.occupancyPercent ?? 0) >= 100;
  }

  isAlmostFull(node: WarehouseTopologyNodeResponseDto): boolean {
    const occupancy = node.occupancyPercent ?? 0;
    return occupancy >= 80 && occupancy < 100;
  }

  private resetForm(): void {
    this.code = '';
    this.name = '';
    this.zone = '';
    this.type = 'BULK';
    this.aisle = '';
    this.rack = '';
    this.shelf = '';
    this.bin = '';
    this.capacityQuantity = null;
    this.widthCm = null;
    this.lengthCm = null;
    this.blocked = false;
    this.blockedReason = '';
    this.error.set(null);
  }

  private load(): void {
    this.locationApi.getAll({ page: 0, size: 100, sort: 'code,asc' }).subscribe({
      next: (response) => this.locations.set(this.sortLocations(response.content)),
      error: () => this.error.set('Nie udalo sie pobrac lokalizacji')
    });
    this.locationApi.getTopology().subscribe({
      next: (response) => this.topology.set(response),
      error: () => this.error.set('Nie udalo sie pobrac topologii magazynu')
    });
  }

  private sortLocations(locations: WarehouseLocationResponseDto[]): WarehouseLocationResponseDto[] {
    return [...locations].sort((a, b) => {
      const typeOrder = this.locationTypeOrder(a) - this.locationTypeOrder(b);
      if (typeOrder !== 0) {
        return typeOrder;
      }
      return a.code.localeCompare(b.code);
    });
  }

  private locationTypeOrder(location: WarehouseLocationResponseDto): number {
    if (location.type === 'SINGLE') {
      return 0;
    }
    if (location.type === 'BULK') {
      return 1;
    }
    return 2;
  }
}
