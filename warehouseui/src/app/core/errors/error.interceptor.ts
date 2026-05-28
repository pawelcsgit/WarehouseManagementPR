import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { catchError, throwError } from 'rxjs';

import { ErrorToastService } from './error-toast.service';

export const errorInterceptor: HttpInterceptorFn = (req, next) => {
  const toast = inject(ErrorToastService);

  return next(req).pipe(
    catchError((error: HttpErrorResponse) => {
      if (error.status === 401) {
        toast.show('Sesja wygasla. Zaloguj sie ponownie.');
      } else if (error.status === 403) {
        toast.show('Brak uprawnien do wykonania tej operacji.');
      } else if (error.status >= 500) {
        toast.show('Blad serwera. Sprobuj ponownie za chwile.');
      }

      return throwError(() => error);
    })
  );
};
