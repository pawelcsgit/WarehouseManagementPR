import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';

import { CustomerReturnResponseDto } from '../../models/dto';
import { CustomerReturnApiService } from '../../services/api';

@Component({
  selector: 'app-returns-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header"><span class="page-title">Zwroty</span><span class="page-subtitle">// zwroty od klientow</span></div>
      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }
        <div class="table-wrap">
          <table>
            <thead><tr><th>Numer</th><th>Zamowienie</th><th>Produkt</th><th>Partia</th><th>Ilosc</th><th>Jakosc</th><th>Data</th><th>Powod</th></tr></thead>
            <tbody>
              @for (item of returns(); track item.id) {
                <tr>
                  <td class="mono">{{ item.returnNo }}</td>
                  <td class="mono">{{ item.orderNo || '-' }}</td>
                  <td>{{ item.productName }}</td>
                  <td class="mono">{{ item.stockEntryId || '-' }}</td>
                  <td class="mono">{{ item.quantity }}</td>
                  <td><span class="badge" [class.badge-ok]="item.quality === 'OK'" [class.badge-danger]="item.quality !== 'OK'">{{ item.quality }}</span></td>
                  <td class="mono">{{ item.returnedAt | date: 'yyyy-MM-dd HH:mm' }}</td>
                  <td>{{ item.reason || '-' }}</td>
                </tr>
              }
            </tbody>
          </table>
        </div>
      </div>
    </div>
  `
})
export class ReturnsViewComponent implements OnInit {
  private readonly api = inject(CustomerReturnApiService);
  readonly returns = signal<CustomerReturnResponseDto[]>([]);
  readonly error = signal<string | null>(null);

  ngOnInit(): void { this.load(); }

  private load(): void {
    this.api.getAll({ page: 0, size: 50, sort: 'returnedAt,desc' }).subscribe({
      next: (response) => this.returns.set(response.content),
      error: () => this.error.set('Nie udalo sie pobrac zwrotow')
    });
  }
}