import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { AuthService } from '../auth/auth';
import { Account } from '../model/accounts.model';
import { AccountService } from '../services/account';

const TYPES: Record<string, { label: string; icon: string }> = {
  'CURRENT-ACCOUNT': { label: 'Current account', icon: 'bi-wallet2' },
  'SAVING-ACCOUNT': { label: 'Savings account', icon: 'bi-piggy-bank' },
};

@Component({
  selector: 'app-accounts',
  imports: [DatePipe, DecimalPipe],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})
export class Accounts implements OnInit {
  private accountService = inject(AccountService);

  protected isAdvisor = inject(AuthService).hasRole('CONSEILLER');
  protected accounts = signal<Account[] | null>(null);
  protected errorMessage = signal<string | null>(null);
  protected total = computed(() => (this.accounts() ?? []).reduce((sum, account) => sum + account.balance, 0));

  ngOnInit() {
    this.load();
  }

  load() {
    this.errorMessage.set(null);
    this.accountService.getAll().subscribe({
      next: accounts => this.accounts.set(accounts),
      error: () => this.errorMessage.set('Could not load the accounts, please try again later.'),
    });
  }

  protected type(account: Account) {
    return TYPES[account.type] ?? { label: account.type, icon: 'bi-wallet2' };
  }
}
