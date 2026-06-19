import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router } from '@angular/router';
import { catchError, map, of } from 'rxjs';

import { AuthApiService } from './auth-api.service';
import { AuthSessionService } from './auth-session.service';

export const authGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const authSession = inject(AuthSessionService);
  const authApi = inject(AuthApiService);
  const router = inject(Router);

  const allowedRoles = (route.data?.['roles'] ?? []) as string[];

  const authorize = () => {
    if (allowedRoles.length > 0 && !authSession.hasAnyRole(allowedRoles)) {
      return router.createUrlTree([authSession.homePath()]);
    }
    return true;
  };

  if (authSession.isAuthenticated()) {
    return authorize();
  }

  return authApi.refresh().pipe(
    map((response) => {
      authSession.setSession(response);
      return authorize();
    }),
    catchError(() => {
      authSession.clear();
      return of(router.createUrlTree(['/login']));
    })
  );
};
