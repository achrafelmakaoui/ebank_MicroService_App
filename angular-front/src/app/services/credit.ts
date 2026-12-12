import { Service, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { CreditDashboard, CreditDecision, CreditRequest, SubmitCreditRequest } from '../model/credit.model';

const CREDIT_URL = `${GATEWAY_URL}/CREDIT-SERVICE/credit-requests`;

@Service()
export class CreditService {
  private http = inject(HttpClient);

  submit(request: SubmitCreditRequest): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(CREDIT_URL, request);
  }

  // TODO Phase 4: becomes GET /credit-requests/me with the customer taken from the token
  getByCustomer(customerId: number): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(`${CREDIT_URL}/customer/${customerId}`);
  }

  getAll(): Observable<CreditRequest[]> {
    return this.http.get<CreditRequest[]>(CREDIT_URL);
  }

  decide(reference: string, decision: CreditDecision): Observable<CreditRequest> {
    return this.http.put<CreditRequest>(`${CREDIT_URL}/${reference}/decision`, decision);
  }

  // dates are 'yyyy-MM-dd', null means no limit on that side
  getDashboard(from: string | null, to: string | null): Observable<CreditDashboard> {
    let params = new HttpParams();
    if (from) params = params.set('from', from);
    if (to) params = params.set('to', to);
    return this.http.get<CreditDashboard>(`${CREDIT_URL}/dashboard`, { params });
  }
}
