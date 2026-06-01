import { Component, Input } from '@angular/core';
import { RouterLink, RouterLinkActive } from '@angular/router';

interface NavItem {
  path: string;
  label: string;
  icon: string;
  badge?: number;
  roles?: string[];
}

@Component({
  selector: 'app-warehouse-sidebar',
  standalone: true,
  imports: [RouterLink, RouterLinkActive],
  template: `
    <nav class="sidebar">
      @if (filteredOverviewItems.length > 0) {
        <div class="sidebar-section">Przeglad</div>
        @for (item of filteredOverviewItems; track item.path) {
          <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
            <span class="nav-icon">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
            @if (item.badge) {
              <span class="nav-badge">{{ item.badge }}</span>
            }
          </a>
        }
      }

      @if (filteredStockItems.length > 0) {
        <hr class="sidebar-divider" />
        <div class="sidebar-section">Magazyn</div>
        @for (item of filteredStockItems; track item.path) {
          <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
            <span class="nav-icon">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
          </a>
        }
      }

      @if (filteredReportItems.length > 0) {
        <hr class="sidebar-divider" />
        <div class="sidebar-section">Analityka</div>
        @for (item of filteredReportItems; track item.path) {
          <a class="nav-item" [routerLink]="item.path" routerLinkActive="active" [routerLinkActiveOptions]="{ exact: true }">
            <span class="nav-icon">{{ item.icon }}</span>
            <span>{{ item.label }}</span>
          </a>
        }
      }

      <div class="sidebar-footer">v1.0.0 - Angular - Spring Boot</div>
    </nav>
  `
})
export class WarehouseSidebarComponent {
  @Input() alertCount = 0;
  @Input() roles: string[] = [];

  private readonly managerRoles = ['ADMIN', 'WAREHOUSE_MANAGER'];
  private readonly specialistRoles = ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST'];
  private readonly workerRoles = ['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST', 'WAREHOUSE_WORKER'];
  private readonly viewerRoles = ['VIEWER'];

  get filteredOverviewItems(): NavItem[] {
    return this.overviewItems.filter((item) => this.canSee(item));
  }

  get filteredStockItems(): NavItem[] {
    return this.stockItems.filter((item) => this.canSee(item));
  }

  get filteredReportItems(): NavItem[] {
    return this.reportItems.filter((item) => this.canSee(item));
  }

  get overviewItems(): NavItem[] {
    return [
      { path: '/dashboard', label: 'Dashboard', icon: 'D', roles: this.specialistRoles },
      { path: '/shop', label: 'Zamow produkty', icon: 'K', roles: this.viewerRoles },
      { path: '/operator', label: 'Panel operatora', icon: 'OP', roles: this.workerRoles },
      { path: '/alerts', label: 'Alerty', icon: '!', badge: this.alertCount, roles: this.specialistRoles }
    ];
  }

  readonly stockItems: NavItem[] = [
    { path: '/products', label: 'Produkty', icon: 'P', roles: this.specialistRoles },
    { path: '/suppliers', label: 'Dostawcy', icon: 'D', roles: this.managerRoles },
    { path: '/locations', label: 'Lokalizacje', icon: 'L', roles: this.managerRoles },
    { path: '/stock', label: 'Stan magazynu', icon: 'S', roles: this.specialistRoles },
    { path: '/batches', label: 'Partie', icon: 'B', roles: this.specialistRoles },
    { path: '/receive', label: 'Odbior dostawy', icon: '+', roles: this.workerRoles },
    { path: '/issue', label: 'Wydanie towaru', icon: '-', roles: this.specialistRoles },
    { path: '/orders', label: 'Zamowienia', icon: 'Z', roles: this.specialistRoles },
    { path: '/putaway-tasks', label: 'Odebranie dostawy', icon: 'PUT', roles: this.workerRoles },
    { path: '/pick-tasks', label: 'Do zpickowania', icon: 'PICK', roles: this.workerRoles },
    { path: '/purchase-orders', label: 'Zakupy', icon: 'PO', roles: this.managerRoles },
    { path: '/inventory-counts', label: 'Inwentaryzacja', icon: 'I', roles: this.managerRoles },
    { path: '/returns', label: 'Zwroty', icon: 'W', roles: this.managerRoles },
    { path: '/quality-inspections', label: 'Kontrola jakosci', icon: 'Q', roles: this.managerRoles },
    { path: '/invoice', label: 'Faktura', icon: 'F', roles: this.managerRoles },
    { path: '/invoices', label: 'Faktury', icon: 'FV', roles: this.managerRoles },
    { path: '/movements', label: 'Ruchy magazynowe', icon: 'R', roles: this.specialistRoles },
    { path: '/warehouse-documents', label: 'Dokumenty', icon: 'DOC', roles: this.specialistRoles },
    { path: '/disposals', label: 'Likwidacja', icon: 'DIS', roles: this.specialistRoles },
    { path: '/scanner', label: 'Skaner', icon: 'SCAN', roles: this.workerRoles }
  ];

  readonly reportItems: NavItem[] = [
    { path: '/reports', label: 'Raporty', icon: 'A', roles: this.managerRoles },
    { path: '/data-exchange', label: 'Import / Eksport', icon: 'X', roles: this.managerRoles },
    { path: '/monitoring', label: 'Monitoring', icon: 'M', roles: this.managerRoles }
  ];

  private canSee(item: NavItem): boolean {
    return !item.roles || item.roles.some((role) => this.roles.includes(role));
  }
}
