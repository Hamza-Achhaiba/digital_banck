import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../environments/environment';
import { AccountDetails, Compte } from '../model/account.model';

@Injectable({ providedIn: 'root' })
export class AccountsService {
  private baseUrl = `${environment.backendHost}/api`;

  constructor(private http: HttpClient) {}

  // kayrécupéri ga3 douk les cmpts dwahd lclient
  getAccountsByClient(clientId: number): Observable<Compte[]> {
    return this.http.get<Compte[]>(`${this.baseUrl}/clients/${clientId}/accounts`);
  }

  // kayrécupéri les details dwahd lcompte ofih ta lpagination
  getAccount(accountId: string, page: number, size: number): Observable<AccountDetails> {
    return this.http.get<AccountDetails>(
      `${this.baseUrl}/accounts/${accountId}/pageOperations?page=${page}&size=${size}`
    );
  }

  activateAccount(accountId: string) {
    return this.http.put(`${this.baseUrl}/accounts/${accountId}/activate`, {});
  }

  suspendAccount(accountId: string) {
    return this.http.put(`${this.baseUrl}/accounts/${accountId}/suspend`, {});
  }

  // debit
  debit(accountId: string, amount: number, description: string) {
    return this.http.post(`${this.baseUrl}/accounts/debit`, { id: accountId, amount, description });
  }

  // credit
  credit(accountId: string, amount: number, description: string) {
    return this.http.post(`${this.baseUrl}/accounts/credit`, { accountId, amount, description });
  }

  // virement
  transfer(source: string, destination: string, amount: number) {
    return this.http.post(`${this.baseUrl}/accounts/transfer`, {
      accountSource: source,
      accountDestination: destination,
      amount
    });
  }

  // créer un compte pour un client (BACKEND: POST /api/clients/{clientId}/accounts)
  createAccountForClient(clientId: number, body: any) {
    return this.http.post<any>(`${this.baseUrl}/clients/${clientId}/accounts`, body);
  }
}
