import { TestBed } from '@angular/core/testing';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { AuthService } from '../auth/auth';
import { Accounts } from './accounts';

const ACCOUNTS = [
  { id: 'aaaa-1111', balance: 1000.126, createdAt: '2026-12-20T10:00:00Z', type: 'CURRENT-ACCOUNT', customerId: 1 },
  { id: 'bbbb-2222', balance: 500, createdAt: '2026-12-20T10:00:00Z', type: 'SAVING-ACCOUNT', customerId: 1 },
];

describe('Accounts', () => {
  async function render(role: string, respond: (http: HttpTestingController) => void): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [Accounts],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { hasRole: (r: string) => r === role } },
      ],
    });
    const fixture = TestBed.createComponent(Accounts);
    fixture.detectChanges();
    respond(TestBed.inject(HttpTestingController));
    await fixture.whenStable();
    return fixture.nativeElement;
  }

  const url = 'http://localhost:9999/EBANK-SERVICE/accounts';

  it('shows a client their total balance and one card per account', async () => {
    const page = await render('CLIENT', http => http.expectOne(url).flush(ACCOUNTS));

    expect(page.querySelector('.total')?.textContent).toContain('1,500.13');
    expect(page.querySelectorAll('.balance').length).toBe(2);
    expect(page.textContent).toContain('Savings account');
    expect(page.querySelector('table')).toBeNull();
  });

  it('shows an advisor a table with the customers', async () => {
    const page = await render('CONSEILLER', http => http.expectOne(url).flush(ACCOUNTS));

    expect(page.querySelectorAll('tbody tr').length).toBe(2);
    expect(page.textContent).toContain('#1');
    expect(page.querySelector('.total')).toBeNull();
  });

  it('shows a message when the accounts cannot be loaded', async () => {
    const page = await render('CLIENT', http => http.expectOne(url).error(new ProgressEvent('error')));

    expect(page.querySelector('.alert-danger')?.textContent).toContain('Could not load the accounts');
  });
});
