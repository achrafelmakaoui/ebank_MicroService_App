import { Component, inject } from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {AsyncPipe, DatePipe} from '@angular/common';
import {Account, AccountListState, RequestStatus} from '../model/accounts.model';
import {catchError, map, Observable, of} from 'rxjs';
import {LoadingService} from '../services/loading';

@Component({
  selector: 'app-accounts',
  imports: [
    AsyncPipe,
    DatePipe
  ],
  templateUrl: './accounts.html',
  styleUrl: './accounts.css',
})

export class Accounts {
  private http =inject(HttpClient);

  public loadService = inject(LoadingService);

  accounts$ : Observable<AccountListState> = this.http.get<Account[]>('http://localhost:9999/EBANK-SERVICE/accounts').pipe(
    map(resp => {
      return {accounts: resp, status: RequestStatus.SUCCESS};
    }),
    catchError((err, caught)=> {
      return of({status: RequestStatus.ERROR, errorMessage: err.message});
    })
  );
  protected readonly RequestStatus = RequestStatus;
}
