import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { FormControl, ReactiveFormsModule, Validators } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { CreditService } from '../services/credit';
import { CreditDecision, CreditRequest, CreditStatus } from '../model/credit.model';
import { CreditStatusBadge } from '../shared/credit-status-badge';

type Filter = CreditStatus | 'ALL';

@Component({
  selector: 'app-advisor-requests',
  imports: [DatePipe, DecimalPipe, ReactiveFormsModule, RouterLink, CreditStatusBadge],
  templateUrl: './advisor-requests.html',
  styleUrl: './advisor-requests.css',
})
export class AdvisorRequests implements OnInit {
  private creditService = inject(CreditService);

  protected readonly filters: { value: Filter; label: string }[] = [
    { value: 'PENDING', label: 'Pending' },
    { value: 'ACCEPTED', label: 'Accepted' },
    { value: 'REJECTED', label: 'Rejected' },
    { value: 'ALL', label: 'All' },
  ];

  protected requests = signal<CreditRequest[] | null>(null);
  protected filter = signal<Filter>('PENDING');
  protected errorMessage = signal<string | null>(null);
  protected successMessage = signal<string | null>(null);

  protected deciding = signal<{ request: CreditRequest; status: CreditDecision['status'] } | null>(null);
  protected sending = signal(false);
  protected decisionError = signal<string | null>(null);
  protected reason = new FormControl('', {
    nonNullable: true,
    validators: [Validators.required, Validators.maxLength(500)],
  });

  protected filtered = computed(() => {
    const list = this.requests() ?? [];
    const filter = this.filter();
    return filter === 'ALL' ? list : list.filter(r => r.status === filter);
  });

  protected count(filter: Filter): number {
    const list = this.requests() ?? [];
    return filter === 'ALL' ? list.length : list.filter(r => r.status === filter).length;
  }

  ngOnInit() {
    this.load();
  }

  load() {
    this.errorMessage.set(null);
    this.creditService.getAll().subscribe({
      next: requests => this.requests.set(requests),
      error: () => this.errorMessage.set('Could not load the credit requests, please try again later.'),
    });
  }

  open(request: CreditRequest, status: CreditDecision['status']) {
    this.successMessage.set(null);
    this.decisionError.set(null);
    this.reason.reset();
    this.deciding.set({ request, status });
  }

  close() {
    if (!this.sending()) {
      this.deciding.set(null);
    }
  }

  submit() {
    const current = this.deciding();
    if (!current || this.reason.invalid) {
      this.reason.markAsTouched();
      return;
    }
    this.sending.set(true);
    this.decisionError.set(null);
    this.creditService.decide(current.request.reference, { status: current.status, reason: this.reason.value.trim() })
      .subscribe({
        next: updated => {
          this.sending.set(false);
          this.deciding.set(null);
          this.requests.update(list => list?.map(r => r.reference === updated.reference ? updated : r) ?? null);
          this.successMessage.set(`${updated.reference} has been ${updated.status === 'ACCEPTED' ? 'accepted' : 'rejected'}.`);
        },
        error: (err: HttpErrorResponse) => {
          this.sending.set(false);
          if (err.status === 409) {
            this.deciding.set(null);
            this.load();
            this.errorMessage.set(`${current.request.reference} was already decided, the list has been refreshed.`);
          } else {
            this.decisionError.set(this.toMessage(err));
          }
        },
      });
  }

  private toMessage(err: HttpErrorResponse): string {
    if (err.status === 0 || err.status >= 500) {
      return 'The credit service is unavailable right now, please try again later.';
    }
    const body = err.error;
    if (body?.errors) {
      return Object.values(body.errors).join(' ');
    }
    return body?.error ?? 'The decision could not be saved.';
  }
}
