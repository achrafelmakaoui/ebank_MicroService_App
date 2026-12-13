import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {CreditRequestForm} from './credit-request-form/credit-request-form';
import {MyCreditRequests} from './my-credit-requests/my-credit-requests';
import {AdvisorRequests} from './advisor-requests/advisor-requests';
import {AdvisorDashboard} from './advisor-dashboard/advisor-dashboard';
import {Notifications} from './notifications/notifications';

export const routes: Routes = [
  { path: "accounts", component: Accounts },
  { path: "bot", component: BotUi },
  { path: "credit/new", component: CreditRequestForm },
  { path: "credit/mine", component: MyCreditRequests },
  { path: "advisor", redirectTo: "advisor/dashboard", pathMatch: "full" },
  { path: "advisor/dashboard", component: AdvisorDashboard },
  { path: "advisor/requests", component: AdvisorRequests },
  { path: "notifications", component: Notifications }
];
