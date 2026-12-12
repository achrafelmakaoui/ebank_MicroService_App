import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { CreditRequest, SubmitCreditRequest } from '../model/credit.model';

const CREDIT_URL = `${GATEWAY_URL}/CREDIT-SERVICE/credit-requests`;

@Service()
export class CreditService {
  private http = inject(HttpClient);

  submit(request: SubmitCreditRequest): Observable<CreditRequest> {
    return this.http.post<CreditRequest>(CREDIT_URL, request);
  }
}
