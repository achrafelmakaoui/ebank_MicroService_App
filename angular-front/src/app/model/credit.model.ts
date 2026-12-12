export type CreditStatus = 'PENDING' | 'ACCEPTED' | 'REJECTED';
export type CreditChannel = 'ANGULAR' | 'DISCORD';

export interface CreditRequest {
  id: number;
  reference: string;
  customerId: number;
  amount: number;
  durationMonths: number;
  status: CreditStatus;
  channel: CreditChannel;
  submittedAt: string;
  decisionReason?: string;
  decidedAt?: string;
}

export interface SubmitCreditRequest {
  customerId: number;
  amount: number;
  durationMonths: number;
}

export interface CreditDecision {
  status: Exclude<CreditStatus, 'PENDING'>;
  reason: string;
}

export interface CreditDashboard {
  from: string | null;
  to: string | null;
  pending: number;
  accepted: number;
  rejected: number;
  total: number;
  averageDecisionSeconds: number | null;
}

// same limits as SubmitCreditRequestDTO in credit-service
export const CREDIT_LIMITS = {
  minAmount: 1000,
  maxAmount: 1000000,
  minMonths: 6,
  maxMonths: 360,
};
