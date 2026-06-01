import { Injectable, signal } from '@angular/core';

import { AuthResponseDto, CurrentUserResponseDto } from '../../models/dto';

interface SessionState {
  token: string;
  username: string;
  roles: string[];
}

const STORAGE_KEY = 'warehouse.auth.session';

@Injectable({ providedIn: 'root' })
export class AuthSessionService {
  private readonly sessionSignal = signal<SessionState | null>(this.readSession());

  readonly session = this.sessionSignal.asReadonly();

  get token(): string | null {
    return this.sessionSignal()?.token ?? null;
  }

  get username(): string | null {
    return this.sessionSignal()?.username ?? null;
  }

  get roles(): string[] {
    return this.sessionSignal()?.roles ?? [];
  }

  isAuthenticated(): boolean {
    return Boolean(this.token);
  }

  hasRole(role: string): boolean {
    return this.roles.includes(role);
  }

  hasAnyRole(roles: string[]): boolean {
    return roles.length === 0 || roles.some((role) => this.hasRole(role));
  }

  homePath(): string {
    if (this.hasRole('VIEWER') && !this.hasAnyRole(['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST', 'WAREHOUSE_WORKER'])) {
      return '/shop';
    }
    if (this.hasRole('WAREHOUSE_SPECIALIST') && !this.hasAnyRole(['ADMIN', 'WAREHOUSE_MANAGER'])) {
      return '/dashboard';
    }
    if (this.hasRole('WAREHOUSE_WORKER') && !this.hasAnyRole(['ADMIN', 'WAREHOUSE_MANAGER', 'WAREHOUSE_SPECIALIST'])) {
      return '/operator';
    }
    return '/dashboard';
  }

  setSession(response: AuthResponseDto): void {
    const next: SessionState = {
      token: response.token,
      username: response.username,
      roles: response.roles ?? []
    };

    this.sessionSignal.set(next);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  }

  syncFromCurrentUser(response: CurrentUserResponseDto): void {
    const existing = this.sessionSignal();
    if (!existing) {
      return;
    }

    const next: SessionState = {
      ...existing,
      username: response.username,
      roles: response.roles ?? []
    };

    this.sessionSignal.set(next);
    localStorage.setItem(STORAGE_KEY, JSON.stringify(next));
  }

  clear(): void {
    this.sessionSignal.set(null);
    localStorage.removeItem(STORAGE_KEY);
  }

  private readSession(): SessionState | null {
    const raw = localStorage.getItem(STORAGE_KEY);
    if (!raw) {
      return null;
    }

    try {
      const parsed = JSON.parse(raw) as SessionState;
      if (!parsed?.token) {
        return null;
      }
      return parsed;
    } catch {
      return null;
    }
  }
}
