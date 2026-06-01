import { inject } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivateFn, Router } from '@angular/router';

import { AuthSessionService } from './auth-session.service';

export const authGuard: CanActivateFn = (route: ActivatedRouteSnapshot) => {
  const authSession = inject(AuthSessionService);
  const router = inject(Router);

  if (!authSession.isAuthenticated()) {
    return router.createUrlTree(['/login']);
  }

  const allowedRoles = (route.data?.['roles'] ?? []) as string[];
  if (allowedRoles.length > 0 && !authSession.hasAnyRole(allowedRoles)) {
    return router.createUrlTree([authSession.homePath()]);
  }

  return true;
};
