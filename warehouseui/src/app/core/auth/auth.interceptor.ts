import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, switchMap, throwError } from 'rxjs';

import { AuthApiService } from '../../services/api/auth-api.service';
import { AuthSessionService } from './auth-session.service';

export const authInterceptor: HttpInterceptorFn = (req, next) => {
  const authSession = inject(AuthSessionService);
  const authApi = inject(AuthApiService);
  const router = inject(Router);

  const isAuthEndpoint = req.url.includes('/api/auth/login')
    || req.url.includes('/api/auth/register')
    || req.url.includes('/api/auth/refresh')
    || req.url.includes('/api/auth/logout');

  const token = authSession.token;
  const requestWithAuth = !isAuthEndpoint && token
    ? req.clone({ setHeaders: { Authorization: `Bearer ${token}` } })
    : req;

  const requestWithCredentials = isAuthEndpoint
    ? requestWithAuth.clone({ withCredentials: true })
    : requestWithAuth;

  return next(requestWithCredentials).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status !== 401 || isAuthEndpoint) {
        return throwError(() => error);
      }

      return authApi.refresh().pipe(
        switchMap((response) => {
          authSession.setSession(response);
          return next(req.clone({
            setHeaders: { Authorization: `Bearer ${response.token}` }
          }));
        }),
        catchError((refreshError) => {
          authSession.clear();
          router.navigateByUrl('/login');
          return throwError(() => refreshError);
        })
      );
    })
  );
};