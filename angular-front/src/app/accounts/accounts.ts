import { Component, inject } from '@angular/core';
import {HttpClient} from '@angular/common/http';
import {AsyncPipe, DatePipe} from '@angular/common';

export interface Account {
  id: string;
  balance: number;
  createdAt: Date;
  type: string;
  customerId: number;
}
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

  accounts$ = this.http.get<Account[]>('http://localhost:9999/EBANK-SERVICE/accounts');
}
