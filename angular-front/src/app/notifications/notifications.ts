import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { DatePipe } from '@angular/common';
import { RouterLink } from '@angular/router';
import { NotificationService } from '../services/notification';
import { AppNotification } from '../model/notification.model';

@Component({
  selector: 'app-notifications',
  imports: [DatePipe, RouterLink],
  templateUrl: './notifications.html',
  styleUrl: './notifications.css',
})
export class Notifications implements OnInit {
  private notificationService = inject(NotificationService);

  protected notifications = signal<AppNotification[] | null>(null);
  protected errorMessage = signal<string | null>(null);
  protected unread = computed(() => (this.notifications() ?? []).filter(n => !n.read).length);

  ngOnInit() {
    this.load();
  }

  load() {
    this.errorMessage.set(null);
    this.notificationService.getMine().subscribe({
      next: list => this.notifications.set(list),
      error: () => this.errorMessage.set('Could not load your notifications, please try again later.'),
    });
  }

  markAsRead(notification: AppNotification) {
    this.notificationService.markAsRead(notification.id).subscribe({
      next: updated => this.notifications.update(list => list?.map(n => n.id === updated.id ? updated : n) ?? null),
      error: () => this.errorMessage.set('Could not update the notification, please try again later.'),
    });
  }

  markAllAsRead() {
    this.notificationService.markAllAsRead().subscribe({
      next: () => this.notifications.update(list => list?.map(n => ({ ...n, read: true })) ?? null),
      error: () => this.errorMessage.set('Could not update the notifications, please try again later.'),
    });
  }
}
