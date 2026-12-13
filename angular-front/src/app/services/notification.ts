import { Service, inject, signal } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { CURRENT_CUSTOMER_ID, GATEWAY_URL } from '../config';
import { AppNotification } from '../model/notification.model';
import { SKIP_LOADING } from '../interceptors/loading-interceptor-interceptor';

const NOTIFICATION_URL = `${GATEWAY_URL}/NOTIFICATION-SERVICE/notifications`;

// TODO Phase 4: the customer comes from the token (/notifications/me)
@Service()
export class NotificationService {
  private http = inject(HttpClient);

  // shown in the navbar bell
  readonly unreadCount = signal(0);

  getMine(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`${NOTIFICATION_URL}/customer/${CURRENT_CUSTOMER_ID}`).pipe(
      tap(list => this.unreadCount.set(list.filter(n => !n.read).length)),
    );
  }

  refreshUnreadCount() {
    this.http.get<{ count: number }>(`${NOTIFICATION_URL}/customer/${CURRENT_CUSTOMER_ID}/unread-count`, {
      context: new HttpContext().set(SKIP_LOADING, true),
    }).subscribe({
      next: res => this.unreadCount.set(res.count),
      error: () => {}, // the bell keeps its last value while the service is down
    });
  }

  markAsRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`${NOTIFICATION_URL}/${id}/read`, null).pipe(
      tap(() => this.refreshUnreadCount()),
    );
  }

  markAllAsRead(): Observable<{ updated: number }> {
    return this.http.patch<{ updated: number }>(`${NOTIFICATION_URL}/customer/${CURRENT_CUSTOMER_ID}/read-all`, null).pipe(
      tap(() => this.unreadCount.set(0)),
    );
  }
}
