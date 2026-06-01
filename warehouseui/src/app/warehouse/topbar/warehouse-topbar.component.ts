import { CommonModule } from '@angular/common';
import { Component, EventEmitter, Input, Output } from '@angular/core';

interface ExchangeRatesView {
  eur: number;
  usd: number;
}

@Component({
  selector: 'app-warehouse-topbar',
  standalone: true,
  imports: [CommonModule],
  template: `
    <header class="topbar">
      <span class="topbar-logo">WMS</span>
      <div class="topbar-sep"></div>
      <div class="topbar-status">
        <span class="dot"></span>
        <span>System aktywny</span>
      </div>
      <div class="topbar-sep"></div>
      <div class="topbar-status">
        <span class="text-dim">KURSY</span>
        <span class="text-ok">EUR {{ rates.eur | number: '1.2-2' }} - USD {{ rates.usd | number: '1.2-2' }}</span>
      </div>
      <div class="topbar-right">
        <span class="topbar-time">{{ now | date: 'dd.MM.yyyy HH:mm:ss' }}</span>
        @if (showAlerts) {
          <span class="topbar-alert-badge">{{ alertCount }} ALERTY</span>
        }
        @if (showCart) {
          <button class="topbar-cart" type="button" (click)="cartClick.emit()" title="Koszyk">
            <span class="topbar-cart-icon">CART</span>
            <span>Koszyk</span>
            <strong>{{ cartCount }}</strong>
          </button>
        }
        <span class="topbar-user">{{ username }}</span>
        <button class="btn btn-ghost btn-sm" (click)="logout.emit()">Wyloguj</button>
      </div>
    </header>
  `
})
export class WarehouseTopbarComponent {
  @Input({ required: true }) now!: Date;
  @Input({ required: true }) alertCount = 0;
  @Input({ required: true }) rates!: ExchangeRatesView;
  @Input() username = '';
  @Input() cartCount = 0;
  @Input() showCart = false;
  @Input() showAlerts = true;
  @Output() logout = new EventEmitter<void>();
  @Output() cartClick = new EventEmitter<void>();
}
