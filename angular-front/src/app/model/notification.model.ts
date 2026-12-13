export type NotificationType = 'CREDIT_ACCEPTED' | 'CREDIT_REJECTED';

export interface AppNotification {
  id: number;
  customerId: number;
  reference: string;
  type: NotificationType;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}
