import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService, Role } from './auth';

export const roleGuard = (role: Role): CanActivateFn => () =>
  inject(AuthService).hasRole(role) || inject(Router).parseUrl('/');
