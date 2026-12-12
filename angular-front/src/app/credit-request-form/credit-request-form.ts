import { Component, inject, signal } from '@angular/core';
import { DecimalPipe } from '@angular/common';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { HttpErrorResponse } from '@angular/common/http';
import { RouterLink } from '@angular/router';
import { CreditService } from '../services/credit';
import { CREDIT_LIMITS, CreditRequest } from '../model/credit.model';
import { CURRENT_CUSTOMER_ID } from '../config';

type Step = 'form' | 'confirm' | 'done';

@Component({
  selector: 'app-credit-request-form',
  imports: [ReactiveFormsModule, DecimalPipe, RouterLink],
  templateUrl: './credit-request-form.html',
  styleUrl: './credit-request-form.css',
})
export class CreditRequestForm {
  private creditService = inject(CreditService);
  private fb = inject(FormBuilder);

  protected readonly limits = CREDIT_LIMITS;
  protected step = signal<Step>('form');
  protected submitting = signal(false);
  protected errorMessage = signal<string | null>(null);
  protected created = signal<CreditRequest | null>(null);

  protected form = this.fb.nonNullable.group({
    amount: [null as number | null, [Validators.required, Validators.min(CREDIT_LIMITS.minAmount), Validators.max(CREDIT_LIMITS.maxAmount)]],
    durationMonths: [null as number | null, [Validators.required, Validators.min(CREDIT_LIMITS.minMonths), Validators.max(CREDIT_LIMITS.maxMonths)]],
  });

  review() {
    if (this.form.invalid) {
      this.form.markAllAsTouched();
      return;
    }
    this.errorMessage.set(null);
    this.step.set('confirm');
  }

  edit() {
    this.step.set('form');
  }

  confirm() {
    const { amount, durationMonths } = this.form.getRawValue();
    this.submitting.set(true);
    this.errorMessage.set(null);
    this.creditService.submit({ customerId: CURRENT_CUSTOMER_ID, amount: amount!, durationMonths: durationMonths! })
      .subscribe({
        next: request => {
          this.created.set(request);
          this.step.set('done');
          this.submitting.set(false);
        },
        error: (err: HttpErrorResponse) => {
          this.errorMessage.set(this.toMessage(err));
          this.submitting.set(false);
        },
      });
  }

  newRequest() {
    this.form.reset();
    this.created.set(null);
    this.step.set('form');
  }

  protected invalid(field: 'amount' | 'durationMonths') {
    const control = this.form.controls[field];
    return control.invalid && control.touched;
  }

  private toMessage(err: HttpErrorResponse): string {
    if (err.status === 0 || err.status >= 500) {
      return 'The credit service is unavailable right now, please try again later.';
    }
    const body = err.error;
    if (body?.errors) {
      return Object.entries(body.errors).map(([field, msg]) => `${field}: ${msg}`).join(', ');
    }
    return body?.error ?? err.message;
  }
}
