import { CommonModule } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';

import { InvoiceResponseDto, InvoiceStatus } from '../../models/dto';
import { InvoiceApiService } from '../../services/api';

@Component({
  selector: 'app-invoices-view',
  standalone: true,
  imports: [CommonModule],
  template: `
    <div class="view-block">
      <div class="page-header">
        <span class="page-title">Faktury</span>
        <span class="page-subtitle">// {{ totalElements() }} dokumentow</span>
      </div>

      <div class="content-pad">
        @if (error()) { <div class="login-error">{{ error() }}</div> }

        <div class="filter-bar">
          <input class="filter-input" type="text" placeholder="Szukaj numeru, zamowienia lub kontrahenta..." [value]="searchTerm()" (input)="onSearch($event)" />
          <select class="filter-select" [value]="statusFilter()" (change)="onStatusChange($event)">
            <option value="ALL">Wszystkie statusy</option>
            <option value="IMPORTED">Imported</option>
            <option value="MATCHED">Matched</option>
            <option value="APPROVED">Approved</option>
            <option value="PARTIALLY_PAID">Partially paid</option>
            <option value="PAID">Paid</option>
            <option value="REJECTED">Rejected</option>
          </select>
          <select class="filter-select" [value]="pageSize()" (change)="onPageSizeChange($event)">
            <option [value]="10">10 / strona</option>
            <option [value]="25">25 / strona</option>
            <option [value]="50">50 / strona</option>
          </select>
        </div>

        <div class="invoices-layout">
          <div class="table-wrap">
            <table>
              <thead>
                <tr>
                  <th><button class="th-button" (click)="sortBy('invoiceNo')">Numer</button></th>
                  <th><button class="th-button" (click)="sortBy('issueDate')">Data</button></th>
                  <th>Status</th>
                  <th>Dostawca</th>
                  <th>Zamowienie</th>
                  <th>Brutto</th>
                  <th>Zapłacono</th>
                  <th>Akcje</th>
                </tr>
              </thead>
              <tbody>
                @for (invoice of filteredInvoices(); track invoice.id) {
                  <tr [class.row-selected]="selectedInvoice()?.id === invoice.id" (click)="select(invoice)">
                    <td class="mono">{{ invoice.invoiceNo }}</td>
                    <td class="mono">{{ invoice.issueDate }}</td>
                    <td><span class="badge" [class.badge-ok]="invoice.status === 'PAID'" [class.badge-warn]="invoice.status !== 'PAID' && invoice.status !== 'REJECTED'" [class.badge-danger]="invoice.status === 'REJECTED'">{{ invoice.status }}</span></td>
                    <td>{{ invoice.supplierName || invoice.sellerName }}</td>
                    <td class="mono dim">{{ invoice.orderNo || invoice.sourceOrderNo || '-' }}</td>
                    <td class="mono">{{ invoice.totalGross | number: '1.2-2' }} zl</td>
                    <td class="mono">{{ invoice.paidAmount | number: '1.2-2' }} zl</td>
                    <td class="action-cell">
                      <button class="btn btn-ghost btn-sm" (click)="approve(invoice.id); $event.stopPropagation()">Approve</button>
                      <button class="btn btn-ghost btn-sm" (click)="reject(invoice.id); $event.stopPropagation()">Reject</button>
                      <button class="btn btn-ghost btn-sm" (click)="downloadPdf(invoice.id); $event.stopPropagation()">PDF</button>
                    </td>
                  </tr>
                }
                @if (filteredInvoices().length === 0) {
                  <tr><td colspan="8" class="dim">Brak faktur do wyswietlenia.</td></tr>
                }
              </tbody>
            </table>

            <div class="pager">
              <button class="btn btn-ghost btn-sm" [disabled]="page() === 0" (click)="previousPage()">Poprzednia</button>
              <span class="mono">Strona {{ page() + 1 }} / {{ totalPages() }}</span>
              <button class="btn btn-ghost btn-sm" [disabled]="page() + 1 >= totalPages()" (click)="nextPage()">Nastepna</button>
            </div>
          </div>

          @if (selectedInvoice(); as invoice) {
            <aside class="form-card invoice-details-card">
              <div class="report-card-label">Szczegoly faktury</div>
              <div class="order-details-title mono">{{ invoice.invoiceNo }}</div>
              <div class="dim">{{ invoice.buyerName }}</div>

              <div class="invoice-details-grid">
                <div><span>Status</span><strong>{{ invoice.status }}</strong></div>
                <div><span>Data</span><strong>{{ invoice.issueDate }}</strong></div>
                <div><span>Termin</span><strong>{{ invoice.dueDate || '-' }}</strong></div>
                <div><span>Zamowienie</span><strong>{{ invoice.orderNo || invoice.sourceOrderNo || '-' }}</strong></div>
                <div><span>Sprzedawca</span><strong>{{ invoice.sellerName }}</strong></div>
                <div><span>NIP sprzedawcy</span><strong>{{ invoice.sellerTaxId || '-' }}</strong></div>
                <div><span>Zapłacono</span><strong>{{ invoice.paidAmount | number: '1.2-2' }} zl</strong></div>
                <div><span>Pozostało</span><strong>{{ invoice.outstandingAmount | number: '1.2-2' }} zl</strong></div>
              </div>

              <div class="table-wrap order-items-table">
                <table>
                  <thead><tr><th>Produkt</th><th>Ilosc</th><th>Netto</th><th>Brutto</th></tr></thead>
                  <tbody>
                    @for (item of invoice.items; track item.id) {
                      <tr><td>{{ item.productName }}</td><td class="mono">{{ item.quantity }}</td><td class="mono">{{ item.lineNet | number: '1.2-2' }}</td><td class="mono">{{ item.lineGross | number: '1.2-2' }}</td></tr>
                    }
                  </tbody>
                </table>
              </div>

              <div class="table-wrap order-items-table">
                <table>
                  <thead><tr><th>Data platnosci</th><th>Kwota</th><th>Metoda</th><th>Ref</th></tr></thead>
                  <tbody>
                    @for (payment of invoice.payments; track payment.id) {
                      <tr><td class="mono">{{ payment.paymentDate }}</td><td class="mono">{{ payment.amount | number: '1.2-2' }}</td><td>{{ payment.method }}</td><td class="mono">{{ payment.reference || '-' }}</td></tr>
                    }
                    @if (invoice.payments.length === 0) { <tr><td colspan="4" class="dim">Brak platnosci.</td></tr> }
                  </tbody>
                </table>
              </div>
            </aside>
          }
        </div>
      </div>
    </div>
  `
})
export class InvoicesViewComponent implements OnInit {
  private readonly invoiceApi = inject(InvoiceApiService);

  readonly invoices = signal<InvoiceResponseDto[]>([]);
  readonly selectedInvoice = signal<InvoiceResponseDto | null>(null);
  readonly error = signal<string | null>(null);
  readonly page = signal(0);
  readonly pageSize = signal(10);
  readonly totalElements = signal(0);
  readonly totalPages = signal(1);
  readonly sort = signal('createdAt,desc');
  readonly searchTerm = signal('');
  readonly statusFilter = signal<InvoiceStatus | 'ALL'>('ALL');

  ngOnInit(): void { this.load(); }

  filteredInvoices(): InvoiceResponseDto[] {
    const phrase = this.searchTerm().trim().toLowerCase();
    if (!phrase) return this.invoices();
    return this.invoices().filter((invoice) => [invoice.invoiceNo, invoice.orderNo, invoice.sourceOrderNo, invoice.buyerName, invoice.sellerName, invoice.supplierName, invoice.sourceFilename]
      .some((value) => (value ?? '').toLowerCase().includes(phrase)));
  }

  select(invoice: InvoiceResponseDto): void { this.selectedInvoice.set(invoice); }
  onSearch(event: Event): void { this.searchTerm.set((event.target as HTMLInputElement).value); }
  onStatusChange(event: Event): void { this.statusFilter.set((event.target as HTMLSelectElement).value as InvoiceStatus | 'ALL'); this.page.set(0); this.load(); }
  onPageSizeChange(event: Event): void { this.pageSize.set(Number((event.target as HTMLSelectElement).value)); this.page.set(0); this.load(); }

  sortBy(field: string): void {
    const [currentField, direction] = this.sort().split(',');
    const nextDirection = currentField === field && direction === 'asc' ? 'desc' : 'asc';
    this.sort.set(`${field},${nextDirection}`);
    this.load();
  }

  previousPage(): void { this.page.update((page) => Math.max(0, page - 1)); this.load(); }
  nextPage(): void { this.page.update((page) => page + 1); this.load(); }
  approve(id: number): void { this.invoiceApi.approve(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie zatwierdzic faktury') }); }
  reject(id: number): void { this.invoiceApi.reject(id).subscribe({ next: () => this.load(), error: () => this.error.set('Nie udalo sie odrzucic faktury') }); }

  downloadPdf(id: number): void {
    this.invoiceApi.getPdf(id).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        window.open(url, '_blank');
        window.setTimeout(() => URL.revokeObjectURL(url), 30_000);
      },
      error: () => this.error.set('Nie udalo sie pobrac PDF')
    });
  }

  private load(): void {
    const status = this.statusFilter() === 'ALL' ? undefined : this.statusFilter() as InvoiceStatus;
    this.invoiceApi.getAll({ page: this.page(), size: this.pageSize(), sort: this.sort(), status }).subscribe({
      next: (response) => {
        this.invoices.set(response.content);
        this.totalElements.set(response.totalElements);
        this.totalPages.set(Math.max(1, response.totalPages));
        this.selectedInvoice.set(response.content[0] ?? null);
      },
      error: () => this.error.set('Nie udalo sie pobrac faktur')
    });
  }
}