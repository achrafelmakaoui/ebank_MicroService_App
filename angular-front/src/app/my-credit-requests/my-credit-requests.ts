import { Component, OnInit, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { CreditService } from '../services/credit';
import { CreditRequest } from '../model/credit.model';
import { CreditStatusBadge } from '../shared/credit-status-badge';
import { CURRENT_CUSTOMER_ID } from '../config';

@Component({
  selector: 'app-my-credit-requests',
  imports: [DatePipe, DecimalPipe, RouterLink, CreditStatusBadge],
  templateUrl: './my-credit-requests.html',
  styleUrl: './my-credit-requests.css',
})
export class MyCreditRequests implements OnInit {
  private creditService = inject(CreditService);

  protected requests = signal<CreditRequest[] | null>(null);
  protected errorMessage = signal<string | null>(null);

  ngOnInit() {
    this.load();
  }

  load() {
    this.errorMessage.set(null);
    this.creditService.getByCustomer(CURRENT_CUSTOMER_ID).subscribe({
      next: requests => this.requests.set(requests),
      error: () => this.errorMessage.set('Could not load your requests, please try again later.'),
    });
  }
}
