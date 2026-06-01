import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router } from '@angular/router';

import { AuthApiService } from '../../services/api';
import { AuthSessionService } from './auth-session.service';

@Component({
  selector: 'app-login',
  standalone: true,
  imports: [CommonModule, ReactiveFormsModule],
  template: `
    <div class="login-page">
      <div class="login-card">
        <h1>Warehouse Login</h1>
        <p class="muted">Zaloguj sie kontem aplikacji.</p>

        <form [formGroup]="form" (ngSubmit)="submit()">
          <div class="form-group">
            <label>Login</label>
            <input type="text" formControlName="username" />
          </div>

          <div class="form-group">
            <label>Haslo</label>
            <input type="password" formControlName="password" />
          </div>

          @if (error()) {
            <div class="login-error">{{ error() }}</div>
          }

          <button class="btn btn-primary" [disabled]="form.invalid || loading()" type="submit">
            {{ loading() ? 'Logowanie...' : 'Zaloguj' }}
          </button>
        </form>
      </div>
    </div>
  `,
  styles: [`
    :host {
      display: block;
      min-height: 100vh;
    }

    .login-page {
      min-height: 100vh;
      display: grid;
      place-items: center;
      padding: 24px;
      background:
        radial-gradient(circle at 20% 15%, rgba(240, 192, 64, 0.12), transparent 28%),
        radial-gradient(circle at 80% 80%, rgba(80, 144, 224, 0.1), transparent 30%),
        var(--bg);
    }

    .login-card {
      width: min(100%, 380px);
      background: var(--bg2);
      border: 1px solid var(--border);
      border-radius: var(--radius);
      padding: 28px;
      box-shadow: 0 24px 70px rgba(0, 0, 0, 0.35);
    }

    .login-card h1 {
      margin: 0 0 8px;
      font-size: 22px;
      letter-spacing: 0.08em;
      text-transform: uppercase;
    }

    .login-card .muted {
      margin: 0 0 22px;
      color: var(--text2);
      font-size: 13px;
    }

    .login-card form {
      display: flex;
      flex-direction: column;
      gap: 14px;
    }

    .login-card input {
      width: 100%;
    }

    .login-card .btn {
      width: 100%;
      margin-top: 4px;
    }
  `]
})
export class LoginComponent {
  private readonly fb = inject(FormBuilder);
  private readonly authApi = inject(AuthApiService);
  private readonly authSession = inject(AuthSessionService);
  private readonly router = inject(Router);

  readonly loading = signal(false);
  readonly error = signal<string | null>(null);

  readonly form = this.fb.nonNullable.group({
    username: ['', [Validators.required]],
    password: ['', [Validators.required]]
  });

  submit(): void {
    if (this.form.invalid || this.loading()) {
      return;
    }

    this.error.set(null);
    this.loading.set(true);

    this.authApi.login(this.form.getRawValue()).subscribe({
      next: (response) => {
        this.authSession.setSession(response);
        this.router.navigateByUrl(this.authSession.homePath());
      },
      error: (err) => {
        const message = err?.error?.message ?? 'Logowanie nieudane';
        this.error.set(message);
        this.loading.set(false);
      },
      complete: () => this.loading.set(false)
    });
  }
}
