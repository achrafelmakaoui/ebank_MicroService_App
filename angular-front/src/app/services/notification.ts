import { Service, inject, signal } from '@angular/core';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Observable, tap } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { AppNotification } from '../model/notification.model';
import { SKIP_LOADING } from '../interceptors/loading-interceptor-interceptor';

const NOTIFICATION_URL = `${GATEWAY_URL}/NOTIFICATION-SERVICE/notifications`;

@Service()
export class NotificationService {
  private http = inject(HttpClient);

  readonly unreadCount = signal(0);

  getMine(): Observable<AppNotification[]> {
    return this.http.get<AppNotification[]>(`${NOTIFICATION_URL}/me`).pipe(
      tap(list => this.unreadCount.set(list.filter(n => !n.read).length)),
    );
  }

  refreshUnreadCount() {
    this.http.get<{ count: number }>(`${NOTIFICATION_URL}/me/unread-count`, {
      context: new HttpContext().set(SKIP_LOADING, true),
    }).subscribe({
      next: res => this.unreadCount.set(res.count),
      error: () => {},
    });
  }

  markAsRead(id: number): Observable<AppNotification> {
    return this.http.patch<AppNotification>(`${NOTIFICATION_URL}/${id}/read`, null).pipe(
      tap(() => this.refreshUnreadCount()),
    );
  }

  markAllAsRead(): Observable<{ updated: number }> {
    return this.http.patch<{ updated: number }>(`${NOTIFICATION_URL}/me/read-all`, null).pipe(
      tap(() => this.unreadCount.set(0)),
    );
  }
}
