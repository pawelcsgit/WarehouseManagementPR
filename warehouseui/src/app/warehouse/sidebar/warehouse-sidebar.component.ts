import { Component, Input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

interface NavItem {
  path: string;
  label: string;
  icon: string;
  badge?: number;
}

@Component({
  selector: 'app-warehouse-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <nav class="sidebar">
      <div class="sidebar-section">Przeglad</div>
      @for (item of overviewItems; track item.path) {
        <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
          <span class="nav-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
          @if (item.badge) {
            <span class="nav-badge">{{ item.badge }}</span>
          }
        </a>
      }

      <hr class="sidebar-divider" />
      <div class="sidebar-section">Magazyn</div>
      @for (item of stockItems; track item.path) {
        <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
          <span class="nav-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </a>
      }

      <hr class="sidebar-divider" />
      <div class="sidebar-section">Analityka</div>
      @for (item of reportItems; track item.path) {
        <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
          <span class="nav-icon">{{ item.icon }}</span>
          <span>{{ item.label }}</span>
        </a>
      }

      <div class="sidebar-footer">v1.0.0 - Angular - Spring Boot</div>
    </nav>
  `
})
export class WarehouseSidebarComponent {
  @Input() alertCount = 0;

  get overviewItems(): NavItem[] {
    return [
      { path: '/dashboard', label: 'Dashboard', icon: 'D' },
      { path: '/operator', label: 'Panel operatora', icon: 'OP' },
      { path: '/alerts', label: 'Alerty', icon: '!', badge: this.alertCount }
    ];
  }

  readonly stockItems: NavItem[] = [
    { path: '/products', label: 'Produkty', icon: 'P' },
    { path: '/suppliers', label: 'Dostawcy', icon: 'D' },
    { path: '/locations', label: 'Lokalizacje', icon: 'L' },
    { path: '/stock', label: 'Stan magazynu', icon: 'S' },
    { path: '/batches', label: 'Partie', icon: 'B' },
    { path: '/receive', label: 'Przyjecie towaru', icon: '+' },
    { path: '/issue', label: 'Wydanie towaru', icon: '-' },
    { path: '/orders', label: 'Zamowienia', icon: 'Z' },
    { path: '/putaway-tasks', label: 'Putaway', icon: 'PUT' },
    { path: '/pick-tasks', label: 'Picking', icon: 'PICK' },
    { path: '/purchase-orders', label: 'Zakupy', icon: 'PO' },
    { path: '/inventory-counts', label: 'Inwentaryzacja', icon: 'I' },
    { path: '/returns', label: 'Zwroty', icon: 'W' },
    { path: '/quality-inspections', label: 'Kontrola jakosci', icon: 'Q' },
    { path: '/invoice', label: 'Faktura', icon: 'F' },
    { path: '/invoices', label: 'Faktury', icon: 'FV' },
    { path: '/movements', label: 'Ruchy magazynowe', icon: 'R' },
    { path: '/warehouse-documents', label: 'Dokumenty', icon: 'DOC' },
    { path: '/scanner', label: 'Skaner', icon: 'SCAN' }
  ];

  readonly reportItems: NavItem[] = [
    { path: '/reports', label: 'Raporty', icon: 'A' },
    { path: '/data-exchange', label: 'Import / Eksport', icon: 'X' },
    { path: '/monitoring', label: 'Monitoring', icon: 'M' }
  ];
}
