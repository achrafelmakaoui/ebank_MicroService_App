import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { App } from './app';
import { AuthService } from './auth/auth';
import { NotificationService } from './services/notification';

describe('App', () => {
  async function menu(role: string): Promise<string[]> {
    TestBed.configureTestingModule({
      imports: [App],
      providers: [
        provideRouter([]),
        { provide: AuthService, useValue: { hasRole: (r: string) => r === role, displayName: signal('Achraf') } },
        { provide: NotificationService, useValue: { unreadCount: signal(2), refreshUnreadCount: () => {} } },
      ],
    });
    const fixture = TestBed.createComponent(App);
    fixture.detectChanges();
    const page: HTMLElement = fixture.nativeElement;
    expect(page.querySelector('.user-name')?.textContent).toBe('Achraf');
    return [...page.querySelectorAll('.nav-link')].map(link => link.getAttribute('href')!);
  }

  it('shows a client their credit requests and notifications', async () => {
    expect(await menu('CLIENT')).toEqual(['/accounts', '/credit', '/bot', '/notifications']);
  });

  it('shows an advisor the advisor pages', async () => {
    expect(await menu('CONSEILLER')).toEqual(['/accounts', '/advisor', '/bot']);
  });
});
