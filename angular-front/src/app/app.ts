import { Component, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import {RouterLink, RouterLinkActive, RouterOutlet} from '@angular/router';
import { timer } from 'rxjs';
import { AuthService } from './auth/auth';
import { NotificationService } from './services/notification';

const UNREAD_POLL_MS = 15000;

@Component({
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  selector: 'app-root',
  styleUrl: './app.css',
  templateUrl: './app.html',
})
export class App {
  protected readonly title = signal('angular-front');
  protected readonly notificationService = inject(NotificationService);
  protected readonly auth = inject(AuthService);

  constructor() {
    if (this.auth.hasRole('CLIENT')) {
      timer(0, UNREAD_POLL_MS)
        .pipe(takeUntilDestroyed())
        .subscribe(() => this.notificationService.refreshUnreadCount());
    }
  }
}
