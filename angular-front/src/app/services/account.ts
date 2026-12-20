import { Service, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { GATEWAY_URL } from '../config';
import { Account } from '../model/accounts.model';

@Service()
export class AccountService {
  private http = inject(HttpClient);

  // every account for an advisor, only their own for a client
  getAll(): Observable<Account[]> {
    return this.http.get<Account[]>(`${GATEWAY_URL}/EBANK-SERVICE/accounts`);
  }
}
