import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { SupplierResponseDto } from '../../models/dto';
import { SupplierApiService } from '../../services/api';

@Component({
  selector: 'app-suppliers-view',
  standalone: true,
  imports: [CommonModule, FormsModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Dostawcy</span>
        <span class="page-subtitle">// {{ totalElements() }} kontrahentow</span>
      </div>
      <div class="content-pad two-column-layout">
        <section class="table-wrap">
          <table>
            <thead><tr><th>Nazwa</th><th>NIP</th><th>Email</th><th>Telefon</th><th>Status</th></tr></thead>
            <tbody>
              @for (supplier of suppliers(); track supplier.id) {
                <tr>
                  <td>{{ supplier.name }}</td>
                  <td class="mono">{{ supplier.taxId || '-' }}</td>
                  <td>{{ supplier.email || '-' }}</td>
                  <td class="mono">{{ supplier.phone || '-' }}</td>
                  <td><span class="badge" [class.badge-ok]="supplier.active" [class.badge-danger]="!supplier.active">{{ supplier.active ? 'Aktywny' : 'Nieaktywny' }}</span></td>
                </tr>
              }
            </tbody>
          </table>
        </section>

        <aside class="form-card">
          <div class="report-card-label">Nowy dostawca</div>
          <input class="filter-input" placeholder="Nazwa" [(ngModel)]="name" />
          <input class="filter-input" placeholder="NIP" [(ngModel)]="taxId" />
          <input class="filter-input" placeholder="Email" [(ngModel)]="email" />
          <input class="filter-input" placeholder="Telefon" [(ngModel)]="phone" />
          <button class="btn" [disabled]="!name.trim()" (click)="create()">Dodaj</button>
          @if (error()) { <div class="login-error">{{ error() }}</div> }
        </aside>
      </div>
    </div>
  `
})
export class SuppliersViewComponent implements OnInit {
  private readonly supplierApi = inject(SupplierApiService);

  readonly suppliers = signal<SupplierResponseDto[]>([]);
  readonly totalElements = signal(0);
  readonly error = signal<string | null>(null);

  name = '';
  taxId = '';
  email = '';
  phone = '';

  ngOnInit(): void { this.load(); }

  create(): void {
    this.supplierApi.create({ name: this.name, taxId: this.taxId || null, email: this.email || null, phone: this.phone || null, active: true }).subscribe({
      next: () => {
        this.name = ''; this.taxId = ''; this.email = ''; this.phone = '';
        this.load();
      },
      error: () => this.error.set('Nie udalo sie dodac dostawcy')
    });
  }

  private load(): void {
    this.supplierApi.getAll({ page: 0, size: 50, sort: 'name,asc' }).subscribe({
      next: (response) => { this.suppliers.set(response.content); this.totalElements.set(response.totalElements); },
      error: () => this.error.set('Nie udalo sie pobrac dostawcow')
    });
  }
}