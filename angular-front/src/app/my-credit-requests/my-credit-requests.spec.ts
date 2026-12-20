import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { of } from 'rxjs';
import { CreditService } from '../services/credit';
import { MyCreditRequests } from './my-credit-requests';

const PENDING = {
  reference: 'CR-1', customerId: 1, amount: 50000, durationMonths: 24, channel: 'DISCORD',
  status: 'PENDING', submittedAt: '2026-12-20T10:00:00Z', decidedAt: null, decisionReason: null,
};
const REJECTED = { ...PENDING, reference: 'CR-2', status: 'REJECTED', decidedAt: '2026-12-21T10:00:00Z', decisionReason: 'Too high' };

describe('MyCreditRequests', () => {
  async function render(requests: unknown[]): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [MyCreditRequests],
      providers: [provideRouter([]), { provide: CreditService, useValue: { getMine: () => of(requests) } }],
    });
    const fixture = TestBed.createComponent(MyCreditRequests);
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  it('shows each request with its status and the answer of the advisor', async () => {
    const [pending, rejected] = (await render([PENDING, REJECTED])).querySelectorAll('.request');

    expect(pending.textContent).toContain('50,000.00');
    expect(pending.textContent).toContain('Pending');
    expect(pending.querySelector('.answer')?.textContent).toContain('An advisor will review');
    expect(rejected.textContent).toContain('Rejected');
    expect(rejected.querySelector('.answer')?.textContent).toContain('Too high');
  });

  it('offers to request a credit when there is none', async () => {
    const page = await render([]);

    expect(page.querySelector('.request')).toBeNull();
    expect(page.querySelector('.empty-state a')?.getAttribute('href')).toBe('/credit/new');
  });
});
