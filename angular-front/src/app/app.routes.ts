import { Routes } from '@angular/router';
import {Accounts} from './accounts/accounts';
import {BotUi} from './bot-ui/bot-ui';
import {CreditRequestForm} from './credit-request-form/credit-request-form';
import {MyCreditRequests} from './my-credit-requests/my-credit-requests';
import {AdvisorRequests} from './advisor-requests/advisor-requests';

export const routes: Routes = [
  { path: "accounts", component: Accounts },
  { path: "bot", component: BotUi },
  { path: "credit/new", component: CreditRequestForm },
  { path: "credit/mine", component: MyCreditRequests },
  { path: "advisor/requests", component: AdvisorRequests }
];
