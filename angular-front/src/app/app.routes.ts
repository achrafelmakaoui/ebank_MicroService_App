import { inject } from '@angular/core';
import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {CreditRequestForm} from './credit-request-form/credit-request-form';
import {MyCreditRequests} from './my-credit-requests/my-credit-requests';
import {AdvisorRequests} from './advisor-requests/advisor-requests';
import {AdvisorDashboard} from './advisor-dashboard/advisor-dashboard';
import {Notifications} from './notifications/notifications';
import {DiscordLink} from './discord-link/discord-link';
import {AuthService} from './auth/auth';
import {roleGuard} from './auth/role-guard';

const client = [roleGuard('CLIENT')];
const advisor = [roleGuard('CONSEILLER')];

export const routes: Routes = [
  { path: "", pathMatch: "full", redirectTo: () => inject(AuthService).hasRole('CONSEILLER') ? "/advisor/dashboard" : "/accounts" },
  { path: "accounts", component: Accounts },
  // loaded when it is opened: the markdown library is large
  { path: "bot", loadComponent: () => import('./bot-ui/bot-ui').then(m => m.BotUi) },
  { path: "credit", redirectTo: "credit/mine", pathMatch: "full" },
  { path: "credit/new", component: CreditRequestForm, canActivate: client },
  { path: "credit/mine", component: MyCreditRequests, canActivate: client },
  { path: "credit/discord", component: DiscordLink, canActivate: client },
  { path: "advisor", redirectTo: "advisor/dashboard", pathMatch: "full" },
  { path: "advisor/dashboard", component: AdvisorDashboard, canActivate: advisor },
  { path: "advisor/requests", component: AdvisorRequests, canActivate: advisor },
  { path: "notifications", component: Notifications, canActivate: client }
];
