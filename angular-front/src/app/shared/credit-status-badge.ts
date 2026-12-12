import { Component, computed, input } from '@angular/core';
import { CreditStatus } from '../model/credit.model';

const LABELS: Record<CreditStatus, { text: string; css: string; icon: string }> = {
  PENDING: { text: 'Pending', css: 'text-bg-warning', icon: 'bi-hourglass-split' },
  ACCEPTED: { text: 'Accepted', css: 'text-bg-success', icon: 'bi-check-circle' },
  REJECTED: { text: 'Rejected', css: 'text-bg-danger', icon: 'bi-x-circle' },
};

// coloured badge for a credit status, reused by the client and advisor pages
@Component({
  selector: 'app-credit-status-badge',
  template: `<span class="badge {{ label().css }}"><i class="bi {{ label().icon }} me-1"></i>{{ label().text }}</span>`,
})
export class CreditStatusBadge {
  status = input.required<CreditStatus>();
  protected label = computed(() => LABELS[this.status()]);
}
