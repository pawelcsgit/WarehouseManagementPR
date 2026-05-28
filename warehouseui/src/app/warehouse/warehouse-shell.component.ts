import { Component, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { Router, RouterOutlet } from '@angular/router';

import { AlertApiService } from '../services/api';
import { AuthApiService } from '../services/api/auth-api.service';
import { AuthSessionService } from '../core/auth/auth-session.service';
import { WarehouseSidebarComponent } from './sidebar/warehouse-sidebar.component';
import { WarehouseTopbarComponent } from './topbar/warehouse-topbar.component';
import { ErrorToastComponent } from '../core/errors/error-toast.component';

@Component({
  selector: 'app-warehouse-shell',
  standalone: true,
  imports: [WarehouseTopbarComponent, WarehouseSidebarComponent, RouterOutlet, ErrorToastComponent],
  template: `
    <div class="app">
      <app-warehouse-topbar
        [now]="now()"
        [alertCount]="alertCount()"
        [rates]="rates"
        [username]="username()"
        (logout)="logout()"
      />

      <app-warehouse-sidebar [alertCount]="alertCount()" />

      <main class="main">
        <router-outlet />
      </main>

      <app-error-toast />
    </div>
  `
})
export class WarehouseShellComponent implements OnInit, OnDestroy {
  private readonly alertApi = inject(AlertApiService);
  private readonly authApi = inject(AuthApiService);
  private readonly authSession = inject(AuthSessionService);
  private readonly router = inject(Router);

  readonly now = signal(new Date());
  readonly alertCount = signal(0);
  readonly username = signal(this.authSession.username ?? '');
  readonly rates = { eur: 4.25, usd: 3.95 };

  private timerId: number | undefined;

  ngOnInit(): void {
    this.timerId = window.setInterval(() => this.now.set(new Date()), 1000);
    this.loadAlertCount();
    this.syncCurrentUser();
  }

  ngOnDestroy(): void {
    if (this.timerId !== undefined) {
      window.clearInterval(this.timerId);
    }
  }

  logout(): void {
    this.authApi.logout().subscribe({
      error: () => undefined
    });

    this.authSession.clear();
    this.router.navigateByUrl('/login');
  }

  private loadAlertCount(): void {
    this.alertApi.getCountByType().subscribe({
      next: (stats) => {
        const total = Object.values(stats ?? {}).reduce((sum, count) => sum + (count ?? 0), 0);
        this.alertCount.set(total);
      },
      error: () => this.alertCount.set(0)
    });
  }

  private syncCurrentUser(): void {
    this.authApi.me().subscribe({
      next: (currentUser) => {
        this.authSession.syncFromCurrentUser(currentUser);
        this.username.set(currentUser.username);
      },
      error: () => {
        const fallback = this.authSession.username;
        this.username.set(fallback ?? '');
      }
    });
  }
}
