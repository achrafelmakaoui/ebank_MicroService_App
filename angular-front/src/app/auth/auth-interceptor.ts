import { HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { from, switchMap } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { AuthService } from './auth';

// the token is only sent to our gateway, never to another site
export const authInterceptor: HttpInterceptorFn = (req, next) => {
  if (!req.url.startsWith(GATEWAY_URL + '/')) {
    return next(req);
  }
  return from(inject(AuthService).getToken()).pipe(
    switchMap(token => next(req.clone({ setHeaders: { Authorization: `Bearer ${token}` } }))),
  );
};
